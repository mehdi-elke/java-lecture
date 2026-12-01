package shortlink;

import java.util.List;

/**
 * §3 Une commande de la console : {@code open}, {@code list}…
 *
 * Toutes les commandes suivent le même déroulé : vérifier le nombre d'arguments, puis faire le
 * travail. Le déroulé est écrit une seule fois, ici, dans {@link #execute} ; chaque sous-classe
 * écrit seulement son travail, dans {@link #run}.
 */
public abstract class Command {

    private final String usage;
    private final String description;
    private final int argCount;

    /**
     * @param usage       la syntaxe : "open <code>" ; le premier mot est le nom de la commande
     * @param description ce que fait la commande, pour help
     * @param argCount    le nombre d'arguments attendu
     */
    protected Command(String usage, String description, int argCount) {
        this.usage = usage;
        this.description = description;
        this.argCount = argCount;
    }

    /** Le nom de la commande : le premier mot de l'usage, "open". */
    public String name() {
        return usage.split(" ")[0];
    }

    public String usage() {
        return usage;
    }

    public String description() {
        return description;
    }

    /**
     * §3 Exécute la commande : si le nombre d'arguments n'est pas le bon, répond
     * {@code Erreur : usage : open <code>}, sinon appelle {@link #run}.
     *
     * {@code final} : aucune sous-classe ne peut sauter la vérification.
     */
    public final String execute(List<String> args) {
        throw new UnsupportedOperationException("§3 : à écrire");
    }

    /** Le travail de la commande. Les arguments ont déjà été comptés. */
    protected abstract String run(List<String> args);
}
