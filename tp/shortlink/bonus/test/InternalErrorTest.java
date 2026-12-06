package shortlink;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** B4 🔵 🔒 Un bug dans une commande ne fait plus planter la console, et ne fuit rien. */
class InternalErrorTest {

    /** Une commande buggée : elle lève une exception dont le message contient un secret. */
    static class BuggyCommand extends Command {

        BuggyCommand() {
            super("boom", "plante à chaque fois", 0);
        }

        @Override
        protected String run(List<String> args) {
            throw new IllegalStateException("mot de passe de la base : s3cr3t");
        }
    }

    @Test
    void aBugInACommandGivesAnInternalErrorWithoutDetails() {
        Shell shell = new Shell();
        shell.register(new BuggyCommand());
        assertEquals("Erreur interne", shell.execute("boom"));
    }

    @Test
    void theConsoleStillWorksAfterABug() {
        Shell shell = new Shell();
        shell.register(new BuggyCommand());
        shell.execute("boom");
        assertEquals("Lien créé : 4c92", shell.execute("add https://example.com"));
    }
}
