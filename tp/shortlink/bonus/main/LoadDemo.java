package shortlink;

/** B7 🔵 Fait travailler la console sans fin, pour l'observer avec VisualVM. FOURNI. */
public final class LoadDemo {

    public static void main(String[] args) {
        Shell shell = new Shell();
        for (int i = 0; i < 1_000; i++) {
            shell.execute("add https://example.com/page/" + i);
        }
        Thread worker = Thread.ofPlatform().name("charge").daemon(true).start(() -> {
            for (long n = 0; ; n++) {
                shell.execute("open " + Codes.encode(LinkStore.FIRST_ID + n % 1_000));
                if (n % 100_000 == 0) {
                    shell.execute("list");
                }
            }
        });
        IO.println("PID " + ProcessHandle.current().pid() + " : ouvrez VisualVM");
        IO.readln("Entrée pour arrêter… ");
    }
}
