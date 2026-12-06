package shortlink;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** B1 🔵 La commande top : les liens les plus ouverts. */
class TopTest {

    private Shell shell;

    @BeforeEach
    void threeLinks() {
        shell = new Shell();
        shell.execute("add https://a.example"); // 4c92 : 0 clic
        shell.execute("add https://b.example"); // 4c93 : 3 clics
        shell.execute("add https://c.example"); // 4c94 : 1 clic
        for (int i = 0; i < 3; i++) {
            shell.execute("open 4c93");
        }
        shell.execute("open 4c94");
    }

    @Test
    void topGivesTheMostOpenedLinksFirst() {
        assertEquals("""
                4c93 -> https://b.example (3 clics)
                4c94 -> https://c.example (1 clic)""", shell.execute("top 2"));
    }

    @Test
    void topWithMoreThanTheNumberOfLinksGivesThemAll() {
        assertEquals("""
                4c93 -> https://b.example (3 clics)
                4c94 -> https://c.example (1 clic)
                4c92 -> https://a.example (0 clic)""", shell.execute("top 10"));
    }

    @Test
    void equalClicksKeepTheCreationOrder() {
        shell.execute("add https://d.example"); // 4c95 : 0 clic, créé après 4c92
        assertEquals("""
                4c93 -> https://b.example (3 clics)
                4c94 -> https://c.example (1 clic)
                4c92 -> https://a.example (0 clic)
                4c95 -> https://d.example (0 clic)""", shell.execute("top 4"));
    }

    @Test
    void topRefusesAnythingButAPositiveNumber() {
        assertEquals("Erreur : nombre invalide", shell.execute("top abc"));
        assertEquals("Erreur : nombre invalide", shell.execute("top 0"));
        assertEquals("Erreur : nombre invalide", shell.execute("top -1"));
        assertEquals("Erreur : usage : top <n>", shell.execute("top"));
    }

    @Test
    void topWhenEmpty() {
        assertEquals("(aucun lien)", new Shell().execute("top 3"));
    }
}
