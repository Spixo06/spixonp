package ma.s2m.tpe.core.emv;

import java.util.ArrayList;
import java.util.List;
import ma.s2m.tpe.core.tlv.Tlv;
import ma.s2m.tpe.core.tlv.TlvParser;
import ma.s2m.tpe.core.util.Hex;

/**
 * Kernel simulé : reproduit le déroulé EMV (sélection, lecture, 1re GEN AC ARQC, online,
 * 2e GEN AC) sans matériel. Sert aux tests et au flavor « demo » de l'APK.
 * Les cartes de test utilisent des PAN de test publics ou fictifs.
 */
public final class SimulatedEmvKernel implements EmvKernel {

    /** Carte simulée à présenter au prochain process(). */
    public static final class TestCard {
        public final CardBrand brand; public final EntryMode mode; public final String aid;
        public final String pan; public final String expiry; public final String label;
        public final boolean cardDeclinesAfterOnline;
        public TestCard(CardBrand brand, EntryMode mode, String aid, String pan, String expiry, String label,
                        boolean cardDeclinesAfterOnline) {
            this.brand = brand; this.mode = mode; this.aid = aid; this.pan = pan; this.expiry = expiry;
            this.label = label; this.cardDeclinesAfterOnline = cardDeclinesAfterOnline;
        }
    }

    public static TestCard visa(EntryMode m) {
        return new TestCard(CardBrand.VISA, m, "A0000000031010", "4761739001010010", "2812", "VISA CREDIT", false);
    }
    public static TestCard mastercard(EntryMode m) {
        return new TestCard(CardBrand.MASTERCARD, m, "A0000000041010", "5413330089010012", "2812", "MASTERCARD", false);
    }
    public static TestCard pure(EntryMode m) {
        return new TestCard(CardBrand.PURE, m, AidTable.PURE_AID_EXEMPLE, "9990000000000017", "2812", "PURE DEMO", false);
    }

    private volatile TestCard nextCard = visa(EntryMode.CHIP);
    private volatile boolean aborted;
    private AidTable aids = AidTable.defaults();

    public void presentCard(TestCard card) { this.nextCard = card; }

    @Override public void loadParameters(AidTable aids) { this.aids = aids; }

    @Override public void abort() { aborted = true; }

    @Override
    public EmvOutcome process(EmvRequest req, Callback cb) {
        aborted = false;
        TestCard c = nextCard;
        cb.onPrompt(req.allowContactless ? "Présentez, insérez ou glissez la carte" : "Insérez la carte");
        pause(400);
        if (aborted) return new EmvOutcome(EmvOutcome.Decision.CANCELLED, null, null, false, "Annulée");

        if (c.mode == EntryMode.CONTACTLESS && !req.allowContactless
                || c.mode == EntryMode.CHIP && !req.allowContact) {
            return new EmvOutcome(EmvOutcome.Decision.TRY_OTHER_INTERFACE, null, null, false, "Utilisez une autre interface");
        }
        AidEntry entry = aids.find(c.aid);
        if (entry == null) {
            return new EmvOutcome(EmvOutcome.Decision.ERROR, null, null, false, "Carte non supportée");
        }
        if (c.mode == EntryMode.CONTACTLESS && req.amount > entry.contactlessTxnLimit) {
            return new EmvOutcome(EmvOutcome.Decision.TRY_OTHER_INTERFACE, null, null, false,
                    "Montant > plafond sans contact, insérez la carte");
        }
        cb.onPrompt("Lecture carte " + c.brand.label + "...");
        pause(300);

        boolean onlinePin = c.mode == EntryMode.CHIP
                || (c.mode == EntryMode.CONTACTLESS && req.amount > entry.contactlessCvmLimit);
        if (onlinePin) { cb.onPrompt("Saisie PIN (simulée)"); pause(300); }

        byte[] icc = buildIccData(req, c);
        String track2 = c.pan + "D" + c.expiry + "2010000000000000";
        CardData card = new CardData(c.brand, c.mode, c.aid, c.pan, "01", c.expiry, track2, c.label, icc,
                onlinePin ? Hex.decode("1122334455667788") : null, onlinePin ? "FFFF9876543210E00001" : null);

        cb.onPrompt("Autorisation en cours...");
        OnlineResponse r = cb.onOnlineRequest(card);
        if (aborted) return new EmvOutcome(EmvOutcome.Decision.CANCELLED, card, icc, false, "Annulée");

        if (c.mode == EntryMode.CHIP) { cb.onPrompt("Retirez la carte"); pause(200); }

        switch (r.status) {
            case APPROVED:
                if (c.cardDeclinesAfterOnline) {
                    return new EmvOutcome(EmvOutcome.Decision.DECLINED_BY_CARD_AFTER_ONLINE, card, icc, false,
                            "Refusée par la carte");
                }
                return new EmvOutcome(EmvOutcome.Decision.APPROVED_ONLINE, card, icc, false, "Approuvée");
            case DECLINED:
                return new EmvOutcome(EmvOutcome.Decision.DECLINED_ONLINE, card, icc, false, "Refusée");
            default:
                // Pas de réponse : le kernel tente une approbation off-line (rarement autorisée), ici refus.
                return new EmvOutcome(EmvOutcome.Decision.DECLINED_OFFLINE, card, icc, false, "Hôte injoignable");
        }
    }

    private byte[] buildIccData(EmvRequest req, TestCard c) {
        List<Tlv> l = new ArrayList<>();
        l.add(Tlv.of("9F26", "1A2B3C4D5E6F7081"));           // ARQC
        l.add(Tlv.of("9F27", "80"));                         // CID = ARQC
        l.add(Tlv.of("9F10", "06010A03A00000"));             // IAD
        l.add(Tlv.of("9F37", "12345678"));                   // Unpredictable Number
        l.add(Tlv.of("9F36", "0001"));                       // ATC
        l.add(Tlv.of("95", "0000000000"));                   // TVR
        l.add(Tlv.of("9A", "261220"));                       // date
        l.add(Tlv.of("9C", req.type.emvTypeHex));             // type
        l.add(new Tlv(0x9F02, Hex.amountToBcd(req.amount))); // montant
        l.add(Tlv.of("5F2A", "0" + req.currencyCode));       // devise
        l.add(Tlv.of("82", "1980"));                         // AIP
        l.add(Tlv.of("9F1A", "0504"));                       // pays terminal (Maroc)
        l.add(Tlv.of("9F34", "420300"));                     // CVM results
        l.add(Tlv.of("9F33", "E0F8C8"));                     // capacités terminal
        l.add(Tlv.of("84", c.aid));
        return TlvParser.encode(l);
    }

    private static void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
