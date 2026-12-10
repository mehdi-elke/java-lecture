package shortlink;

import java.security.SecureRandom;

/**
 * Les codes courts : le « 4c92 » de https://sho.rt/4c92.
 *
 * Un code est un nombre écrit en base 62 : chiffres, puis minuscules, puis majuscules.
 */
public final class Codes {

    /** Les 62 symboles, dans l'ordre de leur valeur : '0' vaut 0, 'a' vaut 10, 'Z' vaut 61. */
    public static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    public static final int MIN_LENGTH = 4;
    public static final int MAX_LENGTH = 12;

    private static final SecureRandom RANDOM = new SecureRandom();

    private Codes() {
    }

    /**
     * §1 Un code valide a entre {@link #MIN_LENGTH} et {@link #MAX_LENGTH} caractères, tous dans
     * {@link #ALPHABET}. {@code null} n'est pas valide.
     */
    public static boolean isValid(String code) {
        if (code == null || code.length() < MIN_LENGTH || code.length() > MAX_LENGTH) {
            return false;
        }
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (ALPHABET.indexOf(c) == -1) {
                return false;
            }
        }
        return true;
    }

    /**
     * §3 Écrit {@code number} en base 62 : {@code encode(0)} vaut "0", {@code encode(61)} vaut "Z",
     * {@code encode(62)} vaut "10".
     *
     * @throws IllegalArgumentException si number est négatif
     */


    public static String encode(long number) {
        if (number < 0) {
            throw new IllegalArgumentException("nombre négatif");
        }
        if (number == 0) {
            return "0";
        }
        StringBuilder code = new StringBuilder();
        while (number > 0) {
            code.append(ALPHABET.charAt((int) (number % 62)));
            number /= 62;
        }
        return code.reverse().toString();
    }

    /**
     * §6 🔵 🔒 L'inverse de {@link #encode} : {@code decode("10")} vaut 62.
     *
     * @throws IllegalArgumentException si code est vide, contient un caractère hors de
     *         {@link #ALPHABET}, ou représente un nombre trop grand pour un long
     */
    public static long decode(String code) {
        if (code == null || code.isEmpty()) {
            throw new IllegalArgumentException("code vide");
        }
        long number = 0;
        for (int i = 0; i < code.length(); i++) {
            int value = ALPHABET.indexOf(code.charAt(i));
            if (value == -1) {
                throw new IllegalArgumentException("symbole inconnu");
            }
            try {
                number = Math.addExact(Math.multiplyExact(number, 62L), value);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("code trop grand");
            }
        }
        return number;
    }

    /**
     * §7 🟣 🔒 Un code imprévisible de {@code length} caractères tirés au hasard dans {@link #ALPHABET}.
     *
     * @throws IllegalArgumentException si length est hors de [MIN_LENGTH, MAX_LENGTH]
     */
    public static String random(int length) {
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException("longueur hors limites");
        }
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < length; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
