package ma.s2m.tpe.core.emv;

/** Données carte remontées par le kernel au moment de la demande online. */
public final class CardData {
    public final CardBrand brand;
    public final EntryMode entryMode;
    public final String aid;
    public final String pan;
    public final String panSequence; // 5F34
    public final String expiry;      // YYMM
    public final String track2;      // équivalent piste 2 (57), séparateur 'D'
    public final String appLabel;
    public final byte[] iccData;     // TLV pour DE55
    public final byte[] pinBlock;    // PIN online chiffré (DUKPT/MK-SK) ou null
    public final String pinKsn;      // KSN si DUKPT

    public CardData(CardBrand brand, EntryMode entryMode, String aid, String pan, String panSequence,
                    String expiry, String track2, String appLabel, byte[] iccData, byte[] pinBlock, String pinKsn) {
        this.brand = brand; this.entryMode = entryMode; this.aid = aid; this.pan = pan;
        this.panSequence = panSequence; this.expiry = expiry; this.track2 = track2; this.appLabel = appLabel;
        this.iccData = iccData; this.pinBlock = pinBlock; this.pinKsn = pinKsn;
    }
}
