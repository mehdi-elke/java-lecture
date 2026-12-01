package shortlink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** §6 🔵 La commande info. */
class InfoTest {

    @Test
    void infoShowsEverythingAboutALink() {
        Shell shell = new Shell();
        shell.execute("add https://foodfast.fr/menu");
        shell.execute("open 4c92");
        assertEquals("""
                code : 4c92
                url : https://foodfast.fr/menu
                clics : 1""", shell.execute("info 4c92"));
    }

    @Test
    void infoChecksTheCodeLikeOpen() {
        Shell shell = new Shell();
        assertEquals("Erreur : code inconnu", shell.execute("info zzzz"));
        assertEquals("Erreur : code invalide", shell.execute("info a/b"));
        assertEquals("Erreur : usage : info <code>", shell.execute("info"));
    }
}
