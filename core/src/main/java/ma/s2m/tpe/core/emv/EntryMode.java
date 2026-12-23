package ma.s2m.tpe.core.emv;

/** Mode de lecture -> DE22 (POS Entry Mode, 2 premiers chiffres). */
public enum EntryMode {
    CHIP("05"),
    CONTACTLESS("07"),
    MAGSTRIPE("90"),
    FALLBACK("80"),
    MANUAL("01");

    public final String isoCode;
    EntryMode(String isoCode) { this.isoCode = isoCode; }
}
