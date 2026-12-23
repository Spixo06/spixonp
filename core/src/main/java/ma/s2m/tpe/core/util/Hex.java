package ma.s2m.tpe.core.util;

/** Conversions hexadécimales / BCD. */
public final class Hex {
    private static final char[] DIGITS = "0123456789ABCDEF".toCharArray();
    private Hex() {}

    public static String encode(byte[] data) {
        if (data == null) return "";
        char[] out = new char[data.length * 2];
        for (int i = 0; i < data.length; i++) {
            out[2 * i] = DIGITS[(data[i] >> 4) & 0x0F];
            out[2 * i + 1] = DIGITS[data[i] & 0x0F];
        }
        return new String(out);
    }

    public static byte[] decode(String hex) {
        String s = hex.replace(" ", "");
        if (s.length() % 2 != 0) throw new IllegalArgumentException("Longueur hex impaire : " + hex);
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }

    /** Montant en centimes -> 6 octets BCD (format tag 9F02). */
    public static byte[] amountToBcd(long minorUnits) {
        String s = String.format("%012d", minorUnits);
        return decode(s);
    }
}
