package shortlink;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** B6 🟣 🔒 Les liens dans une base de données H2. Le même contrat que LinkStoreTest. */
class JdbcLinkStoreTest {

    private Connection connection;
    private LinkStore store;

    @BeforeEach
    void openDatabase() throws SQLException {
        // "jdbc:h2:mem:" : une base en mémoire, neuve pour chaque test
        connection = DriverManager.getConnection("jdbc:h2:mem:");
        store = new JdbcLinkStore(connection);
    }

    @AfterEach
    void closeDatabase() throws SQLException {
        connection.close();
    }

    @Test
    void createGivesSequentialCodes() {
        assertEquals(new Link("4c92", "https://example.com", 0), store.create("https://example.com"));
        assertEquals("4c93", store.create("https://example.org").code());
    }

    @Test
    void aRefusedUrlDoesNotUseACode() {
        assertThrows(IllegalArgumentException.class, () -> store.create("ftp://example.com"));
        assertEquals("4c92", store.create("https://example.com").code());
    }

    @Test
    void findClickDeleteAndAll() {
        store.create("https://example.com");
        store.create("https://example.org");
        assertEquals(Optional.of(new Link("4c93", "https://example.org", 1)), store.click("4c93"));
        assertEquals(Optional.empty(), store.click("zzzz"));
        assertEquals(List.of(
                new Link("4c92", "https://example.com", 0),
                new Link("4c93", "https://example.org", 1)), store.all());
        assertTrue(store.delete("4c92"));
        assertFalse(store.delete("4c92"));
        assertEquals(Optional.empty(), store.find("4c92"));
        assertEquals("4c94", store.create("https://example.net").code()); // 4c92 n'est jamais redonné
    }

    @Test
    void theLinksAreStillThereForANewStoreOnTheSameDatabase() {
        store.create("https://example.com");
        LinkStore sameDatabase = new JdbcLinkStore(connection);
        assertEquals(Optional.of(new Link("4c92", "https://example.com", 0)), sameDatabase.find("4c92"));
        assertEquals("4c93", sameDatabase.create("https://example.org").code());
    }

    // 🔒 Injection SQL

    @Test
    void anApostropheInAUrlIsJustACharacter() {
        String url = "https://example.com/?q=l'été";
        String code = store.create(url).code();
        assertEquals(url, store.find(code).orElseThrow().url());
    }

    @Test
    void aCodeCannotInjectSql() {
        store.create("https://example.com");
        assertEquals(Optional.empty(), store.find("x' OR '1'='1"));
        assertFalse(store.delete("x' OR '1'='1"));
        assertEquals(1, store.all().size());
    }
}
