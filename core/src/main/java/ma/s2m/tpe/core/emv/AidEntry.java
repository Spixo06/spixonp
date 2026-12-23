package ma.s2m.tpe.core.emv;

/** Paramètres d'une application EMV acceptée par le terminal. */
public final class AidEntry {
    public final String aid;          // ex. A0000000031010
    public final CardBrand brand;
    public final String label;
    public final boolean partialMatch; // sélection partielle autorisée (ASI)
    public final String appVersion;   // 9F09
    public final String tacDefault, tacDenial, tacOnline;
    public final long floorLimit;     // 9F1B, en centimes
    public final long contactlessTxnLimit;
    public final long contactlessCvmLimit;
    public final long contactlessFloorLimit;

    public AidEntry(String aid, CardBrand brand, String label, boolean partialMatch, String appVersion,
                    String tacDefault, String tacDenial, String tacOnline, long floorLimit,
                    long contactlessTxnLimit, long contactlessCvmLimit, long contactlessFloorLimit) {
        this.aid = aid; this.brand = brand; this.label = label; this.partialMatch = partialMatch;
        this.appVersion = appVersion; this.tacDefault = tacDefault; this.tacDenial = tacDenial;
        this.tacOnline = tacOnline; this.floorLimit = floorLimit;
        this.contactlessTxnLimit = contactlessTxnLimit; this.contactlessCvmLimit = contactlessCvmLimit;
        this.contactlessFloorLimit = contactlessFloorLimit;
    }
}
