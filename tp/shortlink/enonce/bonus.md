# Vous avez fini ? La fiche bonus

**Pour qui** : vous avez fini le socle 🟢 de la séance 2 (jusqu'au §4 compris), et `mvn test` passe. Pas avant : le rendu noté porte sur le socle, et un socle fini vaut plus que trois bonus.

**Avant cette fiche**, faites si ce n'est pas déjà fait :
- les 🔵 de la séance 2 : §5 (deux niveaux d'héritage) et §6 (une commande de plus) ;
- les 🔵 de la séance 1 : §5 (le domaine d'une URL) et §6 (relire un code).

**Comment ça marche** : les exercices sont **indépendants**. Prenez-les dans l'ordre que vous voulez. Chacun met en pratique un morceau du cours de la séance 3 ou 4 sur **votre** ShortLink. Tout est en **bonus** pour le rendu de la séance 4, et l'enseignant peut vous en parler à l'oral.

| | Exercice | Niveau | Durée | Cours utile |
|---|---|---|---|---|
| B1 | `top 3` : les liens les plus ouverts | 🔵 | 25 min | S3 §2.3, §2.4 |
| B2 | `stats` : quelques chiffres | 🔵 | 15 min | S3 §2.3, §2.5 |
| B3 | `domains` sans boucle | 🔵 | 15 min | S3 §2.7 |
| B4 | Un bug ne fait plus planter la console | 🔵 🔒 | 20 min | S3 §3.8, §4.1, §4.2 |
| B5 | Plusieurs utilisateurs à la fois | 🟣 | 45 min | S4 §1.4 à §1.8 |
| B6 | Les liens dans une base de données | 🟣 🔒 | 1 h et plus | S3 §3.9, §5 |
| B7 | Regarder ShortLink travailler, avec VisualVM | 🔵 | 25 min | S4 §3 |

**Les fichiers de test** : sur [github.com/mehdi-elke/java-lecture](https://github.com/mehdi-elke/java-lecture), **Code → Download ZIP**, puis le dossier `tp/shortlink/bonus/test/` (et `bonus/main/` pour B7). Chaque exercice dit quel fichier copier dans `src/test/java/shortlink/`.

**La règle** : un exercice = un commit. Les tests déjà en place restent verts.

---

## B1. 🔵 `top 3` : les liens les plus ouverts (25 min)

**Fichier de test** : `TopTest.java`. **À écrire** : `TopCommand`, enregistrée dans le `Shell`.

`top <n>` affiche les `n` liens les plus ouverts, du plus ouvert au moins ouvert, avec la même ligne que `list` :

```text
shortlink> top 2
4c93 -> https://b.example (3 clics)
4c94 -> https://c.example (1 clic)
```

- Moins de `n` liens : on les affiche tous. Aucun lien : `(aucun lien)`.
- À clics égaux, l'ordre de création est gardé.
- `n` n'est pas un nombre, ou vaut 0 ou moins : `Erreur : nombre invalide`. On vérifie le nombre **avant** de regarder s'il y a des liens.
- Sans argument : `Erreur : usage : top <n>`. C'est déjà le travail de `Command.execute`.

**Pas à pas**

1. Une classe `TopCommand extends Command`, avec `super("top <n>", "les n liens les plus ouverts", 1)` et une ligne `register(...)` dans le `Shell`.
2. Lire le nombre : `Integer.parseInt(args.get(0))` lève une `NumberFormatException` sur `"abc"`. Attrapez-la et répondez `Erreur : nombre invalide`. Une saisie fausse n'est pas un bug, l'utilisateur doit avoir une réponse.
3. Le pipeline, à partir de `store.all().stream()` :
   - trier avec `sorted(Comparator.comparingInt(Link::clicks).reversed())` ;
   - garder les `n` premiers avec `limit(n)` ;
   - transformer chaque lien en sa ligne avec `map` ;
   - recoller les lignes avec `collect(Collectors.joining("\n"))`. `joining` met le séparateur **entre** les éléments, jamais à la fin.
4. La ligne `4c92 -> … (2 clics)` existe déjà dans `ListCommand`. Ne la recopiez pas : sortez-la dans une méthode de `Link`, par exemple `public String toLine()`, puis utilisez-la dans `list` **et** dans `top`.

**Questions**
- Pourquoi les liens à clics égaux restent-ils dans l'ordre de création ? Indice : la documentation de `Stream.sorted` dit que le tri est *stable*.
- `store.all()` rend une liste non modifiable. Pourquoi `sorted` ne pose-t-il aucun problème ?

## B2. 🔵 `stats` : quelques chiffres (15 min)

**Fichier de test** : `StatsTest.java`. **À écrire** : `StatsCommand`, avec `super("stats", "quelques chiffres", 0)` et une ligne `register(...)` dans le `Shell`.

```text
shortlink> stats
liens : 3
clics : 3
jamais ouverts : 1
```

- `liens` : le nombre de liens.
- `clics` : le total des clics. Pour sommer des `int`, utilisez `mapToInt(Link::clicks).sum()`. `mapToInt` donne un `IntStream`, un stream de nombres qui sait faire `sum()`.
- `jamais ouverts` : le nombre de liens à 0 clic, avec `filter` et `count()`.

Appelez `store.all()` **une seule fois** et gardez la liste dans une variable : les trois chiffres parlent alors des mêmes liens.

## B3. 🔵 `domains` sans boucle (15 min)

**Prérequis** : la commande `domains` de la séance 1 (§5 🔵). **Fichier de test** : aucun. `DomainTest` existe déjà et doit rester vert.

Réécrivez `DomainsCommand` **sans aucune boucle**, avec un stream :

```java
Map<String, Long> counts = links.stream()
        .collect(Collectors.groupingBy(link -> Urls.domain(link.url()),
                TreeMap::new, Collectors.counting()));
```

C'est le `groupingBy` du cours (S3 §2.7), avec un argument de plus au milieu : `TreeMap::new` choisit la `Map` à fabriquer. Une `TreeMap` garde ses clés triées, ce qui donne l'ordre alphabétique. Construisez ensuite le texte avec un second stream sur `counts.entrySet()` et `Collectors.joining("\n")`.

Gardez le cas « aucun lien » au début, avec son `if` : sur un stream vide, `joining` rend `""`, pas `(aucun lien)`.

**Question** : comparez avec votre version de la séance 1. Laquelle est la plus lisible ? Les deux sont acceptables.

## B4. 🔵 🔒 Un bug ne fait plus planter la console (20 min)

**Fichier de test** : `InternalErrorTest.java`. **À modifier** : `Shell.execute`.

Aujourd'hui, si une commande a un bug et lève une exception, la console s'arrête et affiche la trace de pile. Le test enregistre une commande buggée, dont l'exception contient un mot de passe : `mot de passe de la base : s3cr3t`.

Ce qu'on veut :
- l'utilisateur voit seulement `Erreur interne`, sans le message de l'exception (CWE-209, support S3 §4.2) ;
- les détails vont dans le **log**, pour le développeur ;
- la console continue de marcher.

**Pas à pas**

1. Dans `Shell`, un logger : `private static final System.Logger LOG = System.getLogger(Shell.class.getName());` (support S3 §4.1).
2. Entourez **le seul** appel `command.execute(args)` d'un `try` / `catch (RuntimeException e)`.
3. Dans le `catch` : `LOG.log(System.Logger.Level.ERROR, "Erreur dans la commande " + command.name(), e);`, puis `return "Erreur interne";`.

Lancez `InternalErrorTest`. Le test passe, et le message de l'exception apparaît dans la console de test : c'est le log, et c'est voulu.

**Questions**
- Pourquoi ne pas répondre `"Erreur : " + e.getMessage()` à l'utilisateur ?
- On attrape `RuntimeException`, pas `Throwable`. Qu'est-ce qu'une `OutOfMemoryError`, et pourquoi ne faut-il pas la cacher derrière « Erreur interne » ?
- Ce `catch` n'avale-t-il pas l'exception (support S3 §3.8) ? Qu'est-ce qui fait la différence ?

## B5. 🟣 Plusieurs utilisateurs à la fois (45 min)

**Fichier de test** : `ConcurrentLinkStoreTest.java`. **À modifier** : `LinkStore`.

Un vrai raccourcisseur d'URL reçoit des milliers de clics en même temps. Le test lance des milliers de threads virtuels sur **le même** `LinkStore` (support S4 §1.3) :
- 1 000 threads cliquent 100 fois chacun : il faut exactement 100 000 clics ;
- 10 000 threads créent un lien chacun : il faut 10 000 codes différents ;
- 1 000 threads suppriment le même lien : un seul doit recevoir `true`.

Lancez-le d'abord sur votre `LinkStore` de la séance 2. Les deux premiers tests échouent, avec des chiffres différents à chaque fois. Le troisième passe souvent quand même : un test de concurrence vert ne prouve rien : ce sont des race conditions (support S4 §1.4). Trouvez, dans votre code, la ligne où deux threads se marchent dessus. Dans `click`, c'est le même bug que le « get puis put » du cours.

**Deux solutions, au choix**

1. **La plus simple** : ajoutez `synchronized` à chaque méthode publique de `LinkStore` (support S4 §1.6). Un seul thread à la fois entre dans le magasin. C'est correct et c'est accepté.
2. 🟣 **Sans verrou**, avec les outils du cours :
   - `nextId` devient un `AtomicLong`, et `getAndIncrement()` donne un numéro différent à chaque thread (support S4 §1.5).
   - Vérifiez l'URL (`Urls.isValid`) **avant** de prendre un numéro : un numéro pris ne se rend pas.
   - La `LinkedHashMap` devient une `ConcurrentHashMap` (support S4 §1.7). `click` utilise `computeIfPresent(code, (c, link) -> …)` : lire, calculer et écrire en une seule opération. La lambda reçoit la clé et l'ancienne valeur, et rend la nouvelle. `computeIfPresent` rend la nouvelle valeur, ou `null` si la clé n'existait pas : `Optional.ofNullable(...)` en fait le résultat de `click`.
   - Une `ConcurrentHashMap` ne garde pas l'ordre de création, que `all()` doit respecter (`LinkStoreTest`). Une piste : ranger dans la `Map` un petit `record` qui contient le lien **et** son rang de création, puis trier dans `all()` avec `Comparator.comparingLong(...)`, l'équivalent de `comparingInt` pour un `long`.
   - Attention : une `ConcurrentHashMap` refuse `null`. `find(null)` lève alors une `NullPointerException`, là où la `LinkedHashMap` rendait un `Optional` vide. Aucun test ne le vérifie, mais c'est un changement de comportement à connaître.
   - 🟣 Si vous avez les alias : le `Set` des codes devient `ConcurrentHashMap.newKeySet()`. Sa méthode `add` rend `false` si le code y était déjà : elle vérifie et réserve en un seul appel, sans TOCTOU (support S4 §1.8).

**Questions**
- Le test passe. Est-ce une **preuve** que votre `LinkStore` est thread-safe ?
- Avec la solution 1, deux utilisateurs qui ouvrent deux liens différents s'attendent l'un l'autre. Est-ce aussi vrai avec la solution 2 ?

## B6. 🟣 🔒 Les liens dans une base de données (1 h et plus)

**Fichier de test** : `JdbcLinkStoreTest.java`. **À écrire** : une interface `LinkStore` et une classe `JdbcLinkStore`. Le projet a déjà la dépendance H2 dans le `pom.xml`.

Aujourd'hui, les liens disparaissent quand on quitte la console. On va les garder dans une base H2, sans changer une seule commande.

**Pas à pas**

1. **`LinkStore` devient une interface.** Dans IntelliJ, clic droit sur `LinkStore` → *Refactor* → *Extract* → *Interface…*. Cochez *Rename original class and use interface where possible*, nommez la classe `MemoryLinkStore` et cochez toutes les méthodes publiques. IntelliJ renomme la classe, crée l'interface `LinkStore` et remplace `new LinkStore()` par `new MemoryLinkStore()` partout, tests compris.
   - Déplacez la constante `FIRST_ID` dans l'interface (IntelliJ ne le fait pas seul) : les constantes d'une interface sont `public static final` d'office. Le `Shell` garde `LinkStore.FIRST_ID`.
   - `mvn test` doit rester vert. Les commandes n'ont pas changé : elles reçoivent un `LinkStore`, et ne savent pas lequel. C'est le polymorphisme de la séance 2.
   - Si vous avez fait B5, remplacez aussi `new LinkStore()` par `new MemoryLinkStore()` dans `ConcurrentLinkStoreTest`.
2. **`JdbcLinkStore implements LinkStore`**, avec un constructeur `JdbcLinkStore(Connection connection)`. Le constructeur crée la table si elle n'existe pas :
   ```sql
   CREATE TABLE IF NOT EXISTS links (
       rank   BIGINT AUTO_INCREMENT PRIMARY KEY,
       code   VARCHAR(12)   NOT NULL UNIQUE,
       url    VARCHAR(2000) NOT NULL,
       clicks INT           NOT NULL
   )
   ```
   `rank` donne l'ordre de création, pour `all()` : `ORDER BY rank`. `AUTO_INCREMENT` : la base remplit elle-même cette colonne, l'`INSERT` ne la donne pas. `BIGINT` est le `long` de SQL : on le lit avec `rs.getLong(...)`.
3. **Le numéro suivant** doit être gardé **dans la base** : un code supprimé ne doit jamais être redonné, même après un redémarrage. H2 a pour cela les séquences :
   - `CREATE SEQUENCE IF NOT EXISTS link_ids START WITH 1000000` dans le constructeur ;
   - `SELECT NEXT VALUE FOR link_ids` donne le numéro suivant (un `long`, `rs.getLong(1)`), à passer à `Codes.encode`.
   - Vérifiez l'URL (`Urls.isValid`) **avant** de prendre un numéro : un numéro pris dans la séquence ne se rend pas, et `aRefusedUrlDoesNotUseACode` échouerait.
4. **Toutes les requêtes** sont des `PreparedStatement` avec des `?` (support S3 §5.5 à §5.7). Aucune concaténation : un code ou une URL est une valeur, jamais du SQL. Le test essaie `x' OR '1'='1`, et une URL qui contient une apostrophe.
5. **`click`** en une seule requête : `UPDATE links SET clicks = clicks + 1 WHERE code = ?`. `executeUpdate()` rend le nombre de lignes modifiées : `0` veut dire que le code n'existe pas.
6. **Les exceptions** : JDBC lève des `SQLException`, qui sont *checked*. L'interface ne déclare pas de `throws`, et les commandes n'auraient rien de sensé à en faire. Créez une `StorageException extends RuntimeException` et enveloppez chaque `SQLException` dedans, **en gardant la cause** : `throw new StorageException("recherche d'un lien", e);` (support S3 §3.9). Avec B4, l'utilisateur verra « Erreur interne ».
7. **Les alias** ne sont pas demandés ici. Si votre interface a `create(url, alias)`, `JdbcLinkStore` peut lever `UnsupportedOperationException`.
8. 🟣 **Pour de vrai** : ajoutez au `Shell` un constructeur `Shell(LinkStore store)`. Le constructeur sans argument devient `this(new MemoryLinkStore())`. Dans `Main` (pour une fois, vous le modifiez), ouvrez `DriverManager.getConnection("jdbc:h2:./data/shortlink")` dans un try-with-resources, et passez un `JdbcLinkStore` au `Shell`. `getConnection` lève une `SQLException`, *checked* : `main` déclare `throws SQLException`. Créez un lien, quittez, relancez : le lien est toujours là. Le dossier `data/` est déjà dans le `.gitignore`.

**Questions**
- Avec `"SELECT … WHERE code = '" + code + "'"`, que se passe-t-il pour une URL qui contient une apostrophe ? Et pour le code `x' OR '1'='1` dans `delete` ?
- Pourquoi `clicks = clicks + 1` dans la requête, plutôt que lire le lien, ajouter 1 en Java, puis écrire ? Faites le lien avec B5.
- Les commandes n'ont pas changé d'une ligne. Quel principe de la séance 2 le permet ?

## B7. 🔵 Regarder ShortLink travailler, avec VisualVM (25 min)

**Fichier fourni** : copiez `bonus/main/LoadDemo.java` dans `src/main/java/shortlink/`. **Fichier de test** : aucun. **À écrire** : vos réponses aux questions, dans un fichier texte ou en commentaire de commit.

`LoadDemo` crée 1 000 liens, puis un thread nommé `charge` les ouvre sans fin, des centaines de milliers de fois par seconde, en passant par `shell.execute("open …")` comme un vrai utilisateur.

1. Installez VisualVM et lisez le support S4 §3.4.
2. Lancez `LoadDemo` (▶ dans IntelliJ). Il affiche son PID et attend Entrée pour s'arrêter.
3. Dans VisualVM, attachez-vous à `LoadDemo`, puis répondez :
   - **Onglet *Monitor*, graphique *Heap*.** Des dents de scie : pourquoi ? Pensez à ce que fait `withOneMoreClick` sur un `record` immuable. Cliquez sur *Perform GC* : y a-t-il une fuite mémoire ?
   - **Onglet *Threads*.** Trouvez `charge`. Que fait `main` ?
   - **Onglet *Sampler* → *CPU*.** Laissez tourner 20 secondes. Quelles sont les trois méthodes **de votre code** (`shortlink.…`) où le programme passe le plus de temps ? Pourquoi celles-là, à chaque clic ?
4. **Question pour l'oral** : on pourrait aller plus vite en supprimant des vérifications du constructeur de `Link`. Est-ce une bonne idée ? Qu'est-ce qu'on perdrait ?

Il n'y a pas de bonne réponse unique pour les chiffres : ils dépendent de votre code et de votre machine. Ce qui compte, c'est de savoir lire les graphiques et d'expliquer ce que vous voyez.

---

## Avant de partir

- [ ] `mvn test` passe, avec les tests de chaque exercice bonus fait.
- [ ] Un commit par exercice, **poussé** sur votre dépôt GitHub.
- [ ] Vous savez répondre aux questions des exercices que vous avez faits : l'enseignant peut vous les poser à l'oral.
