package ma.s2m.tpe.core.txn;

import ma.s2m.tpe.core.emv.CardBrand;
import ma.s2m.tpe.core.emv.EntryMode;

/** Transaction enregistrée au journal (ne contient jamais PAN complet, piste ni PIN). */
public final class TransactionRecord {
    public final TransactionType type; public final long amount; public final String stan;
    public final String rrn; public final String authCode; public final String responseCode;
    public final CardBrand brand; public final EntryMode entryMode; public final String maskedPan;
    public final String aid; public final String appLabel; public final long timestamp;
    public final boolean approved; public boolean voided;
    final String transmissionDateTime; // DE7 d'origine, pour DE90

    public TransactionRecord(TransactionType type, long amount, String stan, String rrn, String authCode,
                             String responseCode, CardBrand brand, EntryMode entryMode, String maskedPan,
                             String aid, String appLabel, long timestamp, boolean approved, String transmissionDateTime) {
        this.type = type; this.amount = amount; this.stan = stan; this.rrn = rrn; this.authCode = authCode;
        this.responseCode = responseCode; this.brand = brand; this.entryMode = entryMode; this.maskedPan = maskedPan;
        this.aid = aid; this.appLabel = appLabel; this.timestamp = timestamp; this.approved = approved;
        this.transmissionDateTime = transmissionDateTime;
    }
}
