package shortlink;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * §2 Les liens, gardés en mémoire. Les champs sont privés : on ne passe que par les méthodes,
 * qui garantissent qu'un code n'est jamais donné deux fois.
 */
public final class LinkStore {

    /** Le premier lien créé reçoit le numéro 1 000 000, donc le code "4c92". */
    public static final long FIRST_ID = 1_000_000;

    // §2 : vos champs ici, tous private

    /**
     * §2 Crée un lien avec le code suivant de la suite : "4c92", puis "4c93"…
     *
     * @throws IllegalArgumentException si l'URL n'est pas valide ; aucun code n'est alors consommé
     */
    public Link create(String url) {
        throw new UnsupportedOperationException("§2 : à écrire");
    }

    /** §2 Le lien de ce code, ou un Optional vide s'il n'existe pas. */
    public Optional<Link> find(String code) {
        throw new UnsupportedOperationException("§2 : à écrire");
    }

    /** §2 Compte un clic : rend le lien à jour, ou un Optional vide si le code n'existe pas. */
    public Optional<Link> click(String code) {
        throw new UnsupportedOperationException("§2 : à écrire");
    }

    /** §2 Supprime un lien. Rend false si le code n'existait pas. */
    public boolean delete(String code) {
        throw new UnsupportedOperationException("§2 : à écrire");
    }

    /** §2 Tous les liens, dans l'ordre de création. La liste rendue ne se modifie pas. */
    public List<Link> all() {
        throw new UnsupportedOperationException("§2 : à écrire");
    }
}
