---
marp: true
theme: foodfast
paginate: true
title: "Java — Séance 4 : Plusieurs clients à la fois"
---

<!-- _class: lead -->

# Séance 4 — Plusieurs clients à la fois

## Concurrence, puis le rendu du TP

Threads virtuels · race condition · `AtomicInteger` · `ConcurrentHashMap` · TOCTOU 🔒

<!--
Durée : 0,5 min
Message : un cours court (≈ 35 min) sur le minimum de concurrence à connaître, puis toute la fin de séance pour le rendu du TP, avec les questions à l'oral.
Exemples : l'appli de livraison des séances 2 et 3. Pas de TP sur la concurrence : le rendu porte sur le socle des séances 1 et 2.
-->

---

## Déroulé de la séance

| Durée | |
|---|---|
| 45 min | Cours : concurrence, 🔵 VisualVM, puis les consignes du rendu |
| 1 h | TP : finir et soigner le socle ; l'enseignant passe pour l'oral |
| 15 min | ☕ Pause |
| 1 h | TP et oraux |
| 15 min | ☕ Pause |
| 15 min | Derniers oraux, **push final** |

<!--
Durée : 0,5 min
Message : pas de QCM aujourd'hui. Le cours est court ; le temps compte surtout pour finir et expliquer son code.
Hors budget du cours : pauses, TP, oraux.
-->

---

## Objectifs de la séance

À la fin, vous savez :

- **AA7** — identifier et corriger une **race condition**
- lancer des tâches en parallèle avec des **threads virtuels**
- 🔒 reconnaître un **TOCTOU** (« vérifier puis agir ») et le rendre atomique

> Deux outils modernes suffisent pour commencer : `AtomicInteger` et `ConcurrentHashMap`.

<div class="support">📖 Le support détaillé reprend chaque slide avec du code complet et compilé</div>

<!--
Durée : 1 min
Message : l'injection SQL a été vue en séance 3. Aujourd'hui, la deuxième moitié d'AA7 : la race condition.
synchronized, les verrous et les deadlocks sont dans le support (🔵), pas au programme de la séance.
-->

---

## Vendredi, 19 h 55

Des centaines de clients valident leur panier **dans la même seconde**.

Pour chaque commande, ≈ 300 ms d'**attente** : restaurant, base, e-mail.

| Traitement | 1 000 commandes |
|---|---|
| Une par une | plus de **5 minutes** |
| En parallèle | moins d'**une seconde** |

> Plusieurs threads, c'est plus rapide. Mais ils **partagent la mémoire**.

<div class="support">📖 Support §1.1 — Pourquoi la concurrence ?</div>

<!--
Durée : 2 min
Question à la salle : pendant ces 300 ms, que fait le processeur ? (Rien : il attend le réseau.)
Message : un thread = un fil d'exécution. Un serveur web traite chaque requête sur son propre thread : la concurrence est partout, même si on ne l'écrit pas soi-même.
Le prix : les threads partagent les objets du tas (schéma pile/tas de la S1).
-->

---

<!-- _class: section -->

# Concurrence : le bug et la faille

<!--
Durée : 0,5 min
-->

---

## 🟢 Lancer des tâches : threads virtuels

```java
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int i = 1; i <= 10_000; i++) {
        int n = i;
        executor.submit(() -> notifyRestaurant(n)); // 100 ms chacune
    }
} // close() ATTEND la fin de toutes les tâches

IO.println("10 000 restaurants prévenus");     // en ≈ 0,2 s
```

- Un **thread virtuel** par tâche : il ne coûte presque rien
- Fait pour les tâches qui **attendent** (réseau, base)
- **try-with-resources** (S3) : on attend la fin, sans `sleep`

<div class="support">📖 Support §1.2 — ExecutorService · §1.3 — Les threads virtuels</div>

<!--
Durée : 3 min
Démo : NotifyRestaurants.java du support (10 000 tâches de 100 ms, finies en ≈ 0,2 s ; une par une : 1 000 s).
Message : on ne crée pas les threads à la main (new Thread) : on soumet des tâches à un ExecutorService. La lambda est un objet, comme en S3.
Thread virtuel (Java 21) : géré par la JVM, quelques centaines d'octets ; on peut en créer des millions. Un thread système coûte ≈ 1 Mo.
int n = i : une lambda ne capture qu'une variable effectivement finale (S3).
-->

---

## 🤔 Prédisez la sortie

```java
class OrderCounter {
    private int count = 0;
    void increment() { count++; }
    int get() { return count; }
}
var counter = new OrderCounter();
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int t = 0; t < 1_000; t++) {
        executor.submit(() -> {
            for (int i = 0; i < 1_000; i++) counter.increment();
        });
    }
}
IO.println(counter.get()); // 1 000 tâches × 1 000 incréments = ?
```

<!--
Durée : 2 min
Question à la salle : quelle valeur ? Faire voter : 1 000 000 / moins / plus / ça dépend.
Ne pas donner la réponse : on lance la démo sur la slide suivante.
-->

---

## 🟢 Démo : les commandes disparaissent

```
Commandes comptées : 174491 (attendu : 1000000)
Commandes comptées : 247164 (attendu : 1000000)
Commandes comptées : 152176 (attendu : 1000000)
```

`count++`, c'est **trois** étapes : lire, ajouter 1, écrire.

```
Thread A                    Thread B
lit count (41)
                            lit count (41)
écrit 42
                            écrit 42   ← l'incrément de A est perdu
```

<div class="support">📖 Support §1.4 — Race condition</div>

<!--
Durée : 3 min
Démo live : java RaceDemo.java (support §1.4), lancer 3 fois. Le résultat change à chaque fois.
Message : c'est une race condition. Le résultat dépend de l'ordre d'exécution des threads, que personne ne contrôle.
Piège : avec 10 tâches de 10 incréments, ça « marche » presque toujours. Un test qui passe ne prouve rien.
Si la machine n'a qu'un cœur, la démo peut afficher 1000000 : utiliser le résultat pré-enregistré ci-dessus.
-->

---

## 🟢 Correction : `AtomicInteger`

```java
class OrderCounter {
    private final AtomicInteger count = new AtomicInteger();

    void increment() {
        count.incrementAndGet(); // lire + ajouter + écrire : indivisible
    }

    int get() {
        return count.get();
    }
}
```

```
Commandes comptées : 1000000 (attendu : 1000000)
```

> Une **seule** variable partagée → un type atomique.

<div class="support">📖 Support §1.5 — AtomicInteger</div>

<!--
Durée : 2 min
Démo : AtomicCounterDemo.java, toujours 1000000.
Message : les trois étapes deviennent une seule opération, que personne ne peut couper.
Plusieurs variables à garder cohérentes (un nombre de commandes ET un chiffre d'affaires) : synchronized, dans le support (§1.6, 🔵).
-->

---

## 🤔 Prédisez la sortie

```java
Map<String, Integer> unsafe = new ConcurrentHashMap<>();
Map<String, Integer> safe = new ConcurrentHashMap<>();
// 1 000 tâches virtuelles, chacune exécute 100 fois :
int current = unsafe.getOrDefault("Margherita", 0);
unsafe.put("Margherita", current + 1);

safe.merge("Margherita", 1, Integer::sum);
// ...
IO.println(unsafe.get("Margherita") + " / "
        + safe.get("Margherita"));
```

Les deux maps sont des `ConcurrentHashMap`, faites pour plusieurs threads. Même résultat ?

<!--
Durée : 2 min
Question à la salle : les deux maps sont thread-safe, donc 100000 / 100000 ?
merge : vu en S2 (compter les plats d'une commande) ; Integer::sum, référence de méthode vue en S3.
-->

---

## Réponse : `71066 / 100000` (environ)

- Chaque **appel** à une `ConcurrentHashMap` est sûr
- Mais `get` puis `put` font **deux** appels : un autre thread écrit entre les deux
- `merge` lit, calcule et écrit en **une seule** opération

> Thread-safe ne veut pas dire atomique. Une **suite** d'appels n'est pas atomique.

<div class="support">📖 Support §1.7 — ConcurrentHashMap, DishPopularity.java</div>

<!--
Durée : 2 min
Démo : DishPopularity.java (support §1.7). Le premier nombre change à chaque exécution, le second vaut toujours 100000.
Message : une HashMap ordinaire, elle, peut même perdre des entrées ou se corrompre. Map partagée entre threads = ConcurrentHashMap.
-->

---

## 🟢 Les opérations atomiques de `ConcurrentHashMap`

| Méthode | Atomiquement… | Exemple |
|---|---|---|
| `merge(k, 1, Integer::sum)` | ajoute, ou crée | compter les plats |
| `putIfAbsent(k, v)` | insère si absent | enregistrer une commande |
| `compute(k, f)` | recalcule la valeur | décrémenter un stock |
| `remove(k)` | supprime et **renvoie** | consommer un code promo |

> Une suite `get` → `if` → `put` sur une donnée partagée est **suspecte**.

<div class="support">📖 Support §1.7 — tableau complet</div>

<!--
Durée : 2 min
Message : ces méthodes font la lecture, le test et l'écriture en une seule étape.
Piège : ConcurrentHashMap refuse null (clé et valeur).
Transition : « get → if → put »… c'est exactement la forme d'une faille de sécurité célèbre.
-->

---

## 🔒 TOCTOU : « vérifier puis agir »

**T**ime **O**f **C**heck to **T**ime **O**f **U**se (CWE-367)

1. Le code **vérifie** une condition : « ce code promo est-il valide ? »
2. Un autre thread change la situation
3. Le code **agit** comme si la condition était encore vraie

Une race condition **exploitable** : un attaquant envoie 200 requêtes identiques en même temps.

<div class="support">📖 Support §1.8 — TOCTOU</div>

<!--
Durée : 1,5 min
Message : c'est une vraie attaque sur les sites marchands : coupons, cartes cadeaux, virements, votes. Des outils comme Burp Suite envoient des rafales de requêtes simultanées pour l'exploiter.
-->

---

## 🔒 Le code promo `BIENVENUE10` (usage unique)

```java
private final Map<String, BigDecimal> unusedCodes =
        new ConcurrentHashMap<>();

// ❌ TOCTOU
BigDecimal redeem(String code) throws InterruptedException {
    BigDecimal amount = unusedCodes.get(code);  // CHECK
    if (amount == null) throw new InvalidPromoCodeException();
    saveDiscount(code, amount);                 // ≈ 5 ms en base
    unusedCodes.remove(code);                   // USE
    return amount;
}
```

<div class="support">📖 Support §1.8 — PromoCodeRace.java</div>

<!--
Durée : 2 min
Question à la salle : la map est une ConcurrentHashMap. Où est le problème ?
Laisser chercher : entre le get et le remove, 199 autres requêtes passent le get.
InvalidPromoCodeException : une exception métier, comme en S3.
-->

---

## 🔒 Démo : 200 requêtes simultanées

```
Code BIENVENUE10 accepté 200 fois, refusé 0 fois
```

**2 000 €** de remise au lieu de 10 €.

- Chaque appel à la map est thread-safe…
- … mais la **séquence** `get` → `remove` ne l'est pas
- Les 200 threads passent le `get` avant le premier `remove`

<div class="support">📖 Support §1.8 — PromoCodeRace.java</div>

<!--
Durée : 1,5 min
Démo live : java PromoCodeRace.java. 200 sur 200 à chaque fois.
Honnêteté : le sleep de 5 ms (simulation de l'écriture en base) élargit la fenêtre pour que la démo soit reproductible. Sans lui, la faille existe toujours, elle est plus rare. Et un attaquant élargit la fenêtre lui-même en chargeant le serveur.
-->

---

## 🔒 La correction : vérifier ET agir en une étape

```java
// ✅ remove renvoie la valeur ET supprime l'entrée, atomiquement
BigDecimal redeem(String code) throws InterruptedException {
    BigDecimal amount = unusedCodes.remove(code); // CHECK + USE
    if (amount == null) throw new InvalidPromoCodeException();
    saveDiscount(code, amount);    // seul le gagnant arrive ici
    return amount;
}
```

```
remove atomique : accepté 1 fois sur 200
```

<div class="support">📖 Support §1.8 — PromoCodeSafe.java</div>

<!--
Durée : 2 min
Démo live : java PromoCodeSafe.java. 1 sur 200, à chaque fois.
Message : un seul thread peut recevoir la valeur ; tous les autres reçoivent null. Aucun verrou, et les perdants échouent tout de suite.
Même idée pour la dernière portion de tiramisu : stock.compute(...) (support §1.9). Avec un verrou (synchronized) : support §1.8, et pourquoi c'est plus facile de se tromper.
-->

---

## 🟢 Quel outil pour quel besoin ?

| Besoin | Outil |
|---|---|
| Un compteur partagé | `AtomicInteger`, `AtomicLong` |
| Une `Map` partagée | `ConcurrentHashMap` + `merge`, `putIfAbsent`, `remove`, `compute` |
| Un objet qui ne change jamais | **rien** : `record`, `String`, `BigDecimal` |
| 🔵 Plusieurs variables cohérentes | `synchronized` (support) |

> La meilleure protection contre les race conditions : l'**immuabilité**.

<div class="support">📖 Support §1.6 — tableau récapitulatif</div>

<!--
Durée : 1,5 min
Message : les record de S2 sont immuables : on peut les partager entre mille threads sans aucune précaution. C'est pour ça qu'on a tant insisté sur l'immuabilité.
Lien TP : Link est un record ; withOneMoreClick rend un NOUVEAU lien. Le LinkStore, lui, a une Map modifiable : pour plusieurs clients en même temps, ce serait une ConcurrentHashMap.
-->

---

## 🔵 Observer la JVM : quel outil ?

« C'est lent », « ça plante au bout de deux heures » : on **mesure**, on ne devine pas.

| Outil | Pour quoi faire |
|---|---|
| **VisualVM** (gratuit, à part) | tout voir en direct, en graphiques |
| `jconsole` (dans le JDK) | l'ancêtre de VisualVM |
| JFR + Mission Control | la « boîte noire », même en production |
| `jcmd` (dans le JDK) | tout faire en ligne de commande |

<div class="support">📖 Support §3.1 et §3.2</div>

<!--
Durée : 1 min
Message : 🔵, non évalué. On cite les outils, on ne montre que VisualVM, le plus graphique.
En production : JFR toujours actif, et des métriques exportées (Micrometer, Prometheus, Grafana). On ne branche pas VisualVM sur un serveur.
-->

---

## 🔵 Démo : VisualVM sur un programme qui fuit

`java LeakyClicks.java`, puis VisualVM → *Local* → double-clic :

1. ***Monitor*** : le tas en dents de scie… dont **le bas monte**. *Perform GC* : rien ne redescend → **fuite**
2. ***Threads*** : le thread `clics` travaille (nommez vos threads !)
3. ***Sampler* → *CPU*** : `describe` en tête (`+=` sur une `String`)
4. ***Heap Dump*** : qui retient les `Click` ? La `Map` `history`

> ⚠️ Threads virtuels invisibles dans VisualVM : `jcmd <pid> Thread.dump_to_file`

<div class="support">📖 Support §3.3 et §3.4 · Fiche bonus B7 : votre ShortLink</div>

<!--
Durée : 4 min (démo en direct ; à sauter si on est en retard, le support suffit)
Préparer avant la séance : VisualVM installé et lancé, LeakyClicks.java (support §3.3) dans un terminal.
Le tas dépasse ~400 Mo en 30 s : ne pas laisser tourner pendant tout le cours.
🔒 Un heap dump contient toute la mémoire (mots de passe, jetons) : fichier sensible, jamais dans un ticket ni dans git.
-->

---

## Ce qu'il faut retenir

- Threads **virtuels** dans un `ExecutorService`, en **try-with-resources**
- `count++` n'est pas atomique ; un test qui passe ne prouve rien
- Une variable partagée : **`AtomicInteger`**
- Une `Map` partagée : **`ConcurrentHashMap`** et ses opérations atomiques
- 🔒 TOCTOU : vérifier **et** agir en **une seule** opération atomique
- Le plus sûr : des objets **immuables**
- 🔵 Lent ou fuite mémoire ? **Mesurer** avec VisualVM, pas deviner

<!--
Durée : 1,5 min
Question à la salle : dans redeem, quelle ligne fait la vérification et l'action en même temps ? (unusedCodes.remove(code))
-->

---

## Pour aller plus loin

Dans le support détaillé :

- 🛠️ Un atelier « À vous » : compteur, plats, bon d'achat (§1.14)
- 🔵 `synchronized`, le verrou qui ne protège pas, les deadlocks
- 🔒 Le stock et `compute`, TOCTOU sur les fichiers
- 🟣 Scoped values (Java 25)
- 🔒 Mots de passe (PBKDF2), API KDF, désérialisation
- 🔵 Observer la JVM avec VisualVM (§3)

<div class="support">📖 Support §1.6 à §1.14 · §2 Sécurité · §3 VisualVM</div>

<!--
Durée : 0,5 min
Message : les profils cybersécurité : lisez au moins la partie 2 du support.
JDBC et l'injection SQL : support de la séance 3, §5.
-->

---

## 🛠️ À vous — Concurrence

1. **Prédire** : `RaceDemo` lancé 3 fois, puis avec 10 tâches de 10 incréments ⏱️ 5 min
2. **Corriger** le compteur avec `AtomicInteger` → `1000000` à chaque fois ⏱️ 5 min
3. **Compter** les Margherita : `get`/`put` contre `merge` → `100000` ⏱️ 10 min
4. 🔒 **Bon d'achat** `CADEAU20` : 200 tâches, accepté **1** fois ⏱️ 10 min

> Petits programmes `void main()`, lancés avec ▶. Solutions dans le support.

<div class="support">📖 Support §1.14 — 🛠️ À vous</div>

<!--
OPTIONNEL — variable d'ajustement.
Durée : hors budget. À proposer à ceux qui ont fini leur rendu, ou à faire à la maison.
-->

---

<!-- _class: section -->

# Le rendu du TP

<!--
Durée : 0,5 min
-->

---

## Le rendu : ce qui est évalué

- **Le socle** : S1 §0 à §4, puis S2 §0 à §4 (`Link`, `LinkStore`, une classe par commande, plus de `switch`)
- `mvn test` **vert**, sans `@Disabled` sur les tests du socle
- **Vos propres tests**, là où l'énoncé le demande
- Les exercices 🔵 et 🟣 : en **bonus**, jamais pénalisés
- **L'oral** : vous expliquez votre code, sans IA

> Un code qui marche, mais que vous ne savez pas expliquer, ne rapporte presque rien.

<!--
Durée : 2 min
Message : rien de nouveau à coder aujourd'hui. Finir le socle, le faire passer au vert, et le comprendre.
Les tests de correction relancent les tests FOURNIS : un test fourni supprimé ou affaibli se voit.
Grille détaillée : prive/tp-shortlink/README.md (ne pas projeter).
-->

---

## L'oral : comment ça se passe

- Pendant le TP, je passe à votre place : **5 minutes**, écran ouvert
- **Expliquer** : « que fait cette ligne ? pourquoi `final` ici ? »
- **Modifier** : « ajoutez cette petite règle, et lancez les tests »
- Sans IA, mais avec votre code, vos tests et le support

> Préparez-vous en relisant **votre** code : `Link`, `LinkStore`, `Command`, une commande.

<!--
Durée : 2 min
Message : l'oral n'est pas un piège. Les questions portent sur le code de l'étudiant et sur les principes vus en cours.
Banque de questions et grille : prive/tp-shortlink/README.md. Prévoir ≈ 1h40 pour 20 étudiants (5 min chacun), réparties sur les deux blocs de TP.
Ordre de passage : commencer par ceux dont le socle est fini ; ceux qui bloquent ont le temps de finir.
-->

---

## 🛠️ TP — rendu (1 h)

1. `git status` propre, `mvn test` : où en êtes-vous ?
2. Socle pas fini ? **Finissez-le d'abord** : S1 §4, puis S2 §0 à §4.
3. Socle fini ? Relisez votre code, ajoutez vos tests, puis 🔵 S2 §5 et §6.
4. Encore du temps ? La **fiche bonus** : `tp/shortlink/enonce/bonus.md`
   (B5 : un `LinkStore` thread-safe ; B7 : VisualVM sur votre ShortLink)
5. **Commit et push** après chaque étape : c'est le dépôt qui est noté.

> J'arrive à votre place pour l'oral : pas besoin de m'appeler.

<!--
Durée : 1 h (hors budget du cours)
Passer dans les rangs, poser les questions de l'oral.
Ordre de passage : d'abord ceux qui ont fini le socle ; ils enchaînent ensuite sur la fiche bonus, et les autres ont le temps de finir.
Ceux qui ont tout fini : fiche bonus (B5 applique le cours du jour), atelier 🛠️ du support §1.14, ou 🟣 S2 §7.
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

# ☕ Pause — 15 minutes

Reprise : **TP et oraux**

<!--
Durée : 15 min
Avant la pause : chacun commite et pousse, même si ce n'est pas fini.
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

# ☕ Pause — 15 minutes

Reprise : **derniers oraux, push final**

<!--
Durée : 15 min
Repérer ceux qui n'ont pas encore eu leur oral : ils passent en premier au retour.
-->

---

## Avant de partir — fin du module

- `mvn test`, commit, et **push final** sur votre dépôt GitHub
- Vérifiez sur GitHub que le dernier commit est bien là
- Le dépôt est relevé **à la fin de la séance**
- Pas encore passé à l'oral ? Signalez-vous avant de partir

> Merci pour ces quatre séances. Gardez le support : il sert de référence.

<!--
Durée : 5 min
Vérifier que chacun a poussé et a eu son oral.
Le relevé des dépôts se fait à la fin de la séance : un commit poussé après ne compte pas.
Suite : le module Spring s'appuie sur ce qui a été vu ici (classes, interfaces, collections, exceptions).
-->
