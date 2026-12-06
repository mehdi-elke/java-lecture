# Séance 4 — Plusieurs clients à la fois

> **Objectifs** : **AA7** — identifier et corriger une race condition.
> Plus précisément, à la fin de cette séance, vous savez :
> - lancer des tâches concurrentes avec un `ExecutorService` et des threads virtuels ;
> - reconnaître une race condition et la corriger avec `AtomicInteger` ou les opérations atomiques de `ConcurrentHashMap` ;
> - reconnaître un TOCTOU (« vérifier puis agir ») et le rendre atomique.
>
> **Prérequis** : S2 (`Map`, `record`, immuabilité), S3 (lambdas, exceptions, try-with-resources).
>
> **Comment lire ce support** : 🟢 indispensable · 🔵 pour approfondir · 🟣 bonus · 🔒 sécurité · 🛠️ atelier, à faire sur votre machine

Jusqu'ici, nos programmes n'avaient qu'**un seul utilisateur à la fois**. Une vraie application en sert des centaines en même temps : c'est la **concurrence**. Le bug typique est la *race condition* (des données perdues) ; la faille typique est le *TOCTOU* (une vérification contournée). Les exemples viennent toujours de l'appli de livraison de repas des séances 2 et 3.

**Deux parcours.** Vous découvrez Java ? En séance, le cours ne montre que l'essentiel : §1.1 à §1.5, §1.7 et §1.8. Lisez ces paragraphes, puis faites l'atelier **🛠️ À vous** du §1.14. Le reste de la séance est consacré au rendu du TP. Vous connaissez déjà Java ? Ajoutez `synchronized` et les verrous (§1.6, §1.8), le stock avec `compute` (§1.9), les deadlocks (§1.10), les scoped values (§1.12), et la partie 2 (mots de passe, KDF, désérialisation), à lire en priorité pour les profils cybersécurité. La partie 3 montre comment observer une application qui tourne, avec VisualVM.

**JDBC et l'injection SQL** sont passés en séance 3 : voir le support de la séance 3, §5.

Tous les exemples marqués `// Fichier :` sont compilés et exécutés avec Java 25. La plupart sont des *compact source files* : lancez-les avec `java Nom.java`.

---

## 1. Concurrence

### 1.1 🟢 Pourquoi la concurrence ?

**Le problème.** Vendredi, 19 h 55. Des centaines de clients valident leur panier dans la même seconde. Pour chaque commande, la plateforme doit :

- prévenir le restaurant (appel réseau, environ 100 ms) ;
- enregistrer la commande en base (environ 10 ms) ;
- envoyer un e-mail de confirmation (environ 200 ms).

Traitées **une par une**, 1 000 commandes demandent plus de 5 minutes. Le 1 000ᵉ client attend 5 minutes devant son écran. Pendant ces 300 ms par commande, le processeur ne fait **rien** : il attend le réseau.

**La solution** : traiter plusieurs commandes **en même temps**, chacune dans son propre *thread* (fil d'exécution). Un serveur web Java fait exactement cela : une requête HTTP, un thread.

**Le prix à payer** : les threads d'un même programme **partagent la mémoire** (le tas). Deux threads qui modifient le même objet au même moment peuvent le corrompre. C'est le sujet de toute cette partie.

> Concurrence et parallélisme ne sont pas synonymes. La **concurrence** consiste à gérer plusieurs tâches en cours en même temps, éventuellement en les entrelaçant sur un seul cœur. Le **parallélisme** consiste à exécuter réellement plusieurs calculs au même instant, sur plusieurs cœurs. Les bugs de cette séance apparaissent dès qu'il y a concurrence.

### 1.2 🟢 Lancer des tâches : `ExecutorService`

**Pourquoi pas `new Thread(...)` ?** On peut créer un thread à la main :

```java
Thread t = new Thread(() -> notifyRestaurant(order));
t.start();
```

Mais il faut ensuite attendre chaque thread (`join()`), gérer les erreurs de chacun, ne pas en oublier… Dans un vrai programme, on confie ce travail à un **`ExecutorService`** : on lui soumet des tâches, il les exécute et gère leur cycle de vie.

**Comment ?** Depuis Java 19, `ExecutorService` est `AutoCloseable` : on l'utilise dans un **try-with-resources**, comme une connexion ou un fichier (S3). À la sortie du bloc, `close()` **attend la fin de toutes les tâches soumises**, puis libère les threads. Plus besoin de `shutdown()` + `awaitTermination()` + gestion d'interruption.

```java
// Fichier : NotifyRestaurants.java
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// Simule l'appel réseau au restaurant : 100 ms d'attente, puis un accusé de réception.
String notifyRestaurant(int orderNumber) throws InterruptedException {
    Thread.sleep(Duration.ofMillis(100));
    return "order-" + orderNumber + " reçue par le restaurant";
}

void main() throws Exception {
    long start = System.nanoTime();
    List<Future<String>> receipts = new ArrayList<>();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 1; i <= 10_000; i++) {
            int n = i; // une lambda ne capture que des variables (effectivement) finales
            receipts.add(executor.submit(() -> notifyRestaurant(n)));
        }
    } // close() attend que les 10 000 tâches soient terminées

    long ms = Duration.ofNanos(System.nanoTime() - start).toMillis();
    IO.println(receipts.size() + " restaurants prévenus en " + ms + " ms");
    IO.println("Dernier accusé : " + receipts.getLast().get());
}
```

Sortie typique (la durée varie selon la machine) :

```
10000 restaurants prévenus en 127 ms
Dernier accusé : order-10000 reçue par le restaurant
```

10 000 appels de 100 ms chacun, soit 1 000 secondes en séquentiel, terminés en moins d'une seconde.

Quelques points à noter :

- `submit(...)` renvoie un **`Future<T>`** : une promesse de résultat. `future.get()` attend le résultat, ou relance l'exception de la tâche enveloppée dans une `ExecutionException`.
- Une lambda qui **renvoie une valeur** est un `Callable<T>` : elle a le droit de lever des exceptions vérifiées (ici `InterruptedException`). Une lambda qui ne renvoie rien est un `Runnable` : pas d'exception vérifiée.

> ❌ **Piège : l'exception avalée.** Si une tâche soumise avec `submit` lève une exception et que personne n'appelle `get()` sur son `Future`, l'exception est **perdue en silence**. C'est exactement ce que S3 interdit (« ne jamais avaler une exception »).
> ✅ Récupérez les `Future` et appelez `get()`, ou bien gérez et journalisez l'erreur **dans** la tâche.

### 1.3 🟢 Les threads virtuels

**Pourquoi ?** Un thread « classique » (dit **thread plateforme**) correspond à un thread du système d'exploitation. Il coûte environ 1 Mo de pile, et sa création est lente. On ne peut pas en créer des centaines de milliers. D'où l'habitude historique des *pools* de taille fixe (`Executors.newFixedThreadPool(10)`) : 10 threads se partagent toutes les tâches. Avec 10 threads et des tâches de 100 ms, l'exemple précédent prendrait 100 secondes.

**Comment ?** Un **thread virtuel** (Java 21, JEP 444, final) est un thread géré par la JVM, pas par le système. Il coûte quelques centaines d'octets. Quand il **attend** (réseau, base de données, `sleep`), la JVM le « décroche » du thread système qui le portait, et ce thread système exécute un autre thread virtuel pendant ce temps. On peut donc en créer **des millions**.

`Executors.newVirtualThreadPerTaskExecutor()` crée **un nouveau thread virtuel par tâche**.

| Tâche | Bon choix | Pourquoi |
|---|---|---|
| Bloquante : réseau, JDBC, fichiers, appels HTTP | **Threads virtuels** | Le thread passe son temps à attendre : autant qu'il ne coûte rien |
| Calcul intensif : chiffrement, compression, calcul | Pool fixe, `newFixedThreadPool(nombre de cœurs)` | Plus de threads que de cœurs n'accélère pas le calcul |

Règles pratiques :

- **On ne met pas les threads virtuels en pool** : ils sont jetables, on en crée un par tâche.
- Ce qu'on limite, c'est la **ressource rare** derrière : le nombre de connexions à la base (taille du pool de connexions), le nombre d'appels simultanés à une API (un `Semaphore`).
- Depuis le JDK 24 (JEP 491), un thread virtuel qui attend dans un bloc `synchronized` libère bien son thread porteur. L'ancien conseil « remplacer `synchronized` par `ReentrantLock` avec les threads virtuels » est donc **obsolète** en Java 25.

> Les threads virtuels rendent la concurrence **bon marché**. Ils ne la rendent pas **sûre** : une race condition reste une race condition, virtuelle ou non.

### 1.4 🟢 Race condition : le compteur qui perd des commandes

**Le problème.** La plateforme compte les commandes passées, pour le tableau de bord. Mille clients passent chacun mille commandes (c'est un test de charge). Le compteur devrait afficher 1 000 000.

```java
// Fichier : RaceDemo.java
import java.util.concurrent.Executors;

class OrderCounter {
    private int count = 0;

    void increment() {
        count++; // ❌ lire, ajouter 1, écrire : trois étapes, pas une
    }

    int get() {
        return count;
    }
}

void main() {
    var counter = new OrderCounter();
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int t = 0; t < 1_000; t++) {
            executor.submit(() -> {
                for (int i = 0; i < 1_000; i++) counter.increment();
            });
        }
    } // ici, toutes les tâches sont terminées : pas de sleep « au hasard »
    IO.println("Commandes comptées : " + counter.get() + " (attendu : 1000000)");
}
```

Trois exécutions successives sur une machine à 12 cœurs :

```
Commandes comptées : 174491 (attendu : 1000000)
Commandes comptées : 247164 (attendu : 1000000)
Commandes comptées : 152176 (attendu : 1000000)
```

**La moitié des commandes, ou davantage, ont disparu**, et le résultat change à chaque exécution. Avec seulement 2 cœurs (`java -XX:ActiveProcessorCount=2 RaceDemo.java`), on en perd encore environ 10 %.

**Pourquoi ?** `count++` ressemble à une instruction unique, mais la machine exécute trois étapes : **lire** `count`, **calculer** `count + 1`, **écrire** le résultat. Si deux threads s'entrelacent entre ces étapes, un incrément est écrasé :

```
count = 41
Thread A                    Thread B
lit count (41)
                            lit count (41)
calcule 41 + 1 = 42
                            calcule 41 + 1 = 42
écrit 42
                            écrit 42      ← l'incrément de A est perdu
count = 42 (au lieu de 43)
```

C'est une **race condition** (condition de course) : le résultat dépend de l'ordre, imprévisible, dans lequel les threads s'exécutent.

> ❌ **Piège : « chez moi, ça marche ».** Une race condition ne se manifeste pas forcément à chaque exécution. Avec 10 threads et 10 incréments, vous obtiendrez souvent le bon résultat. Avec un seul cœur, les threads virtuels ne s'entrelacent même pas au milieu de la boucle (essayez `java -XX:ActiveProcessorCount=1 RaceDemo.java` : le compte est juste). Le bug est pourtant là, et il sortira en production, un vendredi soir. **Un test qui passe ne prouve pas l'absence de race condition.**

> ❌ **Piège : `Thread.sleep(2000)` pour « attendre la fin ».** L'ancienne version de ce cours démarrait 1 000 threads, dormait 2 secondes, puis lisait le compteur. Ce test affichait presque toujours 1 000 : chaque thread finissait son unique incrément avant que le suivant ne démarre. La démonstration ne démontrait rien. Il faut **beaucoup d'opérations par thread** pour que les threads se chevauchent, et un **vrai point d'attente** (`close()` de l'executor, ou `join()`), jamais un `sleep`.

Il y a deux familles de corrections : rendre l'opération **atomique** (§1.5), ou **interdire** à deux threads d'être dans la section critique en même temps (§1.6).

### 1.5 🟢 Correction 1 : `AtomicInteger`

**Comment ?** Le paquet `java.util.concurrent.atomic` fournit des types dont les opérations sont **atomiques** : elles s'exécutent en une seule étape indivisible, du point de vue des autres threads. Le processeur offre pour cela une instruction dédiée (*compare-and-swap*).

```java
// Fichier : AtomicCounterDemo.java
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

class OrderCounter {
    private final AtomicInteger count = new AtomicInteger();

    void increment() {
        count.incrementAndGet(); // ✅ lire + ajouter + écrire en une seule opération atomique
    }

    int get() {
        return count.get();
    }
}

void main() {
    var counter = new OrderCounter();
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int t = 0; t < 1_000; t++) {
            executor.submit(() -> {
                for (int i = 0; i < 1_000; i++) counter.increment();
            });
        }
    }
    IO.println("Commandes comptées : " + counter.get() + " (attendu : 1000000)");
}
```

```
Commandes comptées : 1000000 (attendu : 1000000)
```

Méthodes utiles d'`AtomicInteger` (et d'`AtomicLong`) :

| Méthode | Effet |
|---|---|
| `incrementAndGet()` / `decrementAndGet()` | `++x` / `--x` atomiques |
| `addAndGet(delta)` | `x += delta` atomique |
| `updateAndGet(x -> …)` | applique une fonction, de manière atomique |
| `compareAndSet(attendu, nouveau)` | écrit `nouveau` seulement si la valeur vaut encore `attendu` |

**Quand l'utiliser ?** Pour **une seule variable** : un compteur, un identifiant séquentiel. Dès que l'invariant porte sur **plusieurs variables** (« le total et le nombre de commandes doivent rester cohérents »), deux `AtomicInteger` ne suffisent plus : il faut un verrou (§1.6).

> 🔵 Pour un compteur **très** sollicité (des millions d'incréments par seconde, beaucoup de cœurs), `LongAdder` est plus rapide qu'`AtomicLong` : il répartit les incréments sur plusieurs cellules et ne fait la somme qu'à la lecture.

### 1.6 🔵 Correction 2 : `synchronized`

**Comment ?** Le mot-clé `synchronized` pose un **verrou** sur une portion de code. Chaque objet Java possède un verrou (son *moniteur*). Une méthode `synchronized` prend le verrou de `this` en entrée et le rend en sortie, même en cas d'exception. Tant qu'un thread détient le verrou, les autres attendent.

Le verrou garantit aussi la **visibilité** : ce qu'un thread a écrit avant de rendre le verrou est vu par le thread qui le prend ensuite.

Exemple : des statistiques où deux valeurs doivent rester **cohérentes entre elles** (le nombre de commandes et le chiffre d'affaires). `AtomicInteger` ne suffit pas ici.

```java
// Fichier : SalesStatsDemo.java
import java.math.BigDecimal;
import java.util.concurrent.Executors;

class SalesStats {
    private int orderCount = 0;
    private BigDecimal revenue = BigDecimal.ZERO;

    // ✅ Un seul thread à la fois exécute une méthode synchronized de CET objet.
    synchronized void record(BigDecimal orderTotal) {
        orderCount++;
        revenue = revenue.add(orderTotal);
    }

    // ✅ La lecture prend le même verrou : on ne lit jamais un état « à moitié mis à jour ».
    synchronized String summary() {
        return orderCount + " commandes, " + revenue + " €";
    }
}

void main() {
    var stats = new SalesStats();
    var total = new BigDecimal("12.50");
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int t = 0; t < 1_000; t++) {
            executor.submit(() -> {
                for (int i = 0; i < 100; i++) stats.record(total);
            });
        }
    }
    IO.println(stats.summary()); // 100000 commandes, 1250000.00 €
}
```

On peut aussi verrouiller un **bloc** plutôt qu'une méthode entière, sur un objet verrou privé. C'est la forme recommandée dans une classe publique : un code extérieur ne peut pas prendre ce verrou par erreur.

```java
private final Object lock = new Object();

void record(BigDecimal orderTotal) {
    // ... code non partagé : validation, calculs locaux (hors verrou)
    synchronized (lock) {
        orderCount++;
        revenue = revenue.add(orderTotal);
    }
}
```

> ❌ **Piège : protéger l'écriture et oublier la lecture.** Si `summary()` n'est pas `synchronized`, elle peut lire `orderCount` déjà incrémenté et `revenue` pas encore mis à jour. Elle peut même lire de vieilles valeurs en cache. **Règle : tous les accès à un état partagé et mutable passent par le même verrou**, lectures comprises.

> ❌ **Piège : `volatile` ne rend pas `count++` atomique.** Le mot-clé `volatile` garantit qu'une écriture est **vue** par les autres threads. Il ne protège pas la séquence lire-modifier-écrire : `volatile int count; count++;` perd toujours des incréments. `volatile` convient à un simple drapeau (`volatile boolean running`), pas à un compteur.

| Besoin | Outil |
|---|---|
| Un compteur, une seule variable | `AtomicInteger`, `AtomicLong`, `LongAdder` |
| Plusieurs variables à garder cohérentes | `synchronized` (ou `ReentrantLock`) |
| Une `Map` partagée | `ConcurrentHashMap` et ses opérations atomiques (§1.7) |
| Un objet qui ne change jamais | Rien : un objet **immuable** (`record`, `BigDecimal`, `String`) se partage sans risque |

Le dernier point est essentiel. Les `record` de S2 (`Dish`) sont immuables : vous pouvez les partager entre mille threads sans aucune précaution. L'immuabilité est la meilleure protection contre les race conditions.

### 1.7 🟢 `ConcurrentHashMap` et ses opérations atomiques

**Le problème.** Dans le modèle de S2, `DeliveryPlatform` stocke les commandes dans une `HashMap`. Une `HashMap` n'est **pas** conçue pour être modifiée par plusieurs threads : des écritures simultanées peuvent perdre des entrées, voire corrompre sa structure interne.

**Comment ?** `ConcurrentHashMap` est une `Map` thread-safe : chaque opération **individuelle** (`get`, `put`, `remove`…) est sûre, sans verrou global. Plusieurs threads lisent et écrivent en parallèle.

Mais attention : « thread-safe » ne s'applique qu'à **chaque appel pris isolément**. Une **suite** d'appels n'est pas atomique.

```java
// Fichier : DishPopularity.java
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

enum DishSize { SMALL, MEDIUM, LARGE }

record Dish(String name, BigDecimal price, DishSize size) {}

void main() {
    Dish pizza = new Dish("Margherita", new BigDecimal("12.50"), DishSize.MEDIUM);

    // ❌ ConcurrentHashMap, mais get puis put : deux appels séparés
    Map<Dish, Integer> unsafe = new ConcurrentHashMap<>();
    // ✅ merge : lire, additionner et écrire en une seule opération atomique
    Map<Dish, Integer> safe = new ConcurrentHashMap<>();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int t = 0; t < 1_000; t++) {
            executor.submit(() -> {
                for (int i = 0; i < 100; i++) {
                    int current = unsafe.getOrDefault(pizza, 0); // un autre thread peut écrire ici…
                    unsafe.put(pizza, current + 1);              // … et on écrase sa valeur
                    safe.merge(pizza, 1, Integer::sum);
                }
            });
        }
    }
    IO.println("get puis put : " + unsafe.get(pizza) + " pizzas (attendu : 100000)");
    IO.println("merge        : " + safe.get(pizza) + " pizzas (attendu : 100000)");
}
```

Sortie typique :

```
get puis put : 71066 pizzas (attendu : 100000)
merge        : 100000 pizzas (attendu : 100000)
```

Remarquez que `Dish`, un `record`, sert de clé : son `equals`/`hashCode` (S2) est généré à partir de ses composants. Deux `Dish` identiques comptent pour le même plat.

Les opérations atomiques de `ConcurrentHashMap` à connaître :

| Méthode | Ce qu'elle fait, atomiquement | Exemple |
|---|---|---|
| `merge(k, v, f)` | absent : met `v` ; présent : met `f(ancien, v)` | compter les plats commandés |
| `putIfAbsent(k, v)` | met `v` seulement si `k` est absent ; renvoie l'ancienne valeur ou `null` | enregistrer une commande sans en écraser une autre |
| `computeIfAbsent(k, f)` | absent : calcule et met `f(k)` | créer la liste des commandes d'un client |
| `compute(k, f)` | met `f(k, ancien)` ; si `f` renvoie `null`, supprime | décrémenter un stock (§1.9) |
| `remove(k)` | supprime et **renvoie** la valeur, ou `null` | consommer un code promo (§1.8) |
| `remove(k, v)` / `replace(k, ancien, nouveau)` | supprime ou remplace seulement si la valeur est encore celle attendue | changer un statut si personne ne l'a changé avant |

Règles pour les fonctions passées à `compute`, `merge`… : elles doivent être **courtes**, **sans effet de bord**, et ne **jamais** modifier la map elle-même (d'autres threads attendent pendant leur exécution).

> ❌ **Piège : `null` interdit.** `ConcurrentHashMap` refuse les clés et les valeurs `null` (`NullPointerException`). C'est voulu : `get(k) == null` signifie toujours « absent », jamais « présent avec la valeur `null` ».

#### `DeliveryPlatform` thread-safe

Voici la version S4 de `DeliveryPlatform`. Deux changements par rapport à S2 : la `HashMap` devient une `ConcurrentHashMap`, et `placeOrder` refuse d'**écraser** une commande existante, grâce à `putIfAbsent`.

```java
// Fichier : ThreadSafePlatform.java
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

// --- Modèle de l'appli de livraison (extrait de S2, méthodes inutiles ici retirées) ---
enum DishSize { SMALL, MEDIUM, LARGE }
enum OrderStatus { PENDING, CONFIRMED, PREPARING, IN_DELIVERY, DELIVERED, CANCELLED }

record Dish(String name, BigDecimal price, DishSize size) {
    Dish {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(size, "size");
        price = price.setScale(2, RoundingMode.HALF_UP);
    }
}

abstract class User {
    private final UUID id = UUID.randomUUID();
    private final String name;
    private final String email;
    protected User(String name, String email) {
        this.name = Objects.requireNonNull(name);
        this.email = Objects.requireNonNull(email);
    }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public abstract String role();
}

class Customer extends User {
    private final String address;
    Customer(String name, String email, String address) {
        super(name, email);
        this.address = Objects.requireNonNull(address);
    }
    public String getAddress() { return address; }
    @Override public String role() { return "CLIENT"; }
}

class Order {
    private final String id = "order-" + UUID.randomUUID();
    private final Customer customer;
    private final Map<Dish, Integer> items = new LinkedHashMap<>();
    private final LocalDateTime createdAt = LocalDateTime.now();
    private OrderStatus status = OrderStatus.PENDING;

    Order(Customer customer) { this.customer = Objects.requireNonNull(customer); }

    public void addDish(Dish dish, int quantity) {
        if (status != OrderStatus.PENDING) throw new IllegalStateException("Commande déjà validée");
        if (quantity <= 0) throw new IllegalArgumentException("Quantité invalide : " + quantity);
        items.merge(dish, quantity, Integer::sum);
    }
    public void confirm() {
        if (status != OrderStatus.PENDING || items.isEmpty()) throw new IllegalStateException("Confirmation impossible");
        status = OrderStatus.CONFIRMED;
    }
    public String getId() { return id; }
    public Customer getCustomer() { return customer; }
    public OrderStatus getStatus() { return status; }
}

// --- S4 : la plateforme devient thread-safe ---
class DeliveryPlatform {
    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    public void placeOrder(Order order) {
        // ✅ Atomique : jamais deux commandes sous le même identifiant, jamais d'écrasement silencieux.
        if (orders.putIfAbsent(order.getId(), order) != null) {
            throw new IllegalStateException("Commande déjà enregistrée : " + order.getId());
        }
    }
    public Optional<Order> findOrderById(String id) { return Optional.ofNullable(orders.get(id)); }
    public Collection<Order> getOrders() { return Collections.unmodifiableCollection(orders.values()); }
}

void main() {
    var platform = new DeliveryPlatform();
    var pizza = new Dish("Margherita", new BigDecimal("12.50"), DishSize.MEDIUM);

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < 10_000; i++) {
            int n = i;
            executor.submit(() -> {
                // Chaque commande est construite par UN seul thread, puis publiée.
                var customer = new Customer("Client " + n, "c" + n + "@example.com", n + " rue de Paris");
                var order = new Order(customer);
                order.addDish(pizza, 1);
                order.confirm();
                platform.placeOrder(order);
            });
        }
    }
    IO.println("Commandes enregistrées : " + platform.getOrders().size() + " (attendu : 10000)");

    Order first = platform.getOrders().iterator().next();
    try {
        platform.placeOrder(first); // même identifiant : refusé
    } catch (IllegalStateException e) {
        IO.println("Second enregistrement refusé : " + e.getClass().getSimpleName());
    }
}
```

> 🔵 **Et `Order`, est-il thread-safe ?** Non : `addDish` modifie une `LinkedHashMap` sans verrou. Ce n'est pas un problème tant qu'**une commande est construite par un seul thread** (le thread de la requête du client), puis publiée dans la plateforme. On appelle cela le **confinement** : un objet mutable qui ne quitte pas son thread n'a pas besoin de verrou. Si plusieurs threads devaient modifier la même commande (le livreur et le restaurant changent son statut), il faudrait synchroniser ses méthodes.

### 1.8 🔒 TOCTOU : « vérifier puis agir »

**Le problème.** Le **TOCTOU** (*Time Of Check to Time Of Use*, CWE-367) est une race condition qui devient une **faille de sécurité**. Le code **vérifie** une condition, puis **agit** en supposant qu'elle est toujours vraie. Entre les deux, un autre thread (ou un attaquant) a changé la situation.

Exemple : le code promo `BIENVENUE10` offre 10 € et ne doit servir **qu'une seule fois**. Un attaquant écrit un script qui envoie la même requête 200 fois en parallèle. C'est une attaque classique sur les sites marchands (*race condition attack* sur les coupons, cartes cadeaux, virements).

```java
// Fichier : PromoCodeRace.java
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

class InvalidPromoCodeException extends RuntimeException {
    InvalidPromoCodeException() { super("Code promo invalide ou déjà utilisé"); }
}

class PromoCodeService {
    private final Map<String, BigDecimal> unusedCodes = new ConcurrentHashMap<>();

    PromoCodeService() {
        unusedCodes.put("BIENVENUE10", new BigDecimal("10.00"));
    }

    // ❌ TOCTOU : la vérification et l'action sont deux étapes séparées
    BigDecimal redeem(String code) throws InterruptedException {
        BigDecimal amount = unusedCodes.get(code);   // CHECK : le code existe-t-il ?
        if (amount == null) throw new InvalidPromoCodeException();
        saveDiscount(code, amount);                  // fenêtre de course
        unusedCodes.remove(code);                    // USE : on le consomme
        return amount;
    }

    // Simule l'enregistrement de la remise en base : quelques millisecondes.
    private void saveDiscount(String code, BigDecimal amount) throws InterruptedException {
        Thread.sleep(Duration.ofMillis(5));
    }
}

void main() {
    var service = new PromoCodeService();
    var accepted = new AtomicInteger();
    var refused = new AtomicInteger();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < 200; i++) {                 // 200 requêtes simultanées
            executor.submit(() -> {
                try {
                    service.redeem("BIENVENUE10");
                    accepted.incrementAndGet();
                } catch (InvalidPromoCodeException e) {
                    refused.incrementAndGet();
                }
                return null;                            // Callable : sleep peut lever InterruptedException
            });
        }
    }
    IO.println("Code BIENVENUE10 accepté " + accepted.get() + " fois, refusé " + refused.get() + " fois");
}
```

```
Code BIENVENUE10 accepté 200 fois, refusé 0 fois
```

Le code à usage unique a été utilisé **200 fois** : 2 000 € de remise au lieu de 10 €.

Notez que la map est **déjà** une `ConcurrentHashMap` : chaque appel est thread-safe, mais la **séquence** `get` → … → `remove` ne l'est pas. Les 200 threads passent tous le `get` avant que le premier n'arrive au `remove`. Le `sleep` de 5 ms élargit la fenêtre pour rendre la démonstration reproductible ; sans lui, la faille existe toujours, elle est seulement plus rare. Et un attaquant sait élargir la fenêtre lui-même, en chargeant le serveur.

**La solution : une seule opération atomique qui vérifie ET agit.** `ConcurrentHashMap.remove(key)` supprime l'entrée et renvoie l'ancienne valeur, en une seule étape. Un seul thread peut recevoir le montant ; tous les autres reçoivent `null`.

```java
// Fichier : PromoCodeSafe.java
import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

class InvalidPromoCodeException extends RuntimeException {
    InvalidPromoCodeException() { super("Code promo invalide ou déjà utilisé"); }
}

interface PromoCodes {
    BigDecimal redeem(String code) throws InterruptedException;
}

// ✅ Solution 1 (préférée) : l'opération atomique de la map fait la vérification ET l'action.
class AtomicPromoCodes implements PromoCodes {
    private final Map<String, BigDecimal> unusedCodes = new ConcurrentHashMap<>();
    AtomicPromoCodes() { unusedCodes.put("BIENVENUE10", new BigDecimal("10.00")); }

    public BigDecimal redeem(String code) throws InterruptedException {
        BigDecimal amount = unusedCodes.remove(code);  // CHECK + USE en une seule étape
        if (amount == null) throw new InvalidPromoCodeException();
        saveDiscount(code, amount);                    // seul le gagnant arrive ici
        return amount;
    }
    private void saveDiscount(String code, BigDecimal amount) throws InterruptedException {
        Thread.sleep(Duration.ofMillis(5));
    }
}

// ✅ Solution 2 : un verrou qui couvre la vérification ET l'action,
// et que TOUS les accès à unusedCodes prennent.
class LockedPromoCodes implements PromoCodes {
    private final Map<String, BigDecimal> unusedCodes = new HashMap<>(); // protégée par le verrou
    LockedPromoCodes() { unusedCodes.put("BIENVENUE10", new BigDecimal("10.00")); }

    public synchronized BigDecimal redeem(String code) throws InterruptedException {
        BigDecimal amount = unusedCodes.get(code);     // CHECK…
        if (amount == null) throw new InvalidPromoCodeException();
        saveDiscount(code, amount);
        unusedCodes.remove(code);                      // … et USE sous le même verrou
        return amount;
    }
    public synchronized void addCode(String code, BigDecimal amount) {
        unusedCodes.put(code, amount);                 // même verrou pour l'écriture
    }
    private void saveDiscount(String code, BigDecimal amount) throws InterruptedException {
        Thread.sleep(Duration.ofMillis(5));
    }
}

int attack(PromoCodes service) {
    var accepted = new AtomicInteger();
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < 200; i++) {
            executor.submit(() -> {
                try {
                    service.redeem("BIENVENUE10");
                    accepted.incrementAndGet();
                } catch (InvalidPromoCodeException e) {
                    // refus attendu pour 199 requêtes sur 200
                }
                return null;
            });
        }
    }
    return accepted.get();
}

void main() {
    IO.println("remove atomique : accepté " + attack(new AtomicPromoCodes()) + " fois sur 200");
    IO.println("verrou          : accepté " + attack(new LockedPromoCodes()) + " fois sur 200");
}
```

```
remove atomique : accepté 1 fois sur 200
verrou          : accepté 1 fois sur 200
```

Comparez les deux solutions :

- **Solution 1** (opération atomique de la map) : aucun verrou à gérer, et les requêtes perdantes échouent immédiatement. C'est la solution à préférer quand l'API le permet.
- **Solution 2** (verrou) : elle fonctionne, mais **toutes** les requêtes attendent leur tour, y compris pendant les 5 ms de `saveDiscount`. Sous forte charge, c'est un goulot d'étranglement. Et elle n'est correcte que si **tous** les accès à `unusedCodes` prennent ce verrou.

> 🔒 **Sécurité — Pourquoi l'ancienne correction était fausse.** L'ancienne version de ce cours « corrigeait » un TOCTOU en ajoutant `synchronized` sur `deleteAllOrders(User user)`, qui vérifiait `user.isAdmin()`. Le verrou pris était celui de la **plateforme**. Le thread qui retirait les droits d'administrateur modifiait `user` **sans prendre ce verrou** : il n'était donc jamais bloqué. Un verrou ne protège que contre les threads qui **prennent le même verrou**. Retenez les deux conditions :
> 1. le verrou couvre la vérification **et** l'action ;
> 2. **tous** les codes qui modifient la donnée vérifiée prennent **le même** verrou.
>
> Si vous ne contrôlez pas tous ces codes, préférez une opération atomique sur la donnée elle-même.

**Reconnaître un TOCTOU** : cherchez un `if` qui teste un état partagé, suivi d'une action qui suppose que le test est toujours vrai.

| ❌ Vérifier puis agir | ✅ Atomique |
|---|---|
| `if (!map.containsKey(k)) map.put(k, v);` | `map.putIfAbsent(k, v)` |
| `if (map.containsKey(k)) { v = map.get(k); map.remove(k); }` | `v = map.remove(k)` |
| `if (stock.get(d) > 0) stock.put(d, stock.get(d) - 1);` | `stock.compute(d, …)` (§1.9) |
| `if (!Files.exists(p)) Files.writeString(p, s);` | `Files.writeString(p, s, CREATE_NEW)` (§1.11) |
| `SELECT` du stock, puis `UPDATE` en Java | `UPDATE … SET n = n - 1 WHERE n > 0`, ou contrainte `CHECK` (support de la séance 3, §5.9) |

### 1.9 🔒 TOCTOU sur le stock : la dernière portion

Même faille, autre cas : il reste **un** tiramisu, et 50 clients cliquent « Commander » en même temps. Le code ❌ `if (portions > 0) { portions = portions - 1; … }` en vend plusieurs. La correction utilise `compute` : la lecture du stock, le test et l'écriture se font **dans** l'opération atomique.

```java
// Fichier : LastPortion.java
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

class OutOfStockException extends RuntimeException {
    OutOfStockException(String dish) { super("Plus de portion disponible : " + dish); }
}

class Kitchen {
    private final Map<String, Integer> portions = new ConcurrentHashMap<>();

    void restock(String dish, int quantity) {
        portions.merge(dish, quantity, Integer::sum);
    }

    // ✅ Test et décrément dans la même opération atomique.
    // Lever une exception dans la fonction annule l'opération : la map reste inchangée.
    void reserve(String dish) {
        portions.compute(dish, (d, left) -> {
            if (left == null || left == 0) throw new OutOfStockException(d);
            return left - 1;
        });
    }

    int portionsLeft(String dish) {
        return portions.getOrDefault(dish, 0);
    }
}

void main() {
    var kitchen = new Kitchen();
    kitchen.restock("Tiramisu", 1);
    var sold = new AtomicInteger();
    var refused = new AtomicInteger();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < 50; i++) {
            executor.submit(() -> {
                try {
                    kitchen.reserve("Tiramisu");
                    sold.incrementAndGet();
                } catch (OutOfStockException e) {
                    refused.incrementAndGet();
                }
            });
        }
    }
    IO.println("Vendus : " + sold.get() + ", refusés : " + refused.get()
            + ", restant : " + kitchen.portionsLeft("Tiramisu"));
}
```

```
Vendus : 1, refusés : 49, restant : 0
```

> 🔵 Dans une vraie application, le stock vit en **base de données**, partagée par plusieurs serveurs. Un verrou Java ne protège alors que les threads d'**un seul** serveur. La vérification doit être atomique **dans la base** : `UPDATE stock SET portions = portions - 1 WHERE dish = ? AND portions > 0`, puis on vérifie le nombre de lignes modifiées (0 signifie « épuisé »). Ou bien une contrainte `CHECK (portions >= 0)` et une transaction (support de la séance 3, §5.9).

### 1.10 🔵 Deadlocks

**Le problème.** Les verrous corrigent les race conditions, mais ils en créent un autre : le **deadlock** (interblocage). Le thread A détient le verrou 1 et attend le verrou 2. Le thread B détient le verrou 2 et attend le verrou 1. Aucun des deux n'avancera jamais. Le programme ne plante pas : il **gèle**.

Exemple : la prise de commande verrouille le stock, puis la liste des commandes. L'annulation verrouille la liste des commandes, puis le stock.

```java
// Fichier : DeadlockDemo.java
import java.lang.management.ManagementFactory;
import java.util.concurrent.CountDownLatch;

void main() throws InterruptedException {
    Object stockLock = new Object();
    Object ordersLock = new Object();
    var bothHoldFirstLock = new CountDownLatch(2);

    // Threads « démons » : ils n'empêchent pas la JVM de s'arrêter à la fin de main().
    Thread.ofPlatform().daemon(true).name("prise-commande").start(() -> {
        synchronized (stockLock) {
            bothHoldFirstLock.countDown();
            awaitQuietly(bothHoldFirstLock);
            synchronized (ordersLock) { IO.println("commande enregistrée"); }
        }
    });
    Thread.ofPlatform().daemon(true).name("annulation").start(() -> {
        synchronized (ordersLock) {                  // ❌ ordre inverse
            bothHoldFirstLock.countDown();
            awaitQuietly(bothHoldFirstLock);
            synchronized (stockLock) { IO.println("commande annulée"); }
        }
    });

    Thread.sleep(500);
    long[] blocked = ManagementFactory.getThreadMXBean().findDeadlockedThreads();
    IO.println("Threads en deadlock : " + (blocked == null ? 0 : blocked.length));
}

void awaitQuietly(CountDownLatch latch) {
    try {
        latch.await();
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

```
Threads en deadlock : 2
```

Le `CountDownLatch` garantit ici que chaque thread a pris son premier verrou avant de demander le second : le deadlock se produit à chaque fois. En production, il ne se produit que de temps en temps, ce qui le rend très difficile à diagnostiquer. Sur une application gelée, la commande `jstack <pid>` affiche « Found one Java-level deadlock ».

**La solution : toujours prendre les verrous dans le même ordre.**

```java
// Fichier : DeadlockFixed.java
import java.util.concurrent.Executors;

void main() {
    Object stockLock = new Object();
    Object ordersLock = new Object();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        executor.submit(() -> {
            synchronized (stockLock) {
                synchronized (ordersLock) { IO.println("commande enregistrée"); }
            }
        });
        executor.submit(() -> {
            synchronized (stockLock) {               // ✅ même ordre : stock, puis commandes
                synchronized (ordersLock) { IO.println("commande annulée"); }
            }
        });
    }
    IO.println("Aucun deadlock");
}
```

Autres règles qui évitent les deadlocks :

- garder les sections `synchronized` **courtes**, et n'y **jamais** faire d'appel réseau ou de requête SQL ;
- ne pas appeler de code « étranger » (une lambda fournie par l'appelant, une méthode redéfinissable) en tenant un verrou ;
- préférer les opérations atomiques (`ConcurrentHashMap`, `AtomicInteger`), qui n'exposent aucun verrou ;
- avec `ReentrantLock`, `tryLock(délai)` permet d'abandonner au lieu d'attendre indéfiniment.

### 1.11 🔵🔒 TOCTOU sur les fichiers

Le TOCTOU le plus célèbre ne concerne pas une `Map`, mais le **système de fichiers**. Le code vérifie qu'un fichier n'existe pas, puis le crée. Entre les deux, un attaquant local crée à cet emplacement un **lien symbolique** vers un fichier sensible. Le programme écrit alors dans ce fichier.

```java
Path receipt = Path.of("/tmp/livraison/receipt-123.txt");

// ❌ Vérifier puis agir : une fenêtre de course entre exists et writeString
if (!Files.exists(receipt)) {
    Files.writeString(receipt, content);
}

// ✅ Une seule opération : le système crée le fichier, ou échoue
//    (FileAlreadyExistsException) s'il existe déjà, lien symbolique compris.
Files.writeString(receipt, content, StandardOpenOption.CREATE_NEW);
```

Le principe est le même que pour la `Map` : on demande au système d'exploitation de faire la vérification **et** l'action en une seule opération.

### 1.12 🟣 Scoped values (JEP 506, final en Java 25)

**Le problème.** Une requête traverse plusieurs couches : contrôleur, service, repository, journal d'audit. Le journal d'audit veut savoir **quel utilisateur** a déclenché l'action. On ne veut pas ajouter un paramètre `User currentUser` à toutes les méthodes. Historiquement, on utilisait un `ThreadLocal` : une variable dont chaque thread a sa propre copie. Mais un `ThreadLocal` est **mutable** (n'importe quel code peut le modifier), sa durée de vie est **floue** (il faut penser à `remove()`, sinon il fuit vers la tâche suivante du pool), et il coûte cher avec des millions de threads virtuels.

**Comment ?** Une `ScopedValue` (finale en Java 25) est liée à une valeur **pour la durée d'un appel**, puis elle disparaît automatiquement. La liaison est **immuable** : le code appelé peut lire la valeur, pas la remplacer.

```java
// Fichier : ScopedValueDemo.java
import java.util.concurrent.Executors;

final class RequestContext {
    static final ScopedValue<String> CURRENT_USER = ScopedValue.newInstance();
    private RequestContext() {}
}

final class AuditLog {
    static void record(String action) {
        // Lit l'utilisateur de la requête en cours, sans qu'on le passe en paramètre.
        String user = RequestContext.CURRENT_USER.orElse("anonyme");
        IO.println("[audit] " + user + " : " + action);
    }
}

final class OrderService {
    void cancel(String orderId) {
        // ... annulation de la commande
        AuditLog.record("annule " + orderId);
    }
}

void main() {
    var service = new OrderService();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        // Deux requêtes simultanées, chacune avec son utilisateur.
        executor.submit(() -> ScopedValue.where(RequestContext.CURRENT_USER, "alice@example.com")
                .run(() -> service.cancel("order-1")));
        executor.submit(() -> ScopedValue.where(RequestContext.CURRENT_USER, "bob@example.com")
                .run(() -> service.cancel("order-2")));
    }

    // Hors de tout where(...) : la valeur n'est pas liée.
    IO.println("Liée dans main ? " + RequestContext.CURRENT_USER.isBound());
    service.cancel("order-3");
}
```

Sortie (l'ordre des deux premières lignes peut varier) :

```
[audit] alice@example.com : annule order-1
[audit] bob@example.com : annule order-2
Liée dans main ? false
[audit] anonyme : annule order-3
```

À retenir :

- `ScopedValue.newInstance()` crée la clé, en général dans un champ `static final` ;
- `ScopedValue.where(clé, valeur).run(...)` (ou `.call(...)` pour renvoyer un résultat) lie la valeur pendant l'appel ;
- `get()` lit la valeur, et lève `NoSuchElementException` si elle n'est pas liée ; `isBound()` et `orElse(...)` permettent de tester.

> 🔒 Une `ScopedValue` est un bon support pour l'**identité de l'utilisateur courant** : le code profond ne peut pas la remplacer par erreur (ou par malveillance), et elle ne « fuit » pas d'une requête à la suivante comme un `ThreadLocal` oublié dans un pool.

### 1.13 🟣 À venir : la concurrence structurée (preview)

Vous croiserez peut-être `StructuredTaskScope` dans des articles. Cette API (*structured concurrency*, JEP 505) est encore en **preview** en Java 25 : elle ne compile pas sans l'option `--enable-preview`, et son API change d'une version à l'autre. Nous ne l'enseignons donc pas. Son idée mérite d'être connue : lancer plusieurs sous-tâches (appeler le restaurant **et** le service de paiement), et si l'une échoue, annuler automatiquement les autres. C'est aussi par elle que les `ScopedValue` sont transmises aux sous-tâches.

### 1.14 🛠️ À vous

Quatre exercices courts, à faire dans l'ordre. Chacun est un petit programme `void main()` : créez le fichier, puis lancez `java Nom.java` (ou ▶ dans IntelliJ).

**1. Prédire, puis vérifier** (⏱️ 5 min). Recopiez `RaceDemo.java` (§1.4). Avant de lancer : quelle valeur va s'afficher ? Lancez-le trois fois. Puis remplacez `1_000` tâches par `10` tâches de `10` incréments : que voyez-vous ? Pourquoi un test qui passe ne prouve-t-il rien ?

<details>
<summary>Ce qu'il faut observer</summary>

Avec 1 000 × 1 000, le résultat est faux et change à chaque exécution. Avec 10 × 10, il est presque toujours juste (100) : les tâches sont trop courtes pour se chevaucher. Le bug est toujours dans le code, il ne se voit simplement pas. Voir le piège « chez moi, ça marche » du §1.4.
</details>

**2. Corriger le compteur** (⏱️ 5 min). Dans votre copie de `RaceDemo.java`, remplacez le champ `int count` par un `AtomicInteger` (§1.5). Lancez trois fois : vous devez obtenir `1000000` à chaque fois.

<details>
<summary>Solution</summary>

```java
// Fichier : AtelierCounter.java
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

class OrderCounter {
    private final AtomicInteger count = new AtomicInteger();

    void increment() {
        count.incrementAndGet(); // lire, ajouter 1, écrire : une seule opération
    }

    int get() {
        return count.get();
    }
}

void main() {
    var counter = new OrderCounter();
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int t = 0; t < 1_000; t++) {
            executor.submit(() -> {
                for (int i = 0; i < 1_000; i++) counter.increment();
            });
        }
    }
    IO.println("Commandes comptées : " + counter.get()); // 1000000
}
```
</details>

**3. Compter les plats commandés** (⏱️ 10 min). Écrivez un programme qui lance 1 000 tâches virtuelles ; chacune enregistre 100 fois une commande de `"Margherita"` dans une `Map<String, Integer>` partagée. Première version : `HashMap` avec `getOrDefault` puis `put`. Deuxième version : `ConcurrentHashMap` avec `merge` (§1.7). Résultat attendu : la première version affiche moins de `100000` (ou plante), la seconde affiche `100000` à chaque fois.

<details>
<summary>Solution</summary>

```java
// Fichier : AtelierDishCount.java
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

void main() {
    Map<String, Integer> unsafe = new HashMap<>();
    Map<String, Integer> safe = new ConcurrentHashMap<>();
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int t = 0; t < 1_000; t++) {
            executor.submit(() -> {
                for (int i = 0; i < 100; i++) {
                    // ❌ deux appels séparés : un autre thread écrit entre les deux
                    unsafe.put("Margherita", unsafe.getOrDefault("Margherita", 0) + 1);
                    // ✅ lire, ajouter, écrire en une seule opération atomique
                    safe.merge("Margherita", 1, Integer::sum);
                }
            });
        }
    }
    IO.println("HashMap + get/put : " + unsafe.get("Margherita"));
    IO.println("ConcurrentHashMap + merge : " + safe.get("Margherita")); // 100000
}
```

Même une `ConcurrentHashMap` donne un résultat faux avec `getOrDefault` puis `put` : chaque appel est sûr, la **suite** d'appels ne l'est pas.
</details>

**4. 🔒 Le bon d'achat à usage unique** (⏱️ 10 min). Un bon `CADEAU20` vaut 20 € et ne doit servir qu'une fois. Écrivez `redeem(String code)` sur une `ConcurrentHashMap<String, Integer>`, puis lancez 200 tâches qui l'appellent en même temps et comptez les succès avec un `AtomicInteger`. Version ❌ : `get`, puis `Thread.sleep(5)` (l'écriture en base), puis `remove`. Version ✅ : un seul `remove` (§1.8). Résultat attendu : la version ❌ accepte le bon bien plus d'une fois ; la version ✅ exactement une fois.

<details>
<summary>Solution (version ✅)</summary>

```java
// Fichier : AtelierVoucher.java
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

final Map<String, Integer> vouchers = new ConcurrentHashMap<>(Map.of("CADEAU20", 20));

boolean redeem(String code) throws InterruptedException {
    Integer amount = vouchers.remove(code); // vérifier ET consommer, atomiquement
    if (amount == null) {
        return false;                       // déjà utilisé, ou inconnu
    }
    Thread.sleep(5);                        // simule l'écriture en base
    return true;
}

void main() {
    var accepted = new AtomicInteger();
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < 200; i++) {
            executor.submit(() -> {
                if (redeem("CADEAU20")) accepted.incrementAndGet();
                return null;                // Callable : redeem peut lever InterruptedException
            });
        }
    }
    IO.println("Bon accepté " + accepted.get() + " fois sur 200"); // 1
}
```
</details>

---

## 2. 🔒 Sécurité : pour aller plus loin

### 2.1 🔵🔒 Stocker des mots de passe : PBKDF2

**Le problème.** L'appli de livraison stocke les comptes clients. Si la base fuite (injection SQL, sauvegarde mal protégée, employé malveillant), que trouve l'attaquant ?

| Stockage | Ce que l'attaquant obtient |
|---|---|
| ❌ En clair | Tous les mots de passe, immédiatement. Et comme les gens les réutilisent, leurs autres comptes. |
| ❌ Chiffré (AES) | La clé est sur le même serveur : il la vole aussi. |
| ❌ Haché avec SHA-256 | Un GPU calcule des milliards de SHA-256 par seconde : les mots de passe courants tombent en quelques minutes. Deux clients au même mot de passe ont le même haché. |
| ✅ Haché **lentement**, avec un **sel** aléatoire | Chaque essai coûte cher, et chaque compte doit être attaqué séparément. |

**Comment ?** Une fonction de hachage de mots de passe est **volontairement lente** et **salée** :

- le **sel** est une valeur aléatoire, différente pour chaque compte, stockée avec le haché. Deux mots de passe identiques donnent deux hachés différents, et les tables précalculées (*rainbow tables*) deviennent inutiles ;
- le **facteur de coût** (ici, le nombre d'itérations) rend chaque calcul lent : environ 0,3 s pour le serveur à chaque connexion (acceptable), mais aussi 0,3 s pour chaque essai de l'attaquant (rédhibitoire).

Le JDK fournit **PBKDF2** (`PBKDF2WithHmacSHA256`). Les recommandations actuelles (OWASP) préfèrent **Argon2id**, ou à défaut bcrypt ou scrypt, disponibles via des bibliothèques (Bouncy Castle, Spring Security). PBKDF2 reste acceptable avec un nombre d'itérations élevé : OWASP recommande **600 000** pour PBKDF2-HMAC-SHA256.

```java
// Fichier : PasswordHashingDemo.java
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 600_000;   // recommandation OWASP pour PBKDF2-HMAC-SHA256
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom(); // jamais java.util.Random

    private PasswordHasher() {}

    /** Renvoie « itérations:sel:haché », à stocker tel quel en base. */
    static String hash(char[] password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);                      // un sel aléatoire par compte
        byte[] hash = pbkdf2(password, salt, ITERATIONS);
        return ITERATIONS + ":" + encode(salt) + ":" + encode(hash);
    }

    static boolean verify(char[] password, String stored) {
        String[] parts = stored.split(":");
        int iterations = Integer.parseInt(parts[0]);
        byte[] salt = Base64.getDecoder().decode(parts[1]);
        byte[] expected = Base64.getDecoder().decode(parts[2]);
        byte[] actual = pbkdf2(password, salt, iterations);
        return MessageDigest.isEqual(expected, actual); // ✅ comparaison en temps constant
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        } finally {
            spec.clearPassword();                    // efface la copie du mot de passe
        }
    }

    private static String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}

void main() {
    String alice = PasswordHasher.hash("Tiramisu-2026!".toCharArray());
    String bob = PasswordHasher.hash("Tiramisu-2026!".toCharArray()); // même mot de passe…

    IO.println("Stocké pour Alice : " + alice.substring(0, 40) + "…");
    IO.println("Même haché pour Bob ? " + alice.equals(bob));       // … hachés différents
    IO.println("Bon mot de passe : " + PasswordHasher.verify("Tiramisu-2026!".toCharArray(), alice));
    IO.println("Mauvais          : " + PasswordHasher.verify("tiramisu-2026!".toCharArray(), alice));
}
```

Sortie (le sel, donc le haché, change à chaque exécution) :

```
Stocké pour Alice : 600000:8T/8i17lBUgSOAlR2uzjgQ==:8Jo4l+vj…
Même haché pour Bob ? false
Bon mot de passe : true
Mauvais          : false
```

Les détails qui comptent :

- **`SecureRandom`**, jamais `java.util.Random` (prévisible) pour un sel, un jeton ou une clé.
- **`MessageDigest.isEqual`** compare en **temps constant**. `Arrays.equals` s'arrête au premier octet différent : en mesurant le temps de réponse, un attaquant peut en déduire combien d'octets sont justes (*timing attack*).
- **`char[]` plutôt que `String`** pour le mot de passe : un tableau peut être effacé après usage (`clearPassword()`), une `String` reste en mémoire jusqu'au passage du ramasse-miettes.
- Les **itérations sont stockées** avec le haché : le jour où vous les augmentez, les anciens comptes restent vérifiables, et on les re-hache à leur prochaine connexion.

### 2.2 🟣🔒 L'API KDF (JEP 510, finale en Java 25) : dériver des clés, pas hacher des mots de passe

Java 25 ajoute une API standard de **fonctions de dérivation de clés** : la classe `javax.crypto.KDF`, avec l'algorithme **HKDF** (RFC 5869). Son nom ressemble à PBKDF2, mais son usage est **différent**.

**À quoi sert HKDF ?** À partir d'un secret **déjà fort** (de haute entropie), comme le secret partagé obtenu par un échange de clés Diffie-Hellman ou une clé maîtresse aléatoire, HKDF fabrique **plusieurs clés indépendantes**, une par usage : une clé pour chiffrer, une autre pour signer, etc. C'est ce que fait TLS 1.3 à chaque connexion HTTPS.

```java
// Fichier : HkdfDemo.java
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.KDF;
import javax.crypto.SecretKey;
import javax.crypto.spec.HKDFParameterSpec;

void main() throws Exception {
    // Secret maître de haute entropie : 32 octets aléatoires (jamais un mot de passe).
    byte[] masterSecret = new byte[32];
    new SecureRandom().nextBytes(masterSecret);
    byte[] salt = "livraison-v1".getBytes();

    KDF hkdf = KDF.getInstance("HKDF-SHA256");

    // Deux clés indépendantes, dérivées du même secret, séparées par leur « info ».
    SecretKey encryptionKey = hkdf.deriveKey("AES", HKDFParameterSpec.ofExtract()
            .addIKM(masterSecret)
            .addSalt(salt)
            .thenExpand("chiffrement-adresses".getBytes(), 32));
    SecretKey macKey = hkdf.deriveKey("HmacSHA256", HKDFParameterSpec.ofExtract()
            .addIKM(masterSecret)
            .addSalt(salt)
            .thenExpand("signature-jetons".getBytes(), 32));

    IO.println(encryptionKey.getAlgorithm() + " : " + encryptionKey.getEncoded().length * 8 + " bits");
    IO.println(macKey.getAlgorithm() + " : " + macKey.getEncoded().length * 8 + " bits");
    IO.println("Clés différentes ? " + !HexFormat.of().formatHex(encryptionKey.getEncoded())
            .equals(HexFormat.of().formatHex(macKey.getEncoded())));

    // HKDF est conçu pour être RAPIDE : c'est exactement ce qu'on ne veut pas pour un mot de passe.
    long start = System.nanoTime();
    for (int i = 0; i < 10_000; i++) {
        hkdf.deriveData(HKDFParameterSpec.ofExtract()
                .addIKM(("motdepasse" + i).getBytes())
                .thenExpand(new byte[0], 32));
    }
    IO.println("10 000 dérivations HKDF en " + (System.nanoTime() - start) / 1_000_000 + " ms");
}
```

Sortie typique :

```
AES : 256 bits
HmacSHA256 : 256 bits
Clés différentes ? true
10 000 dérivations HKDF en 53 ms
```

L'API en trois étapes :

1. `KDF.getInstance("HKDF-SHA256")` choisit l'algorithme (`HKDF-SHA384` et `HKDF-SHA512` existent aussi) ;
2. `HKDFParameterSpec.ofExtract().addIKM(secret).addSalt(sel).thenExpand(info, longueur)` décrit la dérivation (*extract* puis *expand*, comme dans la RFC) ;
3. `deriveKey("AES", params)` renvoie une `SecretKey`, et `deriveData(params)` renvoie des octets bruts.

> 🔒 **Sécurité — HKDF ne sert PAS à hacher des mots de passe.** HKDF suppose que le secret d'entrée est déjà imprévisible. Il est donc conçu pour être **rapide** : la dernière ligne de la démo montre qu'on teste des milliers de candidats en quelques millisecondes. Un mot de passe humain a peu d'entropie : un attaquant qui a volé la base essaierait des milliards de mots de passe courants. Pour les mots de passe, il faut une fonction **lente et salée** : PBKDF2 (§2.1), ou Argon2id, bcrypt, scrypt via une bibliothèque.
>
> | Entrée | Outil |
> |---|---|
> | Mot de passe choisi par un humain | PBKDF2, Argon2id, bcrypt, scrypt (**lents**) |
> | Secret aléatoire ou issu d'un échange de clés | HKDF via l'API `KDF` (**rapide**) |

### 2.3 🔒 Désérialisation Java : ne désérialisez jamais une donnée non fiable

Ce cours n'enseigne pas la sérialisation Java (`Serializable`, `ObjectOutputStream`, `ObjectInputStream`). Ce n'est pas un oubli : c'est un mécanisme **dangereux**, que ses concepteurs eux-mêmes considèrent comme une erreur historique. Vous le rencontrerez pourtant dans du code ancien, et vous devez savoir pourquoi il est dangereux.

> 🔒 **Sécurité — Désérialisation non fiable (CWE-502, OWASP A08).**
>
> **Le mécanisme.** `ObjectInputStream.readObject()` reconstruit des objets à partir d'octets. Le flux d'octets **choisit lui-même** quelles classes instancier, parmi toutes celles du classpath. Pendant la reconstruction, la JVM appelle du code de ces classes (`readObject`, `hashCode`, `equals`, `compareTo`…).
>
> **L'attaque.** Un attaquant fabrique un flux qui assemble des objets de bibliothèques **parfaitement légitimes** présentes dans votre classpath (Apache Commons Collections, Spring, Groovy…) : c'est une **chaîne de gadgets**. Chaque maillon appelle le suivant pendant la désérialisation, et le dernier exécute une commande système. Résultat : **exécution de code à distance (RCE)** avant même que votre code ne regarde l'objet reçu. L'outil `ysoserial` produit ces chaînes en une ligne de commande. Plusieurs failles majeures (serveurs d'applications Java, Jenkins, etc.) ont suivi ce schéma.
>
> **Autre risque.** Même sans gadget, un flux de quelques kilo-octets peut décrire des structures imbriquées (`HashSet` dans `HashSet`…) dont la reconstruction prend des heures : c'est un **déni de service**.
>
> **Les protections, par ordre de préférence :**
> 1. **Ne pas utiliser la sérialisation Java** pour des données venues de l'extérieur (réseau, fichier, cookie, cache partagé). Préférez un format de **données** : JSON (avec Jackson, vers des `record`), Protocol Buffers… Ces formats ne choisissent pas les classes à instancier.
> 2. Si vous ne pouvez pas l'éviter (code ancien) : un **`ObjectInputFilter`** en liste blanche (JEP 290, Java 9 ; filtres par contexte avec JEP 415, Java 17). Il refuse toute classe qui n'est pas explicitement autorisée, et limite la profondeur et la taille du graphe d'objets.
> 3. Garder les dépendances à jour, et retirer celles qui ne servent pas : moins de classes dans le classpath, moins de gadgets.

Pour un code ancien, le filtre se configure ainsi :

```java
// Liste blanche : uniquement nos classes de données, profondeur et taille limitées ; tout le reste est refusé.
ObjectInputFilter filter = ObjectInputFilter.Config.createFilter(
        "com.example.legacy.OrderSnapshot;java.lang.String;java.math.*;maxdepth=5;maxbytes=10000;!*");

try (var in = new ObjectInputStream(new ByteArrayInputStream(receivedBytes))) {
    in.setObjectInputFilter(filter);   // AVANT le premier readObject()
    Object obj = in.readObject();      // une classe non listée lève InvalidClassException
}
```

On peut aussi définir le filtre pour toute la JVM, sans toucher au code : `java -Djdk.serialFilter='…;!*' …`.

> 🔒 Le `!*` final est essentiel : sans lui, le filtre ne refuse que ce qui est explicitement interdit, et c'est une liste noire. Une liste noire de gadgets est toujours en retard d'une chaîne.

---

## 3. 🔵 Observer la JVM : VisualVM

> Cette partie est 🔵 : elle n'est pas évaluée. Ce sont des outils de professionnel, utiles le jour où une application est lente ou que sa mémoire explose.

### 3.1 🔵 Pourquoi ? « C'est lent » et « ça plante au bout de deux heures »

Deux plaintes reviennent sans cesse en entreprise :
- **« C'est lent. »** Où passe le temps ? Deviner est presque toujours faux : il faut **mesurer**.
- **« Ça plante au bout de deux heures avec `OutOfMemoryError`. »** Qui garde tous ces objets en mémoire ?

Le JDK sait répondre : la JVM publie en continu sa mémoire, ses threads et le travail du ramasse-miettes (*garbage collector*, GC). Il suffit d'un outil pour **regarder**.

### 3.2 🔵 Les outils, en un tableau

| Outil | Fourni avec le JDK ? | Pour quoi faire |
|---|---|---|
| **VisualVM** | non, gratuit : [visualvm.github.io](https://visualvm.github.io) | Tout voir en direct, avec des graphiques : mémoire, GC, threads, méthodes qui coûtent. **Celui qu'on utilise ici.** |
| `jconsole` | oui | L'ancêtre de VisualVM, plus pauvre. |
| **JFR** (*Java Flight Recorder*) et **JDK Mission Control** | JFR oui ; Mission Control, gratuit, à part | Une « boîte noire » qui enregistre presque sans ralentir l'application, utilisable en production. Mission Control analyse l'enregistrement. |
| `jcmd` | oui | La ligne de commande pour tout faire sur un serveur sans écran : `jcmd` liste les JVM, `jcmd <pid> GC.heap_info`, `jcmd <pid> Thread.print`… |

En production, on ne branche pas VisualVM sur un serveur : on garde JFR actif, et l'application exporte ses métriques vers un tableau de bord (Micrometer, Prometheus, Grafana).

### 3.3 🔵 Un programme à observer

Ce programme compte des clics, comme ShortLink, et il a **deux défauts** :
- il garde **chaque** clic pour toujours ;
- il calcule une description avec `+=` dans une boucle.

Un thread nommé `clics` travaille en fond. `main` attend que vous appuyiez sur Entrée.

```java
// Fichier : LeakyClicks.java
record Click(String code, long at) { }

// ❌ chaque clic est gardé pour toujours : la Map ne fait que grossir
Map<String, List<Click>> history = new HashMap<>();

String describe(long n) {
    String text = "";
    for (int i = 0; i < 50; i++) {
        text += n % 10;   // ❌ une nouvelle String à chaque tour
    }
    return text;
}

void record(long n) {
    String code = "c" + (n % 1_000);
    describe(n);
    history.computeIfAbsent(code, k -> new ArrayList<>())
            .add(new Click(code, System.nanoTime()));
}

void main() {
    Thread worker = Thread.ofPlatform().name("clics").daemon(true).start(() -> {
        for (long n = 0; ; n++) {
            record(n);
            if (n % 1_000 == 0) {
                try {
                    Thread.sleep(10);   // ≈ 100 000 clics par seconde
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
    });
    IO.println("PID " + ProcessHandle.current().pid() + " : ouvrez VisualVM");
    IO.readln("Entrée pour arrêter… ");
}
```

`daemon(true)` : la JVM n'attend pas ce thread pour s'arrêter. Quand `main` se termine, après Entrée, le programme s'arrête.

### 3.4 🔵 VisualVM, pas à pas

1. **Installer.** Téléchargez VisualVM sur [visualvm.github.io](https://visualvm.github.io) : un `.dmg` sur macOS, un `.zip` ailleurs, à décompresser puis lancer avec `bin/visualvm`. VisualVM a besoin d'un JDK : s'il ne le trouve pas, lancez-le avec `--jdkhome <dossier du JDK>`.
2. **Lancer le programme** dans un terminal : `java LeakyClicks.java`. Il affiche son PID (le numéro du processus).
3. **S'attacher.** Dans VisualVM, panneau de gauche, *Local* : votre programme apparaît avec son PID. Double-cliquez dessus.
4. **Onglet *Monitor*.** Quatre graphiques : CPU, mémoire (*Heap*), classes, threads.
   - Le graphique *Heap* monte en **dents de scie** : le programme crée des objets, le GC les ramasse. C'est normal.
   - Ce qui ne l'est pas : le **bas** des dents monte aussi. Cliquez sur ***Perform GC*** : la mémoire ne redescend presque pas. Des objets restent **accessibles**, le GC n'a pas le droit de les ramasser : c'est une **fuite mémoire**. Sur une machine de TP, le tas dépasse 400 Mo en moins de 30 secondes.
5. **Onglet *Threads*.** Le thread `clics` est toujours vert (il travaille), `main` attend. Voilà pourquoi on **nomme** ses threads : `Thread-7` ne dirait rien à personne.
6. **Onglet *Sampler* → *CPU*.** VisualVM regarde, plusieurs fois par seconde, quelle méthode chaque thread exécute. En tête : `describe`. Les `+=` sur une `String` recopient toute la chaîne à chaque tour, et c'est là que passe le temps.
7. **Onglet *Sampler* → *Memory*.** Le nombre d'instances de `Click` ne fait que monter.
8. **Le coupable.** Dans *Monitor*, bouton ***Heap Dump*** : VisualVM photographie toute la mémoire. Dans la vue *Objects*, triez par taille, puis ouvrez une instance de `Click` et cherchez ce qui la retient (*GC root*). Vous remontez jusqu'à `history` : c'est la `Map` qui retient tous les clics.

**La correction.**
- Pour compter des clics, on n'a pas besoin de garder chaque clic : une `Map<String, Long>` et `merge(code, 1L, Long::sum)` suffisent (§1.7). On garde une valeur par code, plus une liste qui grossit.
- Pour la description, un `StringBuilder`, ou mieux, pas de boucle du tout.

Relancez avec la correction : le bas des dents de scie reste plat, et `describe` disparaît du *Sampler*.

> ⚠️ **Piège : le *Profiler* au lieu du *Sampler*.** L'onglet *Profiler* instrumente **chaque** appel de méthode. C'est précis, mais cela ralentit énormément le programme, au point de fausser la mesure. Commencez toujours par le *Sampler*.

> ⚠️ **Piège : les threads virtuels sont invisibles.** VisualVM et `jconsole` montrent les threads de la plateforme. Les milliers de threads virtuels du §1.3 n'y apparaissent pas : on voit seulement les quelques threads porteurs, nommés `ForkJoinPool-1-worker-…`. Pour lister les threads virtuels : `jcmd <pid> Thread.dump_to_file -format=json threads.json`.

> 🔒 **Sécurité.** Un *heap dump* contient **toute** la mémoire du programme : mots de passe, jetons de session, données personnelles. C'est un fichier sensible : ne le joignez jamais à un ticket, ne le commitez jamais.

À faire sur votre ShortLink : l'exercice **B7** de la fiche bonus du TP.

---

## 4. Ce qu'il faut retenir

**Concurrence**

- Des threads partagent la mémoire : toute donnée **mutable et partagée** est un risque.
- `ExecutorService` dans un **try-with-resources** ; `newVirtualThreadPerTaskExecutor()` pour les tâches qui attendent (réseau, base). `close()` attend la fin des tâches.
- `count++` n'est **pas** atomique. Une race condition se démontre avec beaucoup d'opérations, et un test qui passe ne prouve rien.
- Corrections : `AtomicInteger` (une variable), `ConcurrentHashMap` avec ses opérations atomiques (`merge`, `compute`, `putIfAbsent`, `remove`). Le mieux : des objets **immuables**. 🔵 Pour plusieurs variables à garder cohérentes : `synchronized`, avec **le même verrou pour lire et écrire**.
- 🔒 **TOCTOU** : « vérifier puis agir » sur un état partagé est une faille. La vérification et l'action doivent former **une seule opération atomique** (`remove`, `putIfAbsent`, `compute`, `CREATE_NEW`, contrainte en base), ou être sous un verrou que **tous** les accès prennent.

**JDBC et injection SQL** : support de la séance 3, §5.

**Pour les curieux** : PBKDF2 avec sel et `MessageDigest.isEqual`, HKDF pour dériver des clés (jamais pour des mots de passe), scoped values, deadlocks, et jamais de désérialisation Java sur des données non fiables. Pour trouver une lenteur ou une fuite mémoire : **mesurer**, avec VisualVM (*Monitor*, *Sampler*, *Heap Dump*), et ne jamais deviner.

---

## 5. Pour aller plus loin

- **Concurrence**
  - dev.java, *Virtual Threads* : https://dev.java/learn/new-features/virtual-threads/
  - JEP 444, *Virtual Threads* : https://openjdk.org/jeps/444
  - JEP 491, *Synchronize Virtual Threads without Pinning* : https://openjdk.org/jeps/491
  - JEP 506, *Scoped Values* : https://openjdk.org/jeps/506
  - Javadoc `ConcurrentHashMap` (Java 25) : https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html
  - Livre de référence : Brian Goetz et al., *Java Concurrency in Practice*.
- **Sécurité**
  - OWASP, *Password Storage Cheat Sheet* : https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
  - OWASP, *Deserialization Cheat Sheet* : https://cheatsheetseries.owasp.org/cheatsheets/Deserialization_Cheat_Sheet.html
  - CWE-367 (TOCTOU), CWE-502 (désérialisation) : https://cwe.mitre.org
  - JEP 510, *Key Derivation Function API* : https://openjdk.org/jeps/510
  - SEI CERT Oracle Coding Standard for Java, chapitres VNA (visibilité et atomicité) et LCK (verrous) : https://wiki.sei.cmu.edu/confluence/display/java
- **Observer la JVM**
  - VisualVM : https://visualvm.github.io
  - JDK Mission Control : https://www.oracle.com/java/technologies/jdk-mission-control.html
  - `jcmd` (Java 25) : https://docs.oracle.com/en/java/javase/25/docs/specs/man/jcmd.html
