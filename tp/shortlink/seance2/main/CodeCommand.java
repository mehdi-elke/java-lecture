package shortlink;

import java.util.List;
import java.util.Optional;

/**
 * §5 🔵 Une commande qui prend un code : {@code open}, {@code clicks}, {@code delete}, {@code info}.
 *
 * Elle vérifie le code une fois pour toutes (invalide, puis inconnu), puis appelle
 * {@link #runOn(Link)} avec le lien trouvé.
 */
public abstract class CodeCommand extends Command {

    private final LinkStore store;

    protected CodeCommand(String usage, String description, LinkStore store) {
        super(usage, description, 1);
        this.store = store;
    }

    /** Le magasin de liens, pour les sous-classes qui le modifient (open, delete). */
    protected LinkStore store() {
        return store;
    }

    /**
     * §5 🔵 Vérifie le code ({@code Erreur : code invalide}, puis {@code Erreur : code inconnu}),
     * puis appelle runOn avec le lien. {@code final} : la vérification ne se saute pas.
     */
    @Override
    protected final String run(List<String> args) {
        throw new UnsupportedOperationException("§5 : à écrire");
    }

    /** Le travail de la commande, sur un lien qui existe. */
    protected abstract String runOn(Link link);
}
