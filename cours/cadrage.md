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

1. **JDBC en S3, concurrence en S4** (décidé le 2026-11-28) : le TP est rendu en S4, donc ce qui y est enseigné ne peut plus entrer dans le TP noté. JDBC et l'injection SQL passent en S3, à la place des fichiers : le `LinkStore` écrit en S2 y devient une interface, avec une seconde implémentation JDBC. La concurrence reste en S4, avec le serveur HTTP qui lui donne du sens ; elle est évaluée par les questions orales du rendu.
2. **Pas de module de remise à niveau en autonomie** : les étudiants ne le feraient pas. La séance 1 reprend les bases en classe. Pour les étudiants avancés, le support détaillé de S1 propose des défis 🟣 pour qu'ils ne s'ennuient pas.
3. **Héritage** : abordé en cours (`extends`, `super`, `@Override`, classe abstraite, et « composition plutôt qu'héritage »), puis approfondi dans le support détaillé.
4. **Sécurité** : un **fil rouge léger**, avec au moins un point 🔒 par séance. En 2026, une base en sécurité est obligatoire pour tout développeur.
5. **Deux supports par séance** :
   - **Slides** (`cours/slides/`) pour la présentation : peu de texte, du code court, une idée par slide.
   - **Support détaillé** (`cours/supports/`) à partager : explications complètes, code complet et compilé, approfondissements et bonus.
6. **IA : autorisée, mais l'évaluation porte sur ce qu'elle ne fait pas à la place de l'étudiant** (décidé le 2026-10-29, voir « IA et évaluation » ci-dessous).
7. **Évaluation multi-notes, allégée** (décidé le 2026-11-28, à la demande des alternants, très chargés) : QCM diagnostique non noté en fin de S1 ; rendu S1 avant S2 ; **QCM noté en début de S2** (sur la S1) **et en début de S3** (sur la S2) ; **TP ShortLink rendu et noté en S4** (socle S1 à S3, la partie S4 en bonus), avec des questions orales pendant la séance. Plus de jalon ni de vérification orale en S2. En fin de S2 et de S3, chacun pousse son dépôt (non noté) pour repérer ceux qui décrochent. Barème : `prive/tp-shortlink/README.md`.
8. **Séance de 4h = 3h30 effectives** : deux pauses de 15 min.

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

### S3 — Rendre l'application intelligente, robuste et persistante (AA5, AA6, AA7 pour l'injection SQL)
- **🟢 En cours** :
  - Interface fonctionnelle, lambda (de `Discount` en classe à la lambda), `Predicate`/`Function`/`Consumer`/`Supplier`/`Comparator`, références de méthodes.
  - Streams : `filter`, `map`, `sorted`, `limit`, `toList()`, `count`, `anyMatch`, `Collectors.groupingBy`, somme de `BigDecimal` avec `reduce`. Pièges : évaluation paresseuse, stream à usage unique, pas d'effets de bord.
  - Exceptions :
    - hiérarchie, checked ou unchecked ;
    - `try`/`catch`/`finally`, try-with-resources ;
    - exceptions métier (`OrderNotFoundException`) ;
    - ne jamais avaler une exception, ni renvoyer `0` ou `null` « par défaut ».
  - Journalisation avec `System.Logger` plutôt que `printStackTrace` (une slide).
  - **JDBC (~20 min, venu de S4)** : H2 en mémoire, `Connection` avec try-with-resources, `PreparedStatement`, `ResultSet` vers des objets. Dans le TP, le `LinkStore` de S2 devient une interface, avec une seconde implémentation JDBC : on crée une interface quand une seconde implémentation la justifie.
- **🔒** :
  - Fuite d'information par les messages d'erreur (CWE-209).
  - Pas de données personnelles dans les logs, injection dans les logs.
  - **Injection SQL démontrée** (concaténation contre paramètres), secrets hors du code (variables d'environnement).
- **🔵 et 🟣 dans le support** :
  - `Collectors.toMap`, `flatMap`, streams parallèles (et pourquoi les éviter).
  - Gatherers (JDK 24), variable anonyme `_`.
  - Transactions, moindre privilège.
- **❌ Sorti du cours** (pour faire la place à JDBC) : les fichiers (`Path`, `Files`), le `flatMap` et un « Prédisez la sortie » passent dans le support.

### S4 — Plusieurs clients à la fois, et le rendu (AA7 pour la race condition)
- **🟢 Concurrence (~30 à 40 min)** :
  - Pourquoi la concurrence ; `ExecutorService` en try-with-resources avec virtual threads.
  - Race condition démontrée pour de vrai : les incréments se perdent.
  - Corrections : `AtomicInteger`, `synchronized`, `ConcurrentHashMap` et ses opérations atomiques (`merge`, `compute`, `putIfAbsent`).
  - 🔒 TOCTOU, « vérifier puis agir » : code promo à usage unique, stock.
  - Le serveur HTTP du JDK (`HttpServer`) : chaque requête sur son thread, d'où la concurrence.
- **Rendu du TP** : le reste de la séance. Les étudiants terminent et poussent ; l'enseignant passe poser ses questions (expliquer, modifier). Le TP de S4 (serveur web, clics concurrents) compte en bonus.
- **🔵 et 🟣 dans le support** :
  - Hachage de mots de passe (PBKDF2) ; l'API KDF (JEP 510) et pourquoi HKDF n'est pas fait pour hacher des mots de passe.
  - Scoped values (JEP 506).
- **❌ Supprimé** :
  - JDBC : passé en S3.
  - Sérialisation Java : seulement un encadré 🔒 dans le support sur le danger de la désérialisation.
  - I/O fichiers détaillées.
  - Security Manager (désactivé depuis le JDK 24).

## Ce qui reste à faire après les supports

- ~~Nouveau TP~~ : fait, Mini-Redis puis ShortLink (`tp/shortlink/`), seul TP suivi.
- ~~Dispositif d'évaluation multi-notes~~ : fait, puis allégé (décision 7).
- Slides S2 à S4 au format de la S1 : ateliers 🛠️ autonomes, deux pauses, passage au TP, QCM.
- ShortLink : ~~énoncé S2~~ (fait : `record Link`, `LinkStore`, hiérarchie `Command`, l'héritage est dans le socle), énoncés S3 et S4, corrigés, tests de correction du rendu final, conducteurs.
- QCM : diagnostique S1 fait (`prive/qcms/`) ; QCM noté de début de S2 (sur S1) et de début de S3 (sur S2) à écrire. Le contenu de S3 et S4 est évalué par le TP rendu en S4.
- Déplacer JDBC et l'injection SQL des slides et du support S4 vers la S3 ; sortir les fichiers du cours S3.
- Support S1 : ajouter `TreeMap`, `entrySet`, `lastIndexOf`, `throw` dans un `catch` (utilisés par l'énoncé ShortLink S1).
- Tuteur IA (`AGENTS.md`, Gem, GPT…).
