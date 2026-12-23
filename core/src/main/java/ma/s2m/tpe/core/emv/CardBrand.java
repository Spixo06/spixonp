package ma.s2m.tpe.core.emv;

public enum CardBrand {
    VISA("VISA"),
    MASTERCARD("MASTERCARD"),
    PURE("PURE"),
    UNKNOWN("INCONNU");

    public final String label;
    CardBrand(String label) { this.label = label; }
}
