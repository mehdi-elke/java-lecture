package shortlink;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** §4 Le Shell sans switch : help se construit à partir des commandes enregistrées. */
class HelpTest {

    @Test
    void helpListsEveryCommand() {
        String help = new Shell().execute("help");
        assertTrue(help.contains("add <url>        raccourcit une URL"), help);
        for (String usage : List.of("open <code>", "clicks <code>", "delete <code>", "list")) {
            assertTrue(help.contains(usage), "help ne contient pas " + usage);
        }
        assertTrue(help.endsWith("quit             quitter"), help);
    }

    @Test
    void aNewCommandAppearsInHelp() {
        Shell shell = new Shell();
        shell.register(new CommandTest.HelloCommand());
        assertTrue(shell.execute("help").contains("hello <nom>      dit bonjour"));
    }

    @Test
    void theShellStillAnswersEmptyAndUnknownCommands() {
        Shell shell = new Shell();
        assertEquals("", shell.execute("   "));
        assertEquals("Erreur : commande inconnue : fly", shell.execute("fly away"));
    }
}
