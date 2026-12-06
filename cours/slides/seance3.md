---
marp: true
theme: foodfast
paginate: true
title: "Java — Séance 3 : Rendre l'application intelligente et robuste"
---

<!-- _class: lead -->

# Séance 3 — Rendre l'application intelligente et robuste

## Lambdas, streams, exceptions

Lambdas · streams · exceptions · journalisation 🔒 · injection SQL 🔒

<!--
Durée : 0,5 min
Message : en S2, on a construit des objets. Aujourd'hui, on les interroge (streams) et on apprend à échouer proprement (exceptions).
Exemples : la même appli de livraison qu'en S2 (Order, Dish, DeliveryPlatform). Le TP de la séance reste celui de la S2.
On commence par le déroulé, puis le QCM, ordinateurs fermés.
-->

---

## Déroulé de la séance

| Durée | |
|---|---|
| 20 min | QCM noté sur la séance 2, sur papier |
| 40 min | Cours, partie 1 : lambdas et streams |
| 15 min | ☕ Pause |
| 55 min | TP : finir le socle de la séance 2 (§0 à §4) |
| 15 min | ☕ Pause |
| 30 min | Cours, partie 2 : exceptions, journalisation, injection SQL |
| 35 min | TP, puis commit et push |

<!--
Durée : 0,5 min
Message : pas de nouveau TP aujourd'hui. Le TP de la S2 est celui qui sera rendu en S4 : on prend le temps de le finir.
Hors budget du cours : QCM, pauses, TP.
-->

---

## QCM noté — 20 minutes

- Sur la **séance 2** : 15 questions, une seule bonne réponse par question.
- Répondez dans la **grille** en haut de la feuille : seule la grille est corrigée.
- Nom et prénom. Sans ordinateur, sans téléphone, sans IA.
- 1 point par bonne réponse, pas de point négatif.

<!--
Durée : 20 min (hors budget du cours)
Ordinateurs et téléphones fermés AVANT de distribuer la feuille (prive/qcms/s3-qcm-note-s2-feuille.pdf, recto-verso). Rester sur cette slide pendant tout le QCM.
Annoncer le temps restant à 10 min et à 2 min. Ramasser toutes les feuilles, puis passer directement à la slide suivante.
Le QCM ne porte que sur des principes de la S2, sans piège : un débutant qui a suivi peut tout réussir.
Barème : 1 point par bonne réponse, note sur 15 ramenée sur 20 (× 4/3).
Le corrigé n'est PAS projeté maintenant. Les liens entre questions et slides du cours sont dans les notes du corrigé (annexe).
S'il reste du temps en fin de séance, projeter le corrigé (après la dernière slide).
Corrigé : en annexe, à la fin du deck enseignant (touche Fin, à ne pas faire pendant le QCM), ou prive/qcms/s3-qcm-note-s2-corrige.pdf sur votre écran.
-->

---

## Objectifs de la séance

À la fin, vous savez :

- **AA5** — transformer et agréger des données avec les lambdas et l'API Stream
- **AA6** — gérer les erreurs avec des exceptions métier, sans masquer les erreurs ni divulguer d'information
- **AA7** (en partie) — reconnaître et corriger une injection SQL

> Le modèle de la séance 2 sait **stocker**. Aujourd'hui, il apprend à **répondre** et à **échouer proprement**.

<div class="support">📖 Le support détaillé reprend chaque slide avec du code complet et compilé</div>

<!--
Durée : 1 min
Message : le cours est coupé en deux. Partie 1 (avant le TP) : lambdas, puis streams. Partie 2 (après la deuxième pause) : exceptions, journalisation, et JDBC en trois slides, juste pour l'injection SQL.
Ces notions ne sont pas dans le TP rendu : elles sont dans le support, avec un atelier 🛠️ par partie, pour s'entraîner.
Question à la salle : qui a déjà vu une page d'erreur avec une pile d'appels Java sur un site en production ?
-->

---

<!-- _class: section -->

# Partie 1 — Lambdas et streams

<!--
Durée : 0,5 min
-->

---

## 🟢 Point de départ : `Discount`

```java
interface Discount {
    BigDecimal apply(BigDecimal total);   // UNE seule méthode abstraite
}

// Nouvelle promo "happy hour" : une classe entière pour une ligne utile
class HappyHourDiscount implements Discount {
    @Override
    public BigDecimal apply(BigDecimal total) {
        return total.subtract(new BigDecimal("2.00"))
                    .max(BigDecimal.ZERO);
    }
}
```

> `Discount` ne décrit pas un objet, mais un **comportement**.

<div class="support">📖 Support §1.1 et §1.2 — Discount, une classe pour une ligne</div>

<!--
Durée : 2 min
Message : partir de ce qu'ils connaissent (S2). Une interface à une seule méthode, c'est "une fonction déguisée en objet".
Question à la salle : le marketing invente 20 promos par an. Combien de classes ?
-->

---

## 🟢 De la classe à la lambda

<div class="cols"><div>

**Classe anonyme** (avant Java 8)

```java
Discount happyHour = new Discount() {
    @Override
    public BigDecimal apply(
            BigDecimal t) {
        return t.subtract(TWO)
                .max(BigDecimal.ZERO);
    }
};
```

</div><div>

**Lambda** (Java 8 et +)

```java
Discount happyHour =
    t -> t.subtract(TWO)
          .max(BigDecimal.ZERO);
```

- On ne garde que **paramètres → corps**
- Le compilateur déduit le type de `t` et la méthode `apply`

</div></div>

<div class="support">📖 Support §1.3 et §1.4 — Classe anonyme, lambda (TWO = 2.00 €)</div>

<!--
Durée : 2 min
Message : la lambda EST un objet de type Discount. On peut la ranger dans une variable, une List<Discount>, la passer en paramètre : c'est le polymorphisme de S2.
La classe anonyme n'est montrée que pour faire le lien ; elle est détaillée dans le support.
Quand garder un record ? Quand la règle a des paramètres qui font son identité (PercentageDiscount(10)).
-->

---

## 🟢 Syntaxe d'une lambda

```java
// Aucun paramètre
Supplier<String> newId = () -> "order-" + UUID.randomUUID();
// Un paramètre : parenthèses facultatives
Discount none = t -> t;
// Deux paramètres
Comparator<BigDecimal> byAmount = (a, b) -> a.compareTo(b);
// Plusieurs instructions : accolades et return
Function<BigDecimal, String> label = t -> {
    if (t.compareTo(new BigDecimal("50")) >= 0) return "grosse";
    return "standard";
};
```

> Une lambda implémente une **interface fonctionnelle** : une interface avec **une seule** méthode abstraite.

<div class="support">📖 Support §1.5 — Syntaxe et capture de variables</div>

<!--
Durée : 2 min
Message : la forme la plus courante est "x -> expression". Les accolades sont rares en pratique : si la lambda dépasse 3 lignes, faites-en une méthode.
Mentionner @FunctionalInterface (facultatif) : le compilateur refuse une 2e méthode abstraite.
-->

---

## 🤔 Est-ce que ça compile ?

```java
int pendingCount = 0;
orders.forEach(o -> {
    if (o.getStatus() == OrderStatus.PENDING) {
        pendingCount++;
    }
});
IO.println(pendingCount);
```

<!--
Durée : 1,5 min
Question à la salle : vote à main levée. Compile / ne compile pas / compile mais affiche 0.
Laisser 30 secondes de réflexion avant de passer à la slide suivante.
-->

---

## Réponse : non, une lambda ne modifie pas une variable locale

`error: local variables referenced from a lambda expression must be final or effectively final`

- Une lambda peut **lire** une variable locale *effectivement finale*, pas la **modifier**
- Elle peut s'exécuter plus tard, ou sur un autre thread (séance 4)

```java
// ✅ Pas de bricolage (int[], AtomicInteger) : on laisse l'API compter
long pendingCount = orders.stream()
        .filter(o -> o.getStatus() == OrderStatus.PENDING)
        .count();                                         // 1
```

<div class="support">📖 Support §1.5 — Capture de variables</div>

<!--
Durée : 1,5 min
Message : la règle n'est pas un caprice du compilateur, elle protège contre des résultats imprévisibles. Et la bonne solution est déclarative : c'est l'introduction parfaite aux streams.
-->

---

## 🟢 Les interfaces fonctionnelles du JDK

| Interface | Méthode | Rôle | Exemple |
|---|---|---|---|
| `Predicate<T>` | `boolean test(T)` | tester | commande en attente ? |
| `Function<T, R>` | `R apply(T)` | transformer | commande → total |
| `Consumer<T>` | `void accept(T)` | agir | notifier le client |
| `Supplier<T>` | `T get()` | fournir | nouvel identifiant |
| `Comparator<T>` | `int compare(T, T)` | comparer | trier par total |

> Inutile d'inventer vos interfaces : `java.util.function` en fournit une quarantaine.

<div class="support">📖 Support §1.6 — Les interfaces fonctionnelles du JDK</div>

<!--
Durée : 2 min
Message : lire Function<Order, BigDecimal> comme "une fonction qui prend une Order et rend un BigDecimal". Les <T> sont les génériques vus en S2 (List<Dish>).
Remarque : Discount est en fait un UnaryOperator<BigDecimal>, mais notre nom dit ce qu'il signifie dans le métier.
-->

---

## 🟢 Références de méthodes : `Integer::sum`, enfin expliqué

```java
// S2, Order.addDish : merge(clé, valeur, fusion(ancienne, nouvelle))
items.merge(dish, quantity, (oldQty, qty) -> oldQty + qty);
items.merge(dish, quantity, (a, b) -> Integer.sum(a, b));
items.merge(dish, quantity, Integer::sum);          // les 3 sont égales
```

| Référence | Lambda équivalente |
|---|---|
| `Order::getTotal` | `o -> o.getTotal()` |
| `BigDecimal::add` | `(a, b) -> a.add(b)` |
| `platform::getOrderById` | `id -> platform.getOrderById(id)` |

<div class="support">📖 Support §1.7 — Les quatre formes de références de méthodes</div>

<!--
Durée : 2 min
Message : Integer possède une méthode statique sum(int, int). Quand une lambda ne fait qu'appeler une méthode existante, on peut écrire Classe::méthode.
Piège à signaler : BigDecimal::add, le 1er paramètre devient l'objet sur lequel on appelle add.
Règle : préférer la référence seulement si elle est plus lisible.
-->

---

## 🟢 Boucle ou stream ?

<div class="cols"><div>

**Impératif** : *comment* faire

```java
List<BigDecimal> totals =
        new ArrayList<>();
for (Order o : orders) {
    if (o.getStatus()
            != CANCELLED) {
        totals.add(o.getTotal());
    }
}
totals.sort(
        Comparator.reverseOrder());
```

</div><div>

**Stream** : *quoi* obtenir

```java
List<BigDecimal> totals =
    orders.stream()
        .filter(o -> o.getStatus()
                != CANCELLED)
        .map(Order::getTotal)
        .sorted(Comparator
                .reverseOrder())
        .toList();
```

</div></div>

> Le stream se lit comme la question : « les totaux des commandes non annulées, du plus grand au plus petit ».

<div class="support">📖 Support §2.1 — Pourquoi les streams</div>

<!--
Durée : 2 min
Message : la boucle n'est pas interdite (elle reste plus claire avec des break ou beaucoup de branches). Le stream brille pour filtrer, transformer, agréger.
Résultat des deux : [37.50, 30.50, 23.80, 17.40, 9.80].
-->

---

## 🟢 Anatomie d'un pipeline

```text
orders.stream()        source
    .filter(...)       intermédiaire  ┐  rendent un Stream,
    .map(...)          intermédiaire  ┘  ne calculent rien encore
    .toList()          terminale      →  déclenche le calcul
```

- Un stream **ne stocke rien** : c'est un tuyau, pas un récipient
- Il **ne modifie jamais** sa source (`filter` ne retire rien de la `Map`)
- **Une seule** opération terminale, à la fin

<div class="support">📖 Support §2.2 — Anatomie d'un pipeline</div>

<!--
Durée : 2 min
Message : source, opérations intermédiaires paresseuses, opération terminale. Retenir ce schéma : il explique tous les pièges qu'on verra.
Sources possibles : collection.stream(), Stream.of(...), Files.lines(...).
-->

---

## 🟢 `filter`, `map`, `toList`

```java
// Dans DeliveryPlatform
public List<Order> findOrdersByStatus(OrderStatus status) {
    return orders.values().stream()
                 .filter(o -> o.getStatus() == status)
                 .toList();
}

// Les clients dont une commande est en route
List<String> names = platform.getOrders().stream()
        .filter(o -> o.getStatus() == OrderStatus.IN_DELIVERY)
        .map(o -> o.getCustomer().getName())
        .toList();                                    // [Bob]
```

<div class="support">📖 Support §2.3 — filter, map, toList</div>

<!--
Durée : 2,5 min
Message : filter prend un Predicate, map prend une Function. On retrouve les interfaces de la partie 1.
map change le type des éléments : Stream<Order> devient Stream<String>.
toList() (Java 16) remplace collect(Collectors.toList()) que vous verrez dans du code ancien.
-->

---

## 🟢 `sorted` et `limit` : le top 3 des commandes

```java
List<Order> top3 = orders.stream()
        .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
        .sorted(Comparator.comparing(Order::getTotal).reversed())
        .limit(3)
        .toList();
// Bob : 37.50 · Alice : 30.50 · Bob : 23.80
```

- `Comparator.comparing(clé)` fabrique le comparateur, `.reversed()` l'inverse
- `BigDecimal` est trié avec `compareTo` : correct pour un montant (S2)

<div class="support">📖 Support §2.4 — sorted, limit, Comparator</div>

<!--
Durée : 2 min
Question à la salle : comment obtenir les 2 commandes les plus récentes ? (comparing(Order::getCreatedAt).reversed(), limit(2))
-->

---

## 🟢 Répondre à une question : `count`, `anyMatch`, `findFirst`

```java
long pending = orders.stream()
        .filter(o -> o.getStatus() == OrderStatus.PENDING)
        .count();                                         // 1

BigDecimal limit = new BigDecimal("35");
boolean anyBig = orders.stream()
        .anyMatch(o -> o.getTotal().compareTo(limit) > 0); // true

Optional<Order> preparing = orders.stream()
        .filter(o -> o.getStatus() == OrderStatus.PREPARING)
        .findFirst();                                     // vide
```

<div class="support">📖 Support §2.5 — count, anyMatch, allMatch, noneMatch, findFirst</div>

<!--
Durée : 2 min
Message : anyMatch, allMatch, noneMatch, findFirst s'arrêtent dès que la réponse est connue (court-circuit).
findFirst rend un Optional : on retrouve S2.
-->

---

## 🟢 Chiffre d'affaires : `reduce` avec `BigDecimal`

```java
BigDecimal revenue = orders.stream()
        .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
        .map(Order::getTotal)
        .reduce(BigDecimal.ZERO, BigDecimal::add);       // 71.70
```

```text
ZERO.add(30.50)  = 30.50
30.50.add(17.40) = 47.90
47.90.add(23.80) = 71.70
```

- Pas de `sum()` pour `BigDecimal`, et **jamais** de `double` pour l'argent
- `BigDecimal.ZERO` : point de départ, et résultat si le flux est vide

<div class="support">📖 Support §2.6 — reduce avec BigDecimal</div>

<!--
Durée : 2 min
Message : reduce(identité, accumulateur). L'accumulateur combine le résultat partiel et l'élément suivant. BigDecimal est immuable : add rend un nouveau BigDecimal, c'est exactement ce que reduce attend.
Question à la salle : que rend ce code s'il n'y a aucune commande livrée ? (0)
-->

---

## 🟢 Commandes par statut : `groupingBy`

```java
Map<OrderStatus, Long> countByStatus = orders.stream()
        .collect(Collectors.groupingBy(
                Order::getStatus,          // la clé de chaque groupe
                Collectors.counting()));   // le calcul dans chaque groupe

countByStatus.get(OrderStatus.DELIVERED);  // 3
countByStatus.get(OrderStatus.PREPARING);  // null : pas de groupe vide
```

- Autres calculs par groupe : `toList()` (par défaut), `summingInt`, `reducing`

> L'ordre d'une `Map` issue de `groupingBy` n'est **pas garanti** : ne testez jamais son affichage.

<div class="support">📖 Support §2.7 — groupingBy, counting, EnumMap</div>

<!--
Durée : 2,5 min
Message : c'est le GROUP BY de SQL. Le classifieur donne la clé, le collecteur aval dit quoi faire de chaque groupe.
Variante dans le support : CA par client avec reducing, et EnumMap pour un ordre stable.
-->

---

## 🤔 Prédisez la sortie

```java
List<String> statuses = List.of("PENDING", "DELIVERED", "CANCELLED");

Stream<String> s = statuses.stream()
        .filter(st -> {
            IO.println("filtre " + st);
            return st.startsWith("D");
        });
IO.println("pipeline construit");

IO.println(s.toList());
```

<!--
Durée : 2 min
Question à la salle : quelle est la première ligne affichée ?
Démo : exécuter dans un void main() après le vote, puis ajouter un deuxième s.toList() pour montrer l'IllegalStateException.
-->

---

## Réponse : un stream est paresseux

```text
pipeline construit
filtre PENDING
filtre DELIVERED
filtre CANCELLED
[DELIVERED]
```

- Les opérations intermédiaires **décrivent**, la terminale **exécute**
- Sans opération terminale, rien ne se passe, sans erreur ni avertissement
- Un stream ne sert **qu'une fois** : un second `s.toList()` lève une `IllegalStateException`

<div class="support">📖 Support §2.8 — Les trois pièges des streams</div>

<!--
Durée : 1,5 min
Message : ne jamais stocker un Stream dans un attribut. Stocker la collection, appeler stream() à chaque fois.
-->

---

## 🟢 Pièges : effets de bord et liste non modifiable

<div class="cols"><div>

❌ Remplir une liste externe

```java
List<Order> pending =
        new ArrayList<>();
orders.stream()
    .filter(o -> o.getStatus()
            == PENDING)
    .forEach(pending::add);
```

</div><div>

✅ Laisser le stream construire

```java
List<Order> pending =
    orders.stream()
        .filter(o -> o.getStatus()
                == PENDING)
        .toList();
```

</div></div>

- `toList()` rend une liste **non modifiable** : `add` lève `UnsupportedOperationException`
- Besoin de la modifier ? `new ArrayList<>(stream.toList())`

<div class="support">📖 Support §2.8 et §2.3 ; §2.11 — streams parallèles</div>

<!--
Durée : 2 min
Message : une lambda de filter/map doit être une fonction pure. L'effet de bord devient un vrai bug avec parallelStream() : éléments perdus, exception aléatoire (détails dans le support §2.11).
La liste non modifiable est un avantage : c'est la copie défensive de S2, gratuitement.
-->

---

## 🛠️ À vous — streams (25 min)

```java
record Sale(String customer, BigDecimal total, String status) { }
List<Sale> sales = List.of(
    new Sale("Alice", new BigDecimal("25.00"), "DELIVERED"),
    new Sale("Bob", new BigDecimal("11.90"), "DELIVERED"),
    new Sale("Alice", new BigDecimal("9.80"), "PENDING"),
    new Sale("Chloé", new BigDecimal("37.50"), "DELIVERED"),
    new Sale("Bob", new BigDecimal("6.50"), "CANCELLED"));
```

Dans un `void main()`, un stream par question :

1. Les clients livrés, sans doublon, triés → `[Alice, Bob, Chloé]`
2. Le chiffre d'affaires livré (`reduce`) → `74.40`
3. Les 2 plus grosses ventes → `[Chloé 37.50, Alice 25.00]`

<!--
Durée : 25 min
OPTIONNEL — variable d'ajustement. Pour ceux qui ont fini le socle de la S2 (§0 à §4), ou à faire chez soi.
Indices : 1. filter, map(Sale::customer), distinct(), sorted(), toList(). 2. map(Sale::total).reduce(BigDecimal.ZERO, BigDecimal::add). 3. sorted(Comparator.comparing(Sale::total).reversed()), limit(2), map(s -> s.customer() + " " + s.total()).
Solution complète : support §2.13, exercice 2.
-->

---

## Pour le TP : finir la séance 2

- Le TP rendu en séance 4, c'est **le socle** : séance 1 (§0 à §4) et séance 2 (§0 à §4)
- Aujourd'hui : finir le **§3** et le **§4** de la séance 2
- Fini ? 🔵 §5 et §6 de la séance 2, puis la **fiche bonus** :
  `tp/shortlink/enonce/bonus.md` (`top`, `stats`, streams…)
- Aucun test `@Disabled`, au moins un test à vous par classe de test

> Mieux vaut un socle fini, compris et expliqué que des bonus copiés.

<!--
Durée : 1 min
Message : pas de nouveau TP. Le TP de la S2 suffit pour les deux séances qui restent ; le rendu de la S4 porte sur le socle, avec des questions à l'oral (expliquer, puis modifier son code).
Pièges fréquents du §3-§4 : chaque commande fait new LinkStore() (add puis open → « code inconnu ») ; une commande oubliée dans le constructeur du Shell (HelpTest le repère) ; la variable command à renommer en name (⇧F6).
-->

---

## 🛠️ TP — finir le socle (55 min)

1. `git status` propre, `mvn test` : où en êtes-vous ?
2. Énoncé : `tp/shortlink/enonce/seance2.md`, là où vous vous êtes arrêtés.
3. Un commit à chaque test qui passe.
4. Bloqués plus de 15 min ? Levez la main.

> S1 pas finie jusqu'au §4 (`ShellTest` vert) ? **Finissez-la d'abord.**

<!--
Durée : 55 min (hors budget du cours)
Montrer cette slide AVANT la pause : le TP démarre au retour.
Faire le tour des machines dans les 10 premières minutes : noter qui est encore sur la S1, qui est au §2, au §3, au §4. Prioriser ceux qui sont le plus en retard.
Rythme réaliste d'un débutant : §0-§2 ≈ 1h30, §3 ≈ 45 min, §4 ≈ 1h.
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

# ☕ Pause — 15 minutes

Reprise : **TP, là où vous en êtes**

<!--
Durée : 15 min
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

# ☕ Pause — 15 minutes

Reprise : **cours, partie 2 — les exceptions**

<!--
Durée : 15 min
Avant la pause : chacun commite, même si l'exercice en cours n'est pas fini.
Au retour : 30 min de cours, écrans des portables baissés.
-->

---

<!-- _class: section -->

# Partie 2 — Exceptions, journalisation, injection SQL

<!--
Durée : 0,5 min
Transition : jusqu'ici, tout se passait bien. Que se passe-t-il quand la commande n'existe pas, qu'une saisie est mal formée, qu'un utilisateur est malveillant ?
-->

---

## 🟢 La hiérarchie des exceptions

```text
Throwable
├── Error                  grave (JVM) : on ne l'attrape pas
└── Exception              CHECKED : traitement obligatoire
    ├── IOException, SQLException…         (monde extérieur)
    └── RuntimeException   UNCHECKED : aucune obligation
        ├── IllegalArgumentException       (mauvais paramètre)
        │   └── NumberFormatException
        ├── IllegalStateException          (mauvais moment)
        └── OrderNotFoundException         (la nôtre)
```

- **Checked** : `throws IOException` dans la signature, ou `try`/`catch`
- **Unchecked** : bug ou contrat violé, on corrige l'appelant

<div class="support">📖 Support §3.1 et §3.2 — Pourquoi des exceptions, checked ou unchecked</div>

<!--
Durée : 2 min
Message : une exception remonte la pile d'appels jusqu'à quelqu'un qui sait la traiter. Personne ? Le programme s'arrête avec un message clair. C'est le fail fast des constructeurs de S2 (Dish refuse un prix négatif).
throw (l'instruction) contre throws (la déclaration).
Exemple checked : Files.readString(path) ne compile pas sans throws IOException ou try/catch.
-->

---

## 🟢 `try` / `catch` / `finally`

```java
try {
    var request = new DeliveryRequest(Integer.parseInt(qtyText),
                                      LocalDateTime.parse(dateText));
    return "OK : " + request;
} catch (NumberFormatException | DateTimeParseException e) {
    return "Saisie mal formée, vérifiez la quantité et la date.";
} catch (IllegalArgumentException e) {     // APRÈS sa sous-classe
    return "Saisie refusée : la quantité doit être positive.";
} finally {
    IO.println("(saisie traitée)");         // toujours exécuté
}
```

> On attrape là où l'on **sait quoi faire** de l'erreur, du **plus spécifique** au plus général.

<div class="support">📖 Support §3.3 — try/catch/finally, multi-catch, pièges</div>

<!--
Durée : 2,5 min
Message : ici on est à la frontière (une saisie utilisateur) : c'est le bon endroit pour attraper et refuser avec un message clair.
Pièges : NumberFormatException est une IllegalArgumentException, l'ordre inverse ne compile pas. catch (Exception e) attrape aussi les bugs. Jamais de return dans finally.
-->

---

## 🟢 try-with-resources

```java
static List<Dish> loadMenu(Path file) throws IOException {
    try (Stream<String> lines = Files.lines(file)) {
        return lines.filter(l -> !l.isBlank())
                    .map(l -> parseLine(l))
                    .toList();
    }   // lines.close() est appelé automatiquement, même en cas d'erreur
}
```

- Pour tout `AutoCloseable` : fichier, connexion réseau, connexion à une base (fin de séance)
- Plusieurs ressources : fermées dans l'ordre **inverse** d'ouverture
- `IOException` est checked : `loadMenu` la déclare, l'appelant décidera

<div class="support">📖 Support §3.4 — try-with-resources</div>

<!--
Durée : 2,5 min
Message : Files.lines rend un Stream adossé à un fichier ouvert : un des rares streams qu'il faut fermer. Lien direct avec les streams de la partie 1. Les fichiers sont dans le support (§6, hors séance).
Avant Java 7 : finally + close() + null check + exception de close... 15 lignes, souvent fausses.
-->

---

## 🟢 Exception métier : `OrderNotFoundException`

```java
class OrderNotFoundException extends RuntimeException {
    private final String orderId;
    OrderNotFoundException(String orderId) {
        super("Commande introuvable : " + orderId);
        this.orderId = orderId;
    }
    public String getOrderId() { return orderId; }
}
```

**Pourquoi unchecked ?**
- L'appelant ne peut pas réparer sur place : l'erreur remonte à la frontière
- Il pouvait l'éviter avec `findOrderById` : c'est un **contrat violé**
- Une checked ne passerait pas dans `map(platform::getOrderById)`

<div class="support">📖 Support §3.5 — Exception métier, checked ou unchecked</div>

<!--
Durée : 2,5 min
Message : un nom métier, un message pour le développeur (pas pour l'utilisateur, on y revient en 🔒), et une donnée utile (l'identifiant).
Checked serait justifiée si l'appelant devait prévoir un plan B et pouvait le mettre en œuvre lui-même (réessayer une I/O).
Question à la salle : pourquoi pas IllegalArgumentException("not found") ? (le type ne dit rien du problème métier)
-->

---

## 🟢 `getOrderById` ou `findOrderById` ?

```java
/** Recherche : l'absence est un résultat normal. */
public Optional<Order> findOrderById(String id) {
    return Optional.ofNullable(orders.get(id));
}

/** Accès : la commande DOIT exister. */
public Order getOrderById(String id) {
    return findOrderById(id)
            .orElseThrow(() -> new OrderNotFoundException(id));
}
```

- Barre de recherche du client → `findOrderById` : « aucun résultat »
- Le livreur valide **sa** livraison → `getOrderById` : sinon, anomalie

<div class="support">📖 Support §3.6 — Lever ou renvoyer un Optional</div>

<!--
Durée : 2,5 min
Message clé : l'absence est-elle attendue ? Oui → Optional. Non → exception.
Pièges : findOrderById(id).get() donne NoSuchElementException("No value present") sans dire quelle commande ; renvoyer null ; lever une exception pour un cas normal.
orElseThrow(Supplier) : la lambda fabrique l'exception seulement si l'Optional est vide.
-->

---

## 🟢 Ne jamais avaler une exception

<div class="cols"><div>

```java
// ❌ Le catch vide
catch (IllegalStateException e) {
}

// ❌ La valeur magique
catch (NumberFormatException e) {
    return 0;          // ou null
}

// ❌ La console, et on continue
catch (IOException e) {
    e.printStackTrace();
}
```

</div><div>

```java
// ✅ 1. Ne pas attraper
// ✅ 2. Valider en amont
// ✅ 3. Traiter vraiment
//       (refuser, annuler)
// ✅ 4. Envelopper, avec la cause
catch (NumberFormatException e) {
    throw new IllegalArgumentException(
            "Pourcentage invalide", e);
}
```

</div></div>

> Une erreur masquée devient une **donnée fausse**, découverte trop tard, loin de sa cause.

<div class="support">📖 Support §3.8 — Ne jamais avaler ; §3.9 — Envelopper sans perdre la cause</div>

<!--
Durée : 2,5 min
Message : "abc" devenu 0 % de remise, personne ne le saura. Le null renvoyé provoquera une NullPointerException trois méthodes plus loin.
🔒 Un catch vide efface aussi les traces d'une attaque (accès refusé, signature invalide) : OWASP Top 10, Security Logging and Monitoring Failures ; SEI CERT ERR00-J.
-->

---

## 🟢 Journaliser : `System.Logger`, pas `printStackTrace`

```java
private static final Logger LOG =
        System.getLogger(DeliveryService.class.getName());

void markDelivered(String orderId) {
    Order order = platform.getOrderById(orderId);
    try {
        order.moveTo(OrderStatus.DELIVERED);
        LOG.log(Level.INFO, "Commande {0} livrée", order.getId());
    } catch (IllegalStateException e) {
        LOG.log(Level.WARNING, "Livraison refusée : " + order.getId(), e);
        throw e;                  // on journalise ET on relance
    }
}
```

<div class="support">📖 Support §4.1 — System.Logger, niveaux, pièges</div>

<!--
Durée : 2,5 min
Message : un logger date le message, donne un niveau (ERROR, WARNING, INFO, DEBUG) et la classe d'origine, vers une destination configurable. Inclus dans le JDK, sans dépendance.
L'exception en DERNIER argument : la pile part dans les logs, pas à l'utilisateur.
Piège : journaliser puis relancer à chaque couche = 5 fois la même erreur. Journaliser une fois.
En entreprise : SLF4J + Logback, même principe.
-->

---

## 🔒 Fuite d'information par les messages d'erreur (CWE-209)

<div class="cols"><div>

❌ Le détail technique part chez le client

```java
} catch (RuntimeException e) {
    return "500 " + e;
}
```

```text
500 java.lang.IllegalState…
Connexion refusée : jdbc:
postgresql://db-prod-02:5432
/livraison (user=dlv_admin)
```

</div><div>

✅ Détail dans les logs, référence au client

```java
} catch (RuntimeException e) {
    String ref = UUID.randomUUID()
                     .toString();
    LOG.log(Level.ERROR,
            "Incident " + ref, e);
    return "500 Une erreur est "
         + "survenue. Réf. " + ref;
}
```

</div></div>

<div class="support">📖 Support §4.2 — CWE-209, réponses d'erreur</div>

<!--
Durée : 3 min
Démo : lancer ErrorResponses.java (support §4.2) et lire à voix haute ce que l'attaquant vient d'apprendre : type de base, serveur, port, nom de base, compte.
Message : jamais de e.getMessage(), e.toString() ni de pile dans une réponse utilisateur. La référence fait le lien entre le client, le support et les logs.
Bonus : des messages différents pour "inexistante" et "appartient à un autre client" permettent d'énumérer les identifiants.
-->

---

## 🔒 Ce qu'on ne met pas dans les logs

```java
// ❌ Données personnelles : les logs sont copiés, archivés, partagés
LOG.log(Level.INFO, "Livraison pour " + c.getEmail()
        + ", " + c.getAddress());

// ✅ Un identifiant suffit pour enquêter
LOG.log(Level.INFO, "Livraison de {0} pour le client {1}",
        order.getId(), c.getId());
```

- Jamais : mots de passe, jetons, numéros de carte, données de santé
- Attention au `toString()` d'un `record` : il affiche **tous** ses champs
- RGPD : principe de minimisation des données

<div class="support">📖 Support §4.3 — Données personnelles · §4.4 — Injection dans les logs</div>

<!--
Durée : 1,5 min
Message : les logs sont rarement protégés comme une base de données (outils tiers, prestataires, archives). Un mot de passe erroné journalisé est souvent le vrai mot de passe avec une faute de frappe.
Pour les profils cyber : l'injection dans les logs (un \n dans une saisie fabrique une fausse ligne de log, CWE-117) est au support §4.4.
-->

---

## 🟢 JDBC en une slide

```java
String sql = "SELECT id, total FROM orders WHERE customer_name = ?";
try (Connection conn = DriverManager.getConnection(url, user, pwd);
     PreparedStatement ps = conn.prepareStatement(sql)) {
    ps.setString(1, "Alice");                  // le ? n° 1
    try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {                    // une ligne à la fois
            IO.println(rs.getString("id") + " "
                    + rs.getBigDecimal("total"));
        }
    }
}   // tout est fermé : try-with-resources
```

- `java.sql` : la même API pour H2, PostgreSQL, MySQL… seul le driver change

<div class="support">📖 Support §5.1 à §5.6 — JDBC, H2, PreparedStatement, ResultSet</div>

<!--
Durée : 2 min
Message : trois objets, Connection, PreparedStatement, ResultSet, tous AutoCloseable : try-with-resources, vu il y a 10 minutes.
Un ? par valeur, puis setString/setBigDecimal(position, valeur). Les positions commencent à 1.
🔒 user et pwd : lus dans l'environnement (System.getenv), jamais écrits dans le code ni commités. Compte de l'application au moindre privilège (support §5.3).
JDBC n'est pas dans le TP. C'est la base de JPA, Hibernate, Spring Data : vous le reverrez en Spring.
-->

---

## 🤔 🔒 Que renvoie cette recherche ?

```java
// ❌ La saisie de l'utilisateur est collée dans le SQL
String sql = "SELECT id, customer_name FROM orders"
        + " WHERE customer_name = '" + name + "'";
try (Statement st = conn.createStatement();
     ResultSet rs = st.executeQuery(sql)) { /* ... */ }
```

- Recherche `Alice` → la commande d'Alice
- La table contient les commandes d'Alice, Bob et Chloé

L'utilisateur tape comme nom : `' OR '1'='1`

<div class="support">📖 Support §5.7 — SqlInjectionDemo.java</div>

<!--
Durée : 1,5 min
Question à la salle : une erreur SQL ? Une liste vide ? Autre chose ?
Faire écrire la requête SQL générée au tableau AVANT la slide suivante.
Démo possible : java SqlInjectionDemo.java (support §5.7, avec le jar H2 sur le classpath).
-->

---

## 🔒 Réponse : toutes les commandes. Correction : `?`

```text
WHERE customer_name = '' OR '1'='1'      → Alice, Bob, Chloé
```

- La `'` **ferme** la chaîne ; `OR '1'='1'` devient du **code** SQL

```java
// ✅ Structure figée ; la saisie n'est qu'une valeur
String sql = "SELECT id, customer_name FROM orders"
        + " WHERE customer_name = ?";
try (PreparedStatement ps = conn.prepareStatement(sql)) {
    ps.setString(1, name);              // ' OR '1'='1 → aucune ligne
    // ...
}
```

> Jamais de saisie collée dans du SQL : **toujours** un `?`.

<div class="support">📖 Support §5.7 — Injection SQL · §5.8 — Les limites du ?</div>

<!--
Durée : 2,5 min
Message : la donnée a changé la STRUCTURE de la requête (CWE-89, Injection dans l'OWASP Top 10). Variantes : admin' -- (contourne un login), UNION SELECT (lit d'autres tables).
Avec ?, la base reçoit la structure, puis la valeur séparément : elle cherche un client qui s'appelle littéralement ' OR '1'='1.
Pièges : les filtres maison (retirer les apostrophes) sont contournés ; un ? ne remplace pas un nom de colonne (ORDER BY ?) : liste blanche avec un switch (support §5.8).
Lien S1 : c'est la liste blanche et la validation des entrées, appliquées au SQL.
-->

---

## Ce qu'il faut retenir

- **Lambda** : implémentation courte d'une interface à une méthode ; `Order::getTotal`
- **Stream** : source → intermédiaires (paresseuses) → **une** terminale ; `toList()` non modifiable
- Montants : `reduce(BigDecimal.ZERO, BigDecimal::add)` ; groupes : `groupingBy`
- Exception métier (unchecked) si l'objet **doit** exister, sinon `Optional`
- **Jamais** de `catch` vide, de `return 0` ou `null` par défaut, de `printStackTrace`
- 🔒 Détail dans les logs, message neutre à l'utilisateur ; SQL : **toujours** des `?`

<!--
Durée : 2 min
Question à la salle : quelle différence entre findOrderById et getOrderById ? (Optional si l'absence est normale, exception si la commande doit exister)
-->

---

## Pour aller plus loin

Dans le support détaillé :

- 🛠️ Un atelier « À vous » par partie : §1.8, §2.13, §3.12, §5.10
- 🔵 `flatMap`, `toMap` et ses collisions, streams parallèles (§2.9 à §2.11)
- 🟣 Gatherers (§2.12), exceptions checked dans les lambdas (§3.10)
- 🔒 Injection dans les logs (§4.4), secrets et moindre privilège (§5.3)
- 🔵 Transactions (§5.9), fichiers (§6)

<div class="support">📖 Support §7 — Ce qu'il faut retenir · §8 — Ressources</div>

<!--
Durée : 0,5 min
Message : les ateliers du support sont le bon moyen de s'entraîner sur ce qui n'est pas dans le TP.
-->

---

## 🛠️ TP — la suite (35 min)

1. Reprenez là où vous en étiez : §3, puis §4 de la séance 2.
2. `ShellTest`, `CommandTest`, `HelpTest` verts, sans `@Disabled`.
3. Socle fini ? 🔵 §5 et §6, ou l'atelier streams.
4. Un commit à chaque test qui passe.

<!--
Durée : 35 min (hors budget du cours)
Repérer ceux qui n'ont pas fini le §2 : c'est la priorité, le rendu de la S4 en dépend.
-->

---

## Avant de partir — 5 minutes

- `mvn test`, commit, et **push** sur votre dépôt GitHub
- Pas fini le socle (S1 et S2, §0 à §4) ? Finissez-le avant la séance 4
- Séance 4 : 40 min de cours (plusieurs clients à la fois), puis le **rendu**
- Le TP est **noté**, avec des questions à l'oral : expliquer votre code, puis le modifier

> Pas de code que vous ne savez pas expliquer dans votre dépôt.

<!--
Durée : 5 min
Vérifier que chacun a poussé. Noter ceux qui sont encore loin du §4 de la S2 : les relancer avant la S4.
S'il reste du temps : projeter le corrigé du QCM, juste après cette slide (annexe du deck enseignant).
enseignant: prive/qcms/s3-qcm-note-s2-corrige.md
-->
