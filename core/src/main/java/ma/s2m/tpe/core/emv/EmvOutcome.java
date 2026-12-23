package ma.s2m.tpe.core.emv;

/** Résultat final rendu par le kernel. */
public final class EmvOutcome {
    public enum Decision {
        APPROVED_OFFLINE, DECLINED_OFFLINE,
        APPROVED_ONLINE, DECLINED_ONLINE,
        /** Carte refuse après approbation hôte (2e GEN AC = AAC) -> annulation obligatoire. */
        DECLINED_BY_CARD_AFTER_ONLINE,
        TRY_OTHER_INTERFACE, CANCELLED, TIMEOUT, ERROR
    }

    public final Decision decision;
    public final CardData card;       // peut être null si échec avant lecture
    public final byte[] finalIccData; // TLV après 2e GEN AC (pour reçu / clearing)
    public final boolean signatureRequired;
    public final String message;

    public EmvOutcome(Decision decision, CardData card, byte[] finalIccData, boolean signatureRequired, String message) {
        this.decision = decision; this.card = card; this.finalIccData = finalIccData;
        this.signatureRequired = signatureRequired; this.message = message;
    }
}
