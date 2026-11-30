package shortlink;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** §3 La classe abstraite Command, et le Shell qui l'utilise. */
class CommandTest {

    /** Une commande pour le test : « hello <nom> » répond « Bonjour <nom> ». */
    static class HelloCommand extends Command {

        HelloCommand() {
            super("hello <nom>", "dit bonjour", 1);
        }

        @Override
        protected String run(List<String> args) {
            return "Bonjour " + args.get(0);
        }
    }

    @Test
    void nameIsTheFirstWordOfTheUsage() {
        Command hello = new HelloCommand();
        assertEquals("hello", hello.name());
        assertEquals("hello <nom>", hello.usage());
        assertEquals("dit bonjour", hello.description());
    }

    @Test
    void executeCallsRunWithTheRightNumberOfArguments() {
        assertEquals("Bonjour Ada", new HelloCommand().execute(List.of("Ada")));
    }

    @Test
    void executeRefusesTheWrongNumberOfArguments() {
        Command hello = new HelloCommand();
        assertEquals("Erreur : usage : hello <nom>", hello.execute(List.of()));
        assertEquals("Erreur : usage : hello <nom>", hello.execute(List.of("Ada", "Grace")));
    }

    @Test
    void theShellRunsARegisteredCommand() {
        Shell shell = new Shell();
        shell.register(new HelloCommand());
        assertEquals("Bonjour Ada", shell.execute("hello Ada"));
        assertEquals("Bonjour Ada", shell.execute("  HELLO   Ada "));
        assertEquals("Erreur : usage : hello <nom>", shell.execute("hello"));
        assertEquals("Lien créé : 4c92", shell.execute("add https://foodfast.fr")); // add marche toujours
    }

    // Écrivez ici au moins un test à vous
}
