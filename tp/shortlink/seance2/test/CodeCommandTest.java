package shortlink;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** §5 🔵 CodeCommand : la vérification du code, écrite une seule fois. */
class CodeCommandTest {

    /** Une commande pour le test : « peek <code> » répond l'URL, sans compter de clic. */
    static class PeekCommand extends CodeCommand {

        PeekCommand(LinkStore store) {
            super("peek <code>", "regarde un lien", store);
        }

        @Override
        protected String runOn(Link link) {
            return link.url();
        }
    }

    private final LinkStore store = new LinkStore();
    private final Command peek = new PeekCommand(store);

    @Test
    void runOnReceivesTheLinkOfAKnownCode() {
        store.create("https://foodfast.fr/menu");
        assertEquals("https://foodfast.fr/menu", peek.execute(List.of("4c92")));
        assertEquals(0, store.find("4c92").orElseThrow().clicks());
    }

    @Test
    void invalidAndUnknownCodesAreRefusedBeforeRunOn() {
        assertEquals("Erreur : code invalide", peek.execute(List.of("a/b")));
        assertEquals("Erreur : code inconnu", peek.execute(List.of("zzzz")));
        assertEquals("Erreur : usage : peek <code>", peek.execute(List.of()));
    }

    @Test
    void openClicksAndDeleteAreCodeCommands() {
        assertInstanceOf(CodeCommand.class, new OpenCommand(store));
        assertInstanceOf(CodeCommand.class, new ClicksCommand(store));
        assertInstanceOf(CodeCommand.class, new DeleteCommand(store));
    }

    // Écrivez ici au moins un test à vous
}
