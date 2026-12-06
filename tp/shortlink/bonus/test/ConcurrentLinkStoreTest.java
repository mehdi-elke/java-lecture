package shortlink;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * B5 🟣 Un LinkStore utilisé par plusieurs threads à la fois.
 *
 * Si vous avez fait B6 : remplacez {@code new LinkStore()} par {@code new MemoryLinkStore()}.
 */
class ConcurrentLinkStoreTest {

    private final LinkStore store = new LinkStore();

    @Test
    void clicksAreNeverLost() {
        String code = store.create("https://example.com").code();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int t = 0; t < 1_000; t++) {
                executor.submit(() -> {
                    for (int i = 0; i < 100; i++) {
                        store.click(code);
                    }
                });
            }
        } // close() attend la fin de toutes les tâches
        assertEquals(100_000, store.find(code).orElseThrow().clicks());
    }

    @Test
    void createNeverGivesTheSameCodeTwice() {
        Set<String> codes = ConcurrentHashMap.newKeySet();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int t = 0; t < 10_000; t++) {
                int n = t;
                executor.submit(() -> codes.add(store.create("https://example.com/" + n).code()));
            }
        }
        assertEquals(10_000, codes.size(), "des codes ont été donnés deux fois");
        assertEquals(10_000, store.all().size(), "des liens ont été perdus");
    }

    @Test
    void aLinkIsDeletedOnlyOnce() {
        String code = store.create("https://example.com").code();
        AtomicInteger deleted = new AtomicInteger();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int t = 0; t < 1_000; t++) {
                executor.submit(() -> {
                    if (store.delete(code)) {
                        deleted.incrementAndGet();
                    }
                });
            }
        }
        assertEquals(1, deleted.get(), "delete a répondu true plusieurs fois");
    }
}
