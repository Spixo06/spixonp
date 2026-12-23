package ma.s2m.tpe.core.iso;

import java.util.HashMap;
import java.util.Map;
import static ma.s2m.tpe.core.iso.IsoField.Len.*;
import static ma.s2m.tpe.core.iso.IsoField.Type.*;

/**
 * Dictionnaire ISO 8583:1987 utilisé par défaut (encodage ASCII, bitmap binaire).
 * À ALIGNER sur la spécification d'interface TPE de l'hôte (SPX) : encodage (ASCII/BCD),
 * en-tête TPDU, champs privés 60-63, MAC en DE64/128.
 */
public final class IsoSpec {
    private static final Map<Integer, IsoField> F = new HashMap<>();

    static {
        def(2, N, LLVAR, 19);   def(3, N, FIXED, 6);    def(4, N, FIXED, 12);
        def(7, N, FIXED, 10);   def(11, N, FIXED, 6);   def(12, N, FIXED, 6);
        def(13, N, FIXED, 4);   def(14, N, FIXED, 4);   def(22, N, FIXED, 3);
        def(23, N, FIXED, 3);   def(24, N, FIXED, 3);   def(25, N, FIXED, 2);
        def(35, Z, LLVAR, 37);  def(37, AN, FIXED, 12); def(38, AN, FIXED, 6);
        def(39, AN, FIXED, 2);  def(41, ANS, FIXED, 8); def(42, ANS, FIXED, 15);
        def(49, N, FIXED, 3);   def(52, B, FIXED, 8);   def(53, N, FIXED, 16);
        def(54, AN, LLLVAR, 120); def(55, B, LLLVAR, 999);
        def(60, ANS, LLLVAR, 999); def(62, ANS, LLLVAR, 999); def(63, ANS, LLLVAR, 999);
        def(64, B, FIXED, 8);   def(90, N, FIXED, 42);
    }

    private static void def(int n, IsoField.Type t, IsoField.Len l, int max) { F.put(n, new IsoField(n, t, l, max)); }

    public static IsoField get(int n) {
        IsoField f = F.get(n);
        if (f == null) throw new IllegalArgumentException("Champ ISO non défini : " + n);
        return f;
    }

    private IsoSpec() {}
}
