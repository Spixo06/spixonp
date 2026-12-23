package ma.s2m.tpe.core.iso;

/** Définition d'un champ ISO 8583. */
public final class IsoField {
    public enum Type { N, AN, ANS, Z, B }
    public enum Len { FIXED, LLVAR, LLLVAR }

    public final int number; public final Type type; public final Len len; public final int max;

    public IsoField(int number, Type type, Len len, int max) {
        this.number = number; this.type = type; this.len = len; this.max = max;
    }
}
