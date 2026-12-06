# Cadrage pédagogique — Cours Java (rentrée 2026/2027)

Document de référence : il fixe **ce que le cours doit transmettre**. Toute réécriture des supports, du TP ou de l'évaluation part d'ici.

## Contexte

- **Public** : M1 informatique, hétérogène. Des profils cybersécurité avec peu de bases en développement, et des profils avec un an d'alternance.
- **Volume** : **16h au total**, soit 4 séances de 4h. Cours, pratique et évaluation (plusieurs notes par élève) tiennent dans ce volume.
- **Version** : **Java 25 (LTS)**. On enseigne uniquement des fonctionnalités finales, jamais de preview.
- **Cours magistral** : environ **60 à 75 min par séance**. Le reste du temps va à la pratique et à l'évaluation.
- **Domaine d'illustration** : une **appli de livraison de repas** (plats, commandes, clients ; modèle de référence `cours/modele/DeliveryModel.java`). Décision du 2026-11-29 : on ne nomme plus FoodFast dans les nouveaux supports (le nom reste dans la S1, déjà faite, et dans le thème `foodfast.css`). Le TP porte sur un autre domaine : **ShortLink**, un raccourcisseur de liens (`tp/shortlink/`), choisi par tous les étudiants en S1. Mini-Redis (`tp/miniredis/`) reste disponible en parcours autonome, sans être maintenu. Les supports ne font pas référence à des questions de TP précises.

## Objectif global

> À la fin du module, l'étudiant sait écrire en Java moderne une petite application métier **structurée en objets et testée**. Il sait aussi **repérer et corriger les erreurs classiques de robustesse et de sécurité**.

## Acquis d'apprentissage (ce qui est évalué)

| # | L'étudiant est capable de… | Séance |
|---|---|---|
| AA1 | Écrire, compiler et exécuter un programme Java (types, conditions, boucles, méthodes), puis le construire et le tester avec Maven et JUnit | S1 |
| AA2 | Modéliser un domaine avec des classes, des `record` et des `enum`, en appliquant l'encapsulation et des invariants | S2 |
| AA3 | Utiliser l'héritage, les interfaces et le polymorphisme | S2 |
| AA4 | Choisir et utiliser la bonne collection (`List`, `Set`, `Map`) et expliquer le rôle d'`equals`/`hashCode` | S2 |
| AA5 | Transformer et agréger des données avec les lambdas et l'API Stream | S3 |
| AA6 | Gérer les erreurs avec des exceptions métier, sans masquer les erreurs ni divulguer d'information | S3 |
| AA7 | Identifier et corriger une race condition et une injection SQL | S3 (injection SQL), S4 (race condition) |

## Décisions prises

1. **JDBC en S3, concurrence en S4** (décidé le 2026-11-28) : le TP est rendu en S4, donc ce qui y est enseigné ne peut plus entrer dans le TP noté. JDBC et l'injection SQL passent en S3, à la place des fichiers : le `LinkStore` écrit en S2 y devient une interface, avec une seconde implémentation JDBC. La concurrence reste en S4, avec le serveur HTTP qui lui donne du sens ; elle est évaluée par les questions orales du rendu. *Révisé par la décision 9 : `LinkStore` ne devient pas une interface JDBC dans le TP, et le serveur HTTP est supprimé.*
2. **Pas de module de remise à niveau en autonomie** : les étudiants ne le feraient pas. La séance 1 reprend les bases en classe. Pour les étudiants avancés, le support détaillé de S1 propose des défis 🟣 pour qu'ils ne s'ennuient pas.
3. **Héritage** : abordé en cours (`extends`, `super`, `@Override`, classe abstraite, et « composition plutôt qu'héritage »), puis approfondi dans le support détaillé.
4. **Sécurité** : un **fil rouge léger**, avec au moins un point 🔒 par séance. En 2026, une base en sécurité est obligatoire pour tout développeur.
5. **Deux supports par séance** :
   - **Slides** (`cours/slides/`) pour la présentation : peu de texte, du code court, une idée par slide.
   - **Support détaillé** (`cours/supports/`) à partager : explications complètes, code complet et compilé, approfondissements et bonus.
6. **IA : autorisée, mais l'évaluation porte sur ce qu'elle ne fait pas à la place de l'étudiant** (décidé le 2026-10-29, voir « IA et évaluation » ci-dessous).
7. **Évaluation multi-notes, allégée** (décidé le 2026-11-28, à la demande des alternants, très chargés) : QCM diagnostique non noté en fin de S1 ; rendu S1 avant S2 ; **QCM noté en début de S2** (sur la S1) **et en début de S3** (sur la S2) ; **TP ShortLink rendu et noté en S4** (socle S1 à S3, la partie S4 en bonus), avec des questions orales pendant la séance. Plus de jalon ni de vérification orale en S2. En fin de S2 et de S3, chacun pousse son dépôt (non noté) pour repérer ceux qui décrochent. Barème : `prive/tp-shortlink/README.md`.
8. **Séance de 4h = 3h30 effectives** : deux pauses de 15 min.
9. **Retaille de S3 et S4** (décidé le 2026-12-01, appliqué le 2026-12-06) : les étudiants sont plus débutants que prévu, avec environ 1h de retard à la fin de la S2. On garde le niveau de la S2.
   - **Pas de nouveau TP** : en S3, on finit le socle de la S2 (§0 à §4) ; en S4, c'est le rendu. Le TP noté porte sur le socle S1 §0 à §4 et S2 §0 à §4 ; 🔵 et 🟣 en bonus.
   - **S3** : lambdas et streams avant le TP, exceptions et journalisation après. **JDBC réduit à 3 slides** (JDBC en une slide, injection SQL et sa correction) ; le reste de JDBC est dans le support S3 (§5). Les fichiers sortent du cours (support S3 §6, 🔵).
   - **S4** : concurrence minimale et moderne (~35 min) : threads virtuels, race condition démontrée, `AtomicInteger`, opérations atomiques de `ConcurrentHashMap`, TOCTOU. `synchronized` et les verrous : support seulement. Le serveur HTTP sort du programme.

## IA et évaluation

**Constat.** En 2026, un TP qui fonctionne ne prouve plus que l'étudiant sait coder : une IA le produit en quelques minutes. Évaluer le code rendu revient à évaluer l'accès à l'outil, et creuse l'écart entre ceux qui paient un abonnement et les autres.

**Le vrai risque pédagogique n'est pas la triche**, c'est que les débutants sautent l'étape où l'on apprend : rester bloqué, chercher, comprendre. Ils obtiennent un code qui marche sans le modèle mental qui va avec, et le découvrent en S3 ou S4, quand le projet grossit.

**Ce qu'on évalue donc** : ce que l'étudiant sait faire **devant l'enseignant, sans IA** :
- **prédire** ce que fait un code (QCM « prédisez la sortie ») ;
- **expliquer** son propre code ;
- **modifier** ce code pour une nouvelle règle ;
- **juger** si une réponse est juste, avec un test.

Le code rendu ne compte qu'accompagné de son explication : les questions orales du rendu S4 (expliquer, puis modifier) et les QCM portent l'essentiel.

**Règles annoncées en S1** (slide « Les règles du jeu ») :
1. L'IA est autorisée ; vous êtes évalués sans elle.
2. Cherchez 15 min seul avant de demander ; demandez une explication, pas du code.
3. Vos tests ont le dernier mot, pas l'IA.
4. Pas de code que vous ne savez pas expliquer dans votre dépôt.

**Pourquoi le TP s'y prête** : chaque comportement de ShortLink est fixé par un test fourni, et les tests de correction du rendu en ajoutent que l'étudiant n'a pas. Les cas limites (`@` dans l'URL, débordement de `decode`, code supprimé redonné) sont souvent ratés par un code généré. Pour les profils cyber, relire du code qu'on n'a pas écrit et y trouver la faille est le métier.

**Piste à tester** : un atelier en S2 ou S3, « demandez une méthode à l'IA, puis trouvez avec les tests ce qui ne va pas » (15 min).

**Limites assumées** : l'oral prend du temps (≈ 1h pour 20 étudiants, pendant le TP de S4) et reste en partie subjectif ; une grille à 3 niveaux et une banque de questions commune le rendent défendable, pas parfait.

## Niveaux

| Badge | Niveau | Où |
|---|---|---|
| 🟢 | **Socle** : indispensable, évalué | Slides et support |
| 🔵 | **Approfondissement** : pour comprendre plus finement | Surtout le support, parfois une slide |
| 🟣 | **Bonus** : étudiants avancés, Java moderne | Support uniquement |
| 🔒 | **Sécurité** : fil rouge | Slides et support |

## Contenu par séance

### S1 — Les bases du langage (AA1)
- **🟢 En cours** :
  - JDK, JVM et bytecode (bref).
  - Premier programme en *compact source file* (`void main()`, `IO.println`, JEP 512), puis la forme classe et `public static void main` nécessaire dans un projet.
  - Types primitifs et références, `String`, `var`.
  - Opérateurs utiles, `==` contre `equals` pour les `String`.
  - `if`/`else`, `switch` en expression, boucles `for`/for-each/`while`.
  - Tableaux, méthodes `static` (paramètres, retour).
  - Méthodes de `String` et `StringBuilder`.
  - Maven (structure, `pom.xml` minimal en Java 25, `mvn test`) et un premier test JUnit.
- **🔒** :
  - Débordement d'entier (`Math.addExact`).
  - Valider les entrées (bornes, formats) avant de les utiliser.
- **🔵 et 🟣 dans le support** :
  - Text blocks, `import module` (JEP 511), surcharge, portée.
  - Défis pour les avancés (algorithme de Luhn, robustesse d'un mot de passe…).
- **❌ Supprimé** : pièges d'opérateurs façon certification OCP (ordre d'évaluation, `- - x`, exemples Zoo et Meerkat).

### S2 — De la donnée à l'objet (AA2, AA3, AA4)
L'ordre est imposé, car chaque notion s'appuie sur la précédente :
1. **Classe et objet** : constructeur, `this`, encapsulation (`private`, invariants vérifiés dans le constructeur, pas de setters systématiques), `static` contre instance.
2. **`enum`** (`DishSize`, `OrderStatus` avec `switch`) et **`record`** (`Dish`, avec constructeur compact).
3. **Types riches** : `BigDecimal` (démo `0.1 + 0.2`, `compareTo` contre `equals`), `LocalDateTime`, `UUID`.
4. **Héritage** : `User` → `Customer`, `Courier` ; `extends`, `super(...)`, `@Override`, `abstract`, `Object` comme racine ; composition plutôt qu'héritage.
5. **Interfaces et polymorphisme** : `Discount` et ses implémentations ; interface ou classe abstraite.
6. **Collections** : `List`, `Set`, `Map` (des interfaces !), `ArrayList`, `HashSet`, `HashMap`, `merge`/`getOrDefault`, `List.of`, `getFirst`/`getLast`. Usage des génériques (`List<Dish>`). Contrat `equals`/`hashCode`/`toString`.
7. **`Optional`** : `findOrderById`, `orElseThrow`, et les pièges.
- **🔒** :
  - Immutabilité et copies défensives (`getItems()` non modifiable).
  - Invariants vérifiés à la construction.
  - Un `equals`/`hashCode` incorrect fait « perdre » des données.
- **🔵 et 🟣 dans le support** :
  - Écrire ses propres génériques, méthodes `default` des interfaces.
  - `LinkedList`, `TreeMap`, `LinkedHashMap` et leurs complexités.
  - Interfaces `sealed` et pattern matching dans `switch`.
  - Code avant `super()` (JEP 513).
- **❌ Supprimé** : getters et setters générés à la chaîne, `Date`/`Calendar`.

### S3 — Rendre l'application intelligente et robuste (AA5, AA6, AA7 pour l'injection SQL)
Retaillée le 2026-12-06 (décision 9). QCM noté sur la S2 en ouverture.
- **🟢 Partie 1, avant le TP (~40 min)** :
  - Interface fonctionnelle, lambda (de `Discount` en classe à la lambda), `Predicate`/`Function`/`Consumer`/`Supplier`/`Comparator`, références de méthodes.
  - Streams : `filter`, `map`, `sorted`, `limit`, `toList()`, `count`, `anyMatch`, `findFirst`, `groupingBy`, somme de `BigDecimal` avec `reduce`. Pièges : évaluation paresseuse, effets de bord, liste non modifiable.
- **🟢 Partie 2, après la deuxième pause (~30 min)** :
  - Exceptions : hiérarchie, checked ou unchecked ; `try`/`catch`/`finally`, try-with-resources ; exception métier ; `Optional` ou exception ; ne jamais avaler une exception.
  - Journalisation avec `System.Logger`.
  - **JDBC en 3 slides** : `Connection`, `PreparedStatement`, `ResultSet` ; l'injection SQL et sa correction.
- **🔒** : fuite d'information par les messages d'erreur (CWE-209), pas de données personnelles dans les logs, injection SQL (concaténation contre `?`), secrets hors du code (en notes).
- **TP** : finir le socle de la S2. Ceux qui ont fini passent à la **fiche bonus** (`tp/shortlink/enonce/bonus.md`, B1 à B6), qui reste valable en S4 pendant les oraux : `top` et `stats` avec des streams, `domains` sans boucle, « Erreur interne » sans fuite, un `LinkStore` thread-safe, un `JdbcLinkStore`. Tout est en bonus.
- **🔵 et 🟣 dans le support** : `flatMap`, `toMap`, streams parallèles, Gatherers, exceptions checked dans les lambdas, variable `_`, transitions avec `IllegalStateException`, injection dans les logs, JDBC complet (schéma, mapping, moindre privilège, transactions), fichiers (§6). Un atelier 🛠️ par partie (§1.8, §2.13, §3.12, §5.10).

### S4 — Plusieurs clients à la fois, et le rendu (AA7 pour la race condition)
Retaillée le 2026-12-06 (décision 9). Pas de QCM.
- **🟢 Concurrence (~35 min)** :
  - Pourquoi la concurrence ; `ExecutorService` en try-with-resources avec threads virtuels.
  - Race condition démontrée pour de vrai : les incréments se perdent. Correction : `AtomicInteger`.
  - `ConcurrentHashMap` : thread-safe appel par appel ; `get` puis `put` contre `merge` ; opérations atomiques (`merge`, `putIfAbsent`, `compute`, `remove`).
  - 🔒 TOCTOU, « vérifier puis agir » : code promo à usage unique, corrigé avec `remove`.
  - L'immuabilité comme meilleure protection.
- **🔵 Observer la JVM (~5 min, décidé le 2026-12-06)** : les outils en une slide (VisualVM, jconsole, JFR et Mission Control, jcmd), puis seulement VisualVM en démo, sur un programme qui fuit de la mémoire (support S4 §3, fiche bonus B7). Non évalué : pour les plus avancés.
- **Rendu du TP** : le reste de la séance. Les étudiants finissent et poussent ; l'enseignant passe poser ses questions (expliquer, puis modifier).
- **🔵 et 🟣 dans le support** : `synchronized` et les verrous, stock avec `compute`, deadlocks, TOCTOU sur les fichiers, scoped values (JEP 506), hachage de mots de passe (PBKDF2), API KDF (JEP 510), danger de la désérialisation. Atelier 🛠️ §1.14.
- **❌ Supprimé** : serveur HTTP, JDBC (passé en S3), sérialisation Java comme pratique, Security Manager.

## Ce qui reste à faire après les supports

- ~~Nouveau TP~~ : fait, Mini-Redis puis ShortLink (`tp/shortlink/`), seul TP suivi.
- ~~Dispositif d'évaluation multi-notes~~ : fait, puis allégé (décision 7).
- ~~Slides S2 à S4 au format de la S1~~ : fait (S3 et S4 le 2026-12-06).
- ShortLink : ~~énoncé S2~~ (fait : `record Link`, `LinkStore`, hiérarchie `Command`, l'héritage est dans le socle) ; ~~énoncés S3 et S4~~ (abandonnés, décision 9) ; restent les tests de correction et la **grille du rendu final**, avec la banque de questions de l'oral (`prive/tp-shortlink/README.md`).
- ~~QCM~~ : diagnostique S1, QCM noté de S2 (sur S1) et de S3 (sur S2) faits (`prive/qcms/`). Le contenu de S3 et S4 est évalué par l'oral du rendu.
- ~~Déplacer JDBC vers la S3, sortir les fichiers du cours S3~~ : fait.
- Support S1 : ajouter `TreeMap`, `entrySet`, `lastIndexOf`, `throw` dans un `catch` (utilisés par l'énoncé ShortLink S1).
- Tuteur IA (`AGENTS.md`, Gem, GPT…).
