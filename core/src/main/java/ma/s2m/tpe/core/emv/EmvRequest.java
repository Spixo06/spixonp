package ma.s2m.tpe.core.emv;

import ma.s2m.tpe.core.txn.TransactionType;

/** Données d'entrée d'une transaction EMV. */
public final class EmvRequest {
    public final TransactionType type;
    public final long amount;          // centimes
    public final String currencyCode;  // ISO 4217 numérique, ex. 504 (MAD)
    public final boolean allowContact, allowContactless, allowMagstripe;

    public EmvRequest(TransactionType type, long amount, String currencyCode,
                      boolean allowContact, boolean allowContactless, boolean allowMagstripe) {
        this.type = type; this.amount = amount; this.currencyCode = currencyCode;
        this.allowContact = allowContact; this.allowContactless = allowContactless;
        this.allowMagstripe = allowMagstripe;
    }
}
