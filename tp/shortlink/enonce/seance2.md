# Séance 2 — Des objets et de l'héritage

**Objectif** : à la fin de la séance, chaque commande de la console est une classe, et le `Shell` n'a plus de `switch`. Ajouter une commande revient à écrire une classe, sans toucher au reste.

**Vous travaillez dans** : **votre** projet ShortLink de la séance 1. Pas de nouveau projet : vous ajoutez quatre fichiers fournis, puis vous transformez votre code pas à pas.

**Cours utile** : support de la séance 2, §1.3 (encapsulation et invariants), §1.4 (méthodes métier), §2.4 et §2.5 (`record`, constructeur compact), §4.2 et §4.3 (`extends`, `super`, `@Override`, `abstract`), §4.5 (composition), §4.8 (patron de méthode), §5.3 (polymorphisme), §6.9 (copie défensive), §7.2 (`Optional`).

| § | Exercice | Niveau | Durée |
|---|---|---|---|
| 0 | Reprendre son projet | 🟢 | 15 min |
| 1 | Un lien, un `record` | 🟢 | 20 min |
| 2 | Le magasin de liens | 🟢 | 40 min |
| 3 | Une commande, une classe | 🟢 | 35 min |
| 4 | Toutes les commandes, plus de `switch` | 🟢 | 40 min |
| 5 | Deux niveaux d'héritage | 🔵 | 25 min |
| 6 | Une commande de plus, sans rien casser | 🔵 | 10 min |
| 7 | Les alias reviennent ; interface ou classe abstraite ? | 🟣 | |

Les durées sont celles d'un étudiant à l'aise ; si vous découvrez Java, comptez une fois et demie plus. **En séance, visez la fin du §3** (au minimum : §2 fini). **Avant la séance 3, finissez le socle 🟢, jusqu'au §4 compris** : le QCM de la séance 3 porte sur ce qu'il fait pratiquer.

**Où on va.** Aujourd'hui, `Shell` fait tout : il garde les liens, il choisit la commande, il exécute chaque commande. À la fin de la séance, chaque responsabilité a sa classe :

```text
  Shell ── Map<String, Command> ──►  Command (abstract)
                                       ├── execute(args) : vérifie le nombre d'arguments, puis run(args)
                                       └── run(args)     : abstract, chaque commande écrit le sien
                                            │
                    ┌───────────┬───────────┼───────────┬────────────┐
                AddCommand  OpenCommand ClicksCommand DeleteCommand ListCommand

  Chaque commande a un LinkStore ──►  Map<String, Link>       Link : record (code, url, clicks)
```

---

## 0. 🟢 Reprendre son projet (15 min)

1. Ouvrez votre projet ShortLink. Lancez `mvn test` et faites un commit : c'est votre point de départ.
2. **Où en êtes-vous de la séance 1 ?**
   - `CodesIsValidTest`, `UrlsIsValidTest` et `CodesEncodeTest` (§1 à §3 de la S1) doivent passer : la séance 2 s'en sert. Si ce n'est pas le cas, commencez par là.
   - Les commandes `open`, `clicks`, `delete`, `list` (§4 de la S1) ne sont pas finies ? **Ne les finissez pas dans l'ancien `Shell`.** Vous les écrirez directement sous forme de classes au §4. Suivez quand même chaque étape : elles disent quoi faire dans les deux cas.
   - 🟣 Vous avez fait les alias (S1 §7) ? Mettez `@Disabled` sur les **seuls tests d'alias** : `addWithAnAlias`, `anAliasCannotStealAFutureSequentialCode`, et vos tests de la règle cassée. Pas sur toute la classe : les tests de `Codes.random` restent actifs. Les alias reviennent au §7.
3. Récupérez les fichiers de la séance 2 : sur [github.com/mehdi-elke/java-lecture](https://github.com/mehdi-elke/java-lecture), **Code → Download ZIP**, puis le dossier `tp/shortlink/seance2/` :
   - copiez les quatre fichiers de `main/` (`Link`, `LinkStore`, `Command`, `CodeCommand`) dans `src/main/java/shortlink/` ;
   - gardez `test/` de côté : chaque exercice vous dira quel fichier de test copier dans `src/test/java/shortlink/`.
4. `mvn test` : rien n'a changé, les nouveaux fichiers ne sont encore utilisés par personne. Commit : « Séance 2 : fichiers fournis ».

**`cannot find symbol` sur `Map`, `Optional`, `TreeMap`…** : il manque un `import java.util.…;` en haut du fichier. Dans IntelliJ, cliquez sur le mot en rouge puis Alt+Entrée (⌥⏎ sur Mac) → *Import class*. Vrai pour toute la séance.

**La règle de toute la séance** : vous changez la **structure** du code, pas son **comportement**. Les tests de la séance 1 doivent rester verts après chaque étape. S'ils passent au rouge, revenez en arrière (le dernier commit) plutôt que de chercher longtemps. (Une seule exception, au §4, pour ceux qui n'avaient pas fini la S1 : elle est signalée.) C'est pour cela qu'on commite souvent.

## 1. 🟢 Un lien, un `record` (20 min)

**Fichier de test** : copiez `LinkTest.java`. **À compléter** : `Link.java` (copié au §0, ne créez pas un second fichier).

En S1, un lien était éparpillé dans deux `Map` : l'URL dans l'une, les clics dans l'autre. Un `record` les regroupe :

```java
public record Link(String code, String url, int clicks) { ... }
```

Java écrit pour vous le constructeur, `code()`, `url()`, `clicks()`, `equals`, `hashCode` et `toString` (support §2.4).

**Pas à pas**

1. Les **invariants**, dans le constructeur compact (support §2.5) : un code valide (`Codes.isValid`), une URL valide (`Urls.isValid`), des clics positifs ou nuls. Sinon :
   ```java
   throw new IllegalArgumentException("code invalide : " + code);
   ```
   Même forme pour l'URL (`"URL invalide : " + url`) et les clics. `Codes.isValid(null)` et `Urls.isValid(null)` rendent déjà `false` : n'ajoutez **pas** `Objects.requireNonNull` (vu en cours), qui lèverait une `NullPointerException` alors que `LinkTest` attend une `IllegalArgumentException`.
2. `withOneMoreClick()` : un `record` ne se modifie pas, ses champs sont `final`. `clicks++` ne compile pas. On rend donc un **nouveau** lien :
   ```java
   return new Link(code, url, clicks + 1);
   ```

**Pourquoi des invariants** 🔒 : si le constructeur refuse tout lien incorrect, alors **un `Link` qui existe est forcément correct**. Plus besoin de revérifier l'URL partout où on s'en sert : c'est vérifié une fois, au seul endroit où un lien naît.

Ajoutez un test à vous dans `LinkTest`, sous `// Écrivez ici au moins un test à vous` (par exemple : un lien à 0 clic est accepté, ou une URL `ftp://` est refusée). `mvn test` : `LinkTest` passe. Commit.

## 2. 🟢 Le magasin de liens (40 min)

**Fichier de test** : copiez `LinkStoreTest.java`. **À compléter** : `LinkStore.java` (copié au §0), puis brancher votre `Shell` dessus.

`LinkStore` garde les liens et le compteur. Le reste du programme ne voit pas ses champs : il passe par ses méthodes (`create`, `find`, `click`, `delete`, `all`). C'est l'**encapsulation** (support §1.3) : personne ne peut, par erreur, redonner un code ou mettre un nombre de clics négatif.

**Pas à pas**

1. Les champs, `private` :
   ```java
   private final Map<String, Link> links = new LinkedHashMap<>(); // ordre de création
   private long nextId = FIRST_ID;
   ```
2. `create(url)` : fabriquez le `Link` **avant** d'avancer le compteur. Si l'URL est invalide, le constructeur de `Link` lève l'exception, et le code n'est pas perdu (test `aRefusedUrlDoesNotUseACode`) :
   ```java
   Link link = new Link(Codes.encode(nextId), url, 0);
   nextId++;
   ```
   puis rangez le lien dans `links`, et rendez-le.
3. `find(code)` rend un `Optional<Link>` (support §7.2) : `links.get(code)` rend `null` pour un code inconnu, et `Optional.ofNullable(...)` transforme ce `null` en `Optional.empty()`.
4. `click(code)` : cherchez le lien, remplacez-le dans la `Map` par `withOneMoreClick()`, et rendez le nouveau. Code inconnu : `Optional.empty()`. Avec `if (found.isEmpty())` puis `found.get()`, c'est très bien.
5. `delete(code)` : `links.remove(code)` rend l'ancien lien, ou `null` s'il n'y en avait pas. D'où `return links.remove(code) != null;`.
6. `all()` 🔒 : ne rendez pas `links.values()` directement, l'appelant pourrait vider votre `Map` à travers elle. Rendez une **copie non modifiable** : `List.copyOf(links.values())` (support §6.9).

**Brancher le `Shell` sur le magasin.** `LinkStoreTest` passe ? Remplacez maintenant dans `Shell` les deux `Map` et `nextId` par un seul champ :

```java
private final LinkStore store = new LinkStore();
```

Puis corrigez chaque méthode qui ne compile plus :

| Avant (S1) | Après |
|---|---|
| `String code = Codes.encode(nextId);` et `nextId++;` dans `add` | à supprimer : c'est `create` qui donne le code |
| `links.put(code, url)` et `clicks.put(code, 0)` dans `add` | `store.create(url).code()` |
| `links.containsKey(code)` | `store.find(code).isPresent()` |
| un clic de plus dans `clicks`, puis `links.get(code)` | `store.click(code).orElseThrow().url()` |
| `clicks.get(code)` | `store.find(code).orElseThrow().clicks()` |
| `links.remove(code)` et `clicks.remove(code)` | `store.delete(code)` |
| `links.isEmpty()` dans `list` et 🔵 `domains` | `store.all().isEmpty()` |
| la boucle sur `links.entrySet()` | `for (Link link : store.all())`, avec `link.code()`, `link.url()`, `link.clicks()` |
| 🔵 la boucle sur `links.values()` dans `domains` | `for (Link link : store.all())`, avec `Urls.domain(link.url())` |

`orElseThrow()` rend le lien, ou lève une exception si l'`Optional` est vide. Ici il ne l'est jamais : le code a été vérifié juste avant.

- Votre §4 de la S1 n'est pas fini : seul `add` change. C'est tout.
- 🟣 Vous aviez les alias : supprimez la branche alias de `add`, votre `Set` des codes utilisés et la boucle qui saute les codes pris ; `add` n'accepte plus qu'un argument. Tout cela revient, dans `LinkStore`, au §7.
- Les tests `CodesEncodeTest` et `CodesDecodeTest` utilisent `Shell.FIRST_ID` : gardez la constante dans `Shell`, en écrivant `public static final long FIRST_ID = LinkStore.FIRST_ID;`.

Ajoutez un test à vous dans `LinkStoreTest`. `mvn test` : tous les tests de la séance 1 qui passaient passent encore. Commit.

## 3. 🟢 Une commande, une classe (35 min)

**Fichier de test** : copiez `CommandTest.java` à la fin de l'exercice. **À écrire** : `Command.execute`, `AddCommand`, et la `Map` des commandes dans `Shell`.

Relisez vos méthodes `open`, `clicks`, `delete` de la S1 : elles commencent toutes par vérifier le nombre d'arguments, puis font leur travail. La classe abstraite `Command` écrit le déroulé **une seule fois** ; chaque commande écrit seulement son travail. C'est le **patron de méthode** (support §4.8).

**Pas à pas**

1. Lisez `Command.java`. Repérez : les champs `private`, le constructeur `protected` (seules les sous-classes l'appellent), `execute` qui est `final`, et `run` qui est `abstract`.
2. Écrivez `execute` : si `args.size()` n'est pas `argCount`, répondez `"Erreur : usage : " + usage`, sinon `return run(args);`.
3. Créez `AddCommand.java`. C'est le modèle des autres commandes, recopiez-le en le lisant :
   ```java
   package shortlink;

   import java.util.List;

   /** add <url> : crée un lien. */
   public final class AddCommand extends Command {

       private final LinkStore store;

       public AddCommand(LinkStore store) {
           super("add <url>", "raccourcit une URL", 1); // usage, description, nombre d'arguments
           this.store = store;
       }

       @Override
       protected String run(List<String> args) {
           String url = args.get(0);
           if (!Urls.isValid(url)) {
               return "Erreur : URL invalide";
           }
           return "Lien créé : " + store.create(url).code();
       }
   }
   ```
   - `extends Command` : `AddCommand` **est une** `Command`. Elle hérite de `name()`, `usage()` et `execute`.
   - `super(...)` appelle le constructeur de `Command`. Écrivez-le en premier : c'est la convention (depuis Java 25, quelques vérifications peuvent le précéder, support §4.6, mais on n'en a pas besoin ici).
   - `@Override` : le compilateur vérifie que `run` existe bien dans `Command`, avec la même signature.
   - `run` ne vérifie pas le nombre d'arguments : `execute` l'a fait avant de l'appeler.
   - `AddCommand` **a un** `LinkStore` (composition, support §4.5). Toutes les commandes recevront **le même** magasin.
4. Dans `Shell`, ajoutez la `Map` des commandes, un constructeur, et la méthode `register` :
   ```java
   private final Map<String, Command> commands = new LinkedHashMap<>();

   public Shell() {
       register(new AddCommand(store));
   }

   public void register(Command command) {
       commands.put(command.name(), command);
   }
   ```
5. Dans `execute` du `Shell`, la variable qui contient le premier mot s'appelle sans doute `command` : renommez-la `name` (clic droit → **Refactor → Rename**, ou ⇧F6), car `command` va désigner un objet `Command`. Puis, **avant** le `switch` : si le nom est dans `commands`, exécutez cette commande.
   ```java
   Command command = commands.get(name);   // name : le premier mot, en minuscules
   if (command != null) {
       return command.execute(args);
   }
   ```
   Supprimez `case "add"` et votre ancienne méthode `add` : ils ne servent plus. (La méthode `usage(...)` du `Shell` disparaîtra au §4, quand plus personne ne l'utilisera.) Le `switch` garde les autres commandes pour l'instant.
6. Copiez `CommandTest.java` : tout doit passer. Il crée sa propre commande, `HelloCommand`, et l'ajoute au `Shell` avec `register`. Votre `Shell` l'exécute sans que vous ayez rien écrit pour elle. Ajoutez un test à vous dans `CommandTest` (par exemple : `add` sans argument répond l'usage).

**Piège** : `run` est `protected` dans `Command`. Dans `AddCommand`, vous pouvez l'écrire `protected` ou `public`, mais pas `private` : on ne peut pas restreindre l'accès d'une méthode héritée.

`mvn test`, commit.

## 4. 🟢 Toutes les commandes, plus de `switch` (40 min)

**Fichier de test** : `ShellTest` (celui de la S1), puis copiez `HelpTest.java`. **À écrire** : `OpenCommand`, `ClicksCommand`, `DeleteCommand`, `ListCommand`.

Même modèle que `AddCommand`, une classe par commande, une à la fois :

| Classe | `super(...)` | Réponses et erreurs |
|---|---|---|
| `OpenCommand` | `"open <code>", "affiche l'URL d'un code, et compte un clic", 1` | toutes celles du tableau du §4 de la S1, inchangées |
| `ClicksCommand` | `"clicks <code>", "nombre de clics d'un code", 1` | idem |
| `DeleteCommand` | `"delete <code>", "supprime un lien", 1` | idem |
| `ListCommand` | `"list", "tous les liens", 0` | idem |

**Pas à pas**

1. `OpenCommand` : créez la classe, déplacez dans son `run` le travail de votre ancienne méthode `open` **sans la vérification du nombre d'arguments** (`execute` s'en charge). Enregistrez-la dans le constructeur du `Shell`, supprimez son `case` et l'ancienne méthode. Relancez `ShellTest` : les tests de `open` passent toujours.
   - Votre `open` appelait une méthode d'aide du `Shell` (par exemple `checkCode`, suggérée en S1) ? Elle est `private` et reste dans le `Shell` : `cannot find symbol`. Recopiez-la dans la commande, en remplaçant `links.containsKey(code)` par `store.find(code).isPresent()`. Ce doublon disparaît au 🔵 §5.
   - Votre §4 de la S1 n'était pas fini ? Supprimez le `@Disabled` de `ShellTest` maintenant, et écrivez `run` à partir du tableau du §4 de la S1 : vérifiez le code (`Codes.isValid`, puis `store.find(code)`), puis `return store.click(code).orElseThrow().url();`. Les tests des commandes pas encore écrites restent rouges jusqu'à la fin du §4 : c'est normal, commitez quand même après chaque commande (c'est l'exception à la règle du §0).
2. Même chose pour `clicks`, `delete`, `list`. Après chacune : `ShellTest`, puis commit.
3. 🔵 Vous aviez écrit `domains` (S1 §5) ? Faites aussi `DomainsCommand`, `"domains", "nombre de liens par domaine", 0`.
4. Le `switch` ne contient plus que `help` et `default`. Dans `execute` du `Shell`, **remplacez tout ce qui suit la ligne `List<String> args = …`** (votre bloc `Command command = …` du §3 **et** le `switch`) par le code ci-dessous. Puis supprimez la méthode `usage(...)` du `Shell`, qui ne sert plus.
   ```java
   if (name.isEmpty()) {
       return "";
   }
   if (name.equals("help")) {
       return help();
   }
   Command command = commands.get(name);
   if (command == null) {
       return "Erreur : commande inconnue : " + words[0];
   }
   return command.execute(args);
   ```
5. `help` se construit maintenant à partir des commandes enregistrées : une nouvelle commande y apparaît toute seule. Copiez `HelpTest.java`, puis :
   ```java
   StringBuilder text = new StringBuilder();
   for (Command command : commands.values()) {
       text.append(String.format("%-16s %s", command.usage(), command.description())).append('\n');
   }
   text.append(String.format("%-16s %s", "quit", "quitter"));
   return text.toString();
   ```
   `%-16s` écrit le texte, complété par des espaces jusqu'à 16 caractères : les descriptions sont alignées.

**Le polymorphisme, là, sous vos yeux.** Dans `return command.execute(args);`, la variable `command` est de type `Command`. Mais l'objet, lui, est un `OpenCommand`, ou un `ListCommand`… `execute` appelle `run`, et Java choisit le `run` **de l'objet réel**, au moment de l'exécution (support §5.3). Le `Shell` ne connaît plus aucune commande par son nom de classe, sauf dans son constructeur.

**Pièges**
- `ListCommand` : `0 clic`, `1 clic`, `2 clics`, comme en S1.
- Une commande oubliée dans le constructeur du `Shell` répond `Erreur : commande inconnue`. `HelpTest` le repère.
- Toutes les commandes doivent recevoir **le même** `store`. Une commande qui ferait `new LinkStore()` aurait son propre magasin, vide : `add` créerait un lien que `open` ne trouverait pas.

`mvn test` : `ShellTest`, `CommandTest` et `HelpTest` passent. Commit.

## 5. 🔵 Deux niveaux d'héritage (25 min)

**Prérequis** : le §4 fini (le test crée un `OpenCommand`, un `ClicksCommand` et un `DeleteCommand`). **Fichier de test** : copiez `CodeCommandTest.java`. **À écrire** : `CodeCommand.run`, puis faire hériter `open`, `clicks` et `delete` de `CodeCommand`.

`OpenCommand`, `ClicksCommand` et `DeleteCommand` commencent toutes par la même vérification : code invalide, puis code inconnu. C'est le même problème qu'au §3, un étage plus bas, et la même solution : une classe abstraite intermédiaire.

```text
Command  ──►  CodeCommand (abstract)  ──►  OpenCommand, ClicksCommand, DeleteCommand
              run(args) : final, vérifie le code, puis runOn(link)
              runOn(link) : abstract
```

**Pas à pas**

1. Écrivez `CodeCommand.run` : prenez `args.get(0)`, répondez `Erreur : code invalide` ou `Erreur : code inconnu`, sinon `return runOn(...)` avec le lien trouvé.
2. Faites passer les deux premiers tests de `CodeCommandTest` : ils utilisent leur propre sous-classe, `PeekCommand`. Le troisième passera après l'étape 3.
3. Changez `OpenCommand` : `extends CodeCommand`, le constructeur appelle `super("open <code>", "affiche l'URL d'un code, et compte un clic", store)` (la même description qu'au §4). **Supprimez** sa méthode `run` (elle est `final` dans `CodeCommand`), son champ `store` (`CodeCommand` a le sien, accessible par `store()`) et, si vous en aviez une, sa copie de `checkCode`. Écrivez à la place :
   ```java
   @Override
   protected String runOn(Link link) {
       store().click(link.code());
       return link.url();
   }
   ```
   Plus aucune vérification : quand `runOn` est appelée, le lien existe. Puis `clicks` et `delete`.

**Questions**
- `CodeCommand.run` est `final`. Que pourrait faire une sous-classe si elle ne l'était pas ? Pourquoi est-ce un problème de sécurité ? (support §4.8, encadré 🔒)
- Le champ `store` de `CodeCommand` est `private`, et les sous-classes y accèdent par la méthode `store()`. Pourquoi pas un champ `protected` ? (support §4.2, le piège)

## 6. 🔵 Une commande de plus, sans rien casser (10 min)

**Fichier de test** : copiez `InfoTest.java`. **À écrire** : `InfoCommand`.

`info <code>` affiche tout ce qu'on sait d'un lien, sur trois lignes :

```text
code : 4c92
url : https://foodfast.fr/menu
clics : 1
```

`code :`, `url :` et `clics :` sont des étiquettes fixes (`clics : 1`, pas `clic : 1`). Un `\n` entre les lignes, pas à la fin.

Une classe qui hérite de `CodeCommand`, avec `super("info <code>", "tout sur un lien", store)`, et une ligne `register(...)` dans le `Shell`. Comptez : un fichier créé, et un seul fichier modifié, le `Shell`, pour une ligne. Avec le `switch` de la S1, il aurait fallu un `case`, une méthode, la vérification du code recopiée une quatrième fois, et une ligne dans `help`.

## 7. 🟣 Les alias reviennent ; interface ou classe abstraite ?

1. **Les alias.** `add <url> <alias>` doit refonctionner : réactivez `BonusTest` (et votre test de la règle cassée).
   - `LinkStore` : ajoutez `public Link create(String url, String alias)`, une **surcharge** de `create`. Le magasin doit se souvenir de **tous** les codes donnés, même supprimés : votre `Set` de la S1 vient ici.
   - `create(url)` ne doit jamais donner un code déjà pris par un alias (`anAliasCannotStealAFutureSequentialCode`). Gardez la règle du §2 : cherchez le numéro libre dans une variable locale, créez le `Link`, et seulement ensuite avancez `nextId`.
   - `create(url, alias)` lève `IllegalArgumentException("code déjà pris")` si l'alias a déjà été donné. `AddCommand` vérifie d'abord l'URL puis l'alias (`Codes.isValid`), et attrape l'exception avec un `try`/`catch` (comme au §6 de la S1) pour répondre `Erreur : code déjà pris`.
   - `AddCommand` accepte 1 **ou** 2 arguments, alors que `execute` est `final` et compare à un seul nombre. Sans toucher aux autres commandes, comment faire ? Indice : sortez la comparaison de `execute` dans une méthode `protected boolean acceptsArgs(int count)`, que `AddCommand` redéfinit. L'usage reste `add <url>` (`HelpTest` le vérifie).
2. **Interface ou classe abstraite ?** Essayez d'écrire `Command` comme une `interface`. Qu'est-ce qui ne marche plus ? (Pensez aux champs, au constructeur, et à `final`.) Notez votre réponse : on en reparle en séance 3, où `LinkStore` deviendra une interface, avec deux implémentations.

---

## Avant de partir

- [ ] `mvn test` passe.
- [ ] `LinkTest`, `LinkStoreTest`, `CommandTest`, `ShellTest` et `HelpTest` sont dans votre projet, sans `@Disabled`, et passent.
- [ ] Au moins un test à vous dans `LinkTest`, `LinkStoreTest` et `CommandTest`.
- [ ] Le `Shell` n'a plus de `switch`.
- [ ] 🟣 Si vous aviez fait les alias : `BonusTest` est réactivé en entier et passe.
- [ ] Tout est commité **et poussé** sur votre dépôt GitHub (non noté, mais l'enseignant regarde qui avance).
