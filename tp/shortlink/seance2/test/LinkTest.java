package shortlink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** §1 Le record Link. */
class LinkTest {

    @Test
    void aLinkKeepsItsValues() {
        Link link = new Link("4c92", "https://foodfast.fr", 3);
        assertEquals("4c92", link.code());
        assertEquals("https://foodfast.fr", link.url());
        assertEquals(3, link.clicks());
    }

    @Test
    void anInvalidLinkCannotBeCreated() {
        assertThrows(IllegalArgumentException.class, () -> new Link("a/b", "https://foodfast.fr", 0));
        assertThrows(IllegalArgumentException.class, () -> new Link(null, "https://foodfast.fr", 0));
        assertThrows(IllegalArgumentException.class, () -> new Link("4c92", "javascript:alert(1)", 0));
        assertThrows(IllegalArgumentException.class, () -> new Link("4c92", "https://foodfast.fr", -1));
    }

    @Test
    void oneMoreClickGivesANewLink() {
        Link link = new Link("4c92", "https://foodfast.fr", 0);
        Link clicked = link.withOneMoreClick();
        assertEquals(1, clicked.clicks());
        assertEquals(0, link.clicks()); // l'original n'a pas changé
        assertEquals("4c92", clicked.code());
    }

    @Test
    void twoLinksWithTheSameValuesAreEqual() {
        // equals et hashCode sont écrits par le record
        assertEquals(new Link("4c92", "https://foodfast.fr", 0), new Link("4c92", "https://foodfast.fr", 0));
        assertNotEquals(new Link("4c92", "https://foodfast.fr", 0), new Link("4c92", "https://foodfast.fr", 1));
    }

    // Écrivez ici au moins un test à vous
}
