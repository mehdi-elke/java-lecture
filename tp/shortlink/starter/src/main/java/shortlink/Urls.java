package shortlink;

/** Ce qu'on accepte comme URL longue, et ce qu'on en extrait. */
public final class Urls {

    public static final int MAX_LENGTH = 2000;

    private Urls() {
    }

    /**
     * §2 🔒 Une URL valide :
     * <ul>
     *   <li>n'est pas null, et a entre 1 et {@link #MAX_LENGTH} caractères ;</li>
     *   <li>commence par {@code http://} ou {@code https://}, en majuscules ou en minuscules ;</li>
     *   <li>a au moins un caractère après {@code ://}, et ce caractère n'est ni {@code /}, ni {@code ?}, ni {@code #} ;</li>
     *   <li>ne contient aucun espace ni caractère de contrôle (retour à la ligne, tabulation…).</li>
     * </ul>
     */
    public static boolean isValid(String url) {
        if (url == null || url.isEmpty() || url.length() > MAX_LENGTH) {
            return false;
        }
        String lower = url.toLowerCase();
        int prefixLength = 0;
        if (lower.startsWith("https://")) {
            prefixLength = 8;
        } else if (lower.startsWith("http://")) {
            prefixLength = 7;
        }
        if (prefixLength == 0 || url.length() <= prefixLength) {
            return false;
        }
        char first = url.charAt(prefixLength);
        if (first == '/' || first == '?' || first == '#') {
            return false;
        }
        for (int i = 0; i < url.length(); i++) {
            char c = url.charAt(i);
            if (Character.isWhitespace(c) || Character.isISOControl(c)) {
                return false;
            }
        }
        return true;
    }

    /**
     * §5 🔵 Le domaine d'une URL valide, en minuscules, sans {@code www.}, sans port, sans
     * identifiant : {@code https://www.FoodFast.fr:8443/menu} donne {@code foodfast.fr}.
     *
     * 🔒 Dans {@code https://foodfast.fr@evil.example/}, ce qui précède {@code @} est un identifiant :
     * le domaine est {@code evil.example}.
     *
     * @throws IllegalArgumentException si l'URL n'est pas valide
     */
    public static String domain(String url) {
        if (!isValid(url)) {
            throw new IllegalArgumentException("URL invalide");
        }
        String rest = url.substring(url.indexOf("://") + 3);
        rest = cutAt(rest, '/');
        rest = cutAt(rest, '?');
        rest = cutAt(rest, '#');
        // ce qui précède le dernier @ est un identifiant, pas le site
        rest = rest.substring(rest.lastIndexOf('@') + 1);
        rest = cutAt(rest, ':');
        rest = rest.toLowerCase();
        if (rest.startsWith("www.")) {
            rest = rest.substring(4);
        }
        return rest;
    }

    /** Garde ce qui précède la première occurrence de {@code separator} (tout si absent). */
    private static String cutAt(String text, char separator) {
        int index = text.indexOf(separator);
        return index == -1 ? text : text.substring(0, index);
    }
}
