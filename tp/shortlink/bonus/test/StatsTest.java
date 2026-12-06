package shortlink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** B2 🔵 La commande stats. */
class StatsTest {

    @Test
    void statsCountsLinksClicksAndNeverOpenedLinks() {
        Shell shell = new Shell();
        shell.execute("add https://a.example"); // 4c92 : 0 clic
        shell.execute("add https://b.example"); // 4c93 : 2 clics
        shell.execute("add https://c.example"); // 4c94 : 1 clic
        shell.execute("open 4c93");
        shell.execute("open 4c93");
        shell.execute("open 4c94");
        assertEquals("""
                liens : 3
                clics : 3
                jamais ouverts : 1""", shell.execute("stats"));
    }

    @Test
    void statsWhenEmpty() {
        assertEquals("""
                liens : 0
                clics : 0
                jamais ouverts : 0""", new Shell().execute("stats"));
    }

    @Test
    void statsTakesNoArgument() {
        assertEquals("Erreur : usage : stats", new Shell().execute("stats tout"));
    }
}
