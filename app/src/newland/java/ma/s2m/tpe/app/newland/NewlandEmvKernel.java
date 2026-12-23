package ma.s2m.tpe.app.newland;

import java.util.ArrayList;
import java.util.List;
import ma.s2m.tpe.core.emv.AidEntry;
import ma.s2m.tpe.core.emv.AidTable;
import ma.s2m.tpe.core.emv.CardBrand;
import ma.s2m.tpe.core.emv.CardData;
import ma.s2m.tpe.core.emv.EmvKernel;
import ma.s2m.tpe.core.emv.EmvOutcome;
import ma.s2m.tpe.core.emv.EmvOutcome.Decision;
import ma.s2m.tpe.core.emv.EmvRequest;
import ma.s2m.tpe.core.emv.EntryMode;
import ma.s2m.tpe.core.emv.OnlineResponse;
import ma.s2m.tpe.core.tlv.Tlv;
import ma.s2m.tpe.core.tlv.TlvParser;
import ma.s2m.tpe.core.util.Hex;

/**
 * Adaptateur EMV pour terminal Newland : implémente EmvKernel au-dessus de TerminalBridge.
 * Gère : détection carte, choix d'interface, fallback piste, PIN online, construction du DE55,
 * réponse hôte et mapping des résultats pour VISA, MASTERCARD et PURE.
 */
public final class NewlandEmvKernel implements EmvKernel {

    /** Tags envoyés à l'hôte dans le DE55 (liste usuelle Visa/MC ; à valider avec la spec SPX et PURE). */
    static final int[] DE55_TAGS = {
            0x9F26, 0x9F27, 0x9F10, 0x9F37, 0x9F36, 0x95, 0x9A, 0x9C, 0x9F02, 0x5F2A, 0x82, 0x9F1A,
            0x9F03, 0x9F33, 0x9F34, 0x9F35, 0x9F1E, 0x84, 0x9F09, 0x9F41, 0x9F53, 0x9F6E, 0x9F7C, 0x5F34
    };

    private static final int CARD_TIMEOUT_S = 60, PIN_TIMEOUT_S = 60;

    private final TerminalBridge t;
    private AidTable aids = AidTable.defaults();

    public NewlandEmvKernel(TerminalBridge bridge) { this.t = bridge; }

    @Override public void loadParameters(AidTable table) {
        this.aids = table;
        t.loadAids(table.all());
        // TODO : t.loadCaPublicKey(...) pour chaque CAPK reçue du TMS.
    }

    @Override public void abort() { t.cancel(); }

    @Override
    public EmvOutcome process(EmvRequest req, Callback cb) {
        try {
            return doProcess(req, cb, req.allowContactless, false);
        } catch (UnsupportedOperationException e) {
            return new EmvOutcome(Decision.ERROR, null, null, false, e.getMessage());
        } catch (RuntimeException e) {
            t.cancel();
            return new EmvOutcome(Decision.ERROR, null, null, false, "Erreur terminal : " + e.getMessage());
        }
    }

    private EmvOutcome doProcess(EmvRequest req, Callback cb, boolean ctls, boolean fallbackAllowed) {
        cb.onPrompt(ctls ? "Présentez, insérez ou glissez la carte" : fallbackAllowed ? "Glissez la carte" : "Insérez ou glissez la carte");
        TerminalBridge.CardEvent ev = t.waitForCard(req.allowContact && !fallbackAllowed, ctls, req.allowMagstripe, CARD_TIMEOUT_S);
        if (ev == null) return new EmvOutcome(Decision.TIMEOUT, null, null, false, "Délai dépassé");

        if (ev.mode == EntryMode.MAGSTRIPE) {
            if (ev.chipCardSwiped && !fallbackAllowed) {
                cb.onPrompt("Carte à puce : insérez la carte");
                return doProcess(req, cb, false, false);
            }
            return magstripe(req, cb, ev, fallbackAllowed);
        }

        TerminalBridge.KernelStatus st = t.startEmv(ev.mode, req.amount, req.currencyCode, req.type.emvTypeHex,
                cb::onSelectApplication);
        switch (st) {
            case TRY_OTHER_INTERFACE:
                cb.onPrompt("Insérez la carte");
                return doProcess(req, cb, false, false);
            case PRESENT_CARD_AGAIN:
                return doProcess(req, cb, ctls, false);
            case SEE_PHONE:
                cb.onPrompt("Consultez votre téléphone puis représentez-le");
                return doProcess(req, cb, true, false);
            case ERROR:
                if (ev.mode == EntryMode.CHIP && req.allowMagstripe) {   // échec puce -> fallback piste
                    cb.onPrompt("Erreur puce, glissez la carte");
                    return doProcess(req, cb, false, true);
                }
                return new EmvOutcome(Decision.ERROR, null, null, false, "Erreur lecture carte");
            case CANCELLED: return new EmvOutcome(Decision.CANCELLED, null, null, false, "Annulée");
            case TIMEOUT: return new EmvOutcome(Decision.TIMEOUT, null, null, false, "Délai dépassé");
            default: break;
        }

        if (ev.mode == EntryMode.CONTACTLESS) { t.showLedAndBeep(true); cb.onPrompt("Carte lue"); }

        TerminalBridge.PinResult pin = null;
        if (st == TerminalBridge.KernelStatus.ONLINE_REQUEST && t.onlinePinRequired()) {
            cb.onPrompt("Saisissez votre code PIN");
            pin = t.inputOnlinePin(Hex.encode(tag(0x5A)).replace("F", ""), req.amount, PIN_TIMEOUT_S);
            if (pin.cancelled) { t.cancel(); return new EmvOutcome(Decision.CANCELLED, null, null, false, "PIN annulé"); }
        }

        CardData card = readCardData(ev.mode, pin);
        if (card.brand == CardBrand.UNKNOWN) {
            t.cancel();
            return new EmvOutcome(Decision.ERROR, card, null, false, "Carte non acceptée");
        }

        switch (st) {
            case APPROVED_OFFLINE:
                return new EmvOutcome(Decision.APPROVED_OFFLINE, card, card.iccData, signature(), "Approuvée");
            case DECLINED_OFFLINE:
                return new EmvOutcome(Decision.DECLINED_OFFLINE, card, card.iccData, false, "Refusée par la carte");
            case ONLINE_REQUEST:
                break;
            default:
                return new EmvOutcome(Decision.ERROR, card, null, false, "Statut kernel inattendu : " + st);
        }

        cb.onPrompt("Autorisation en cours...");
        OnlineResponse resp = cb.onOnlineRequest(card);

        if (ev.mode == EntryMode.CONTACTLESS) {
            // Sans contact : la carte n'est plus dans le champ, pas de 2e GEN AC (sauf kernels qui
            // gèrent le second tap / issuer update) ; la décision de l'hôte fait foi.
            switch (resp.status) {
                case APPROVED: return new EmvOutcome(Decision.APPROVED_ONLINE, card, card.iccData, signature(), "Approuvée");
                case DECLINED: return new EmvOutcome(Decision.DECLINED_ONLINE, card, card.iccData, false, "Refusée");
                default: return new EmvOutcome(Decision.DECLINED_OFFLINE, card, card.iccData, false, "Hôte injoignable");
            }
        }

        boolean responded = resp.status != OnlineResponse.Status.NO_RESPONSE;
        TerminalBridge.KernelStatus fin = t.completeOnline(responded, resp.responseCode, resp.issuerData);
        byte[] finalIcc = collectDe55();
        cb.onPrompt("Retirez la carte");

        if (resp.status == OnlineResponse.Status.APPROVED) {
            return fin == TerminalBridge.KernelStatus.APPROVED
                    ? new EmvOutcome(Decision.APPROVED_ONLINE, card, finalIcc, signature(), "Approuvée")
                    : new EmvOutcome(Decision.DECLINED_BY_CARD_AFTER_ONLINE, card, finalIcc, false, "Refusée par la carte");
        }
        if (resp.status == OnlineResponse.Status.DECLINED) {
            return new EmvOutcome(Decision.DECLINED_ONLINE, card, finalIcc, false, "Refusée");
        }
        return fin == TerminalBridge.KernelStatus.APPROVED
                ? new EmvOutcome(Decision.APPROVED_OFFLINE, card, finalIcc, signature(), "Approuvée (hors ligne)")
                : new EmvOutcome(Decision.DECLINED_OFFLINE, card, finalIcc, false, "Hôte injoignable");
    }

    private EmvOutcome magstripe(EmvRequest req, Callback cb, TerminalBridge.CardEvent ev, boolean fallback) {
        String t2 = ev.track2.replace('=', 'D');
        int sep = t2.indexOf('D');
        if (sep < 12) return new EmvOutcome(Decision.ERROR, null, null, false, "Piste illisible");
        String pan = t2.substring(0, sep);
        String exp = t2.substring(sep + 1, sep + 5);
        CardBrand brand = pan.startsWith("4") ? CardBrand.VISA
                : pan.matches("^(5[1-5]|2[2-7]).*") ? CardBrand.MASTERCARD : CardBrand.UNKNOWN;
        // TODO : plages BIN PURE du scheme pour reconnaître les cartes PURE en piste.
        if (brand == CardBrand.UNKNOWN) return new EmvOutcome(Decision.ERROR, null, null, false, "Carte non acceptée");

        cb.onPrompt("Saisissez votre code PIN");
        TerminalBridge.PinResult pin = t.inputOnlinePin(pan, req.amount, PIN_TIMEOUT_S);
        if (pin.cancelled) return new EmvOutcome(Decision.CANCELLED, null, null, false, "PIN annulé");

        CardData card = new CardData(brand, fallback ? EntryMode.FALLBACK : EntryMode.MAGSTRIPE, null, pan, null,
                exp, t2, brand.label, null, pin.entered ? pin.pinBlock : null, pin.ksn);
        cb.onPrompt("Autorisation en cours...");
        OnlineResponse r = cb.onOnlineRequest(card);
        switch (r.status) {
            case APPROVED: return new EmvOutcome(Decision.APPROVED_ONLINE, card, null, !pin.entered, "Approuvée");
            case DECLINED: return new EmvOutcome(Decision.DECLINED_ONLINE, card, null, false, "Refusée");
            default: return new EmvOutcome(Decision.DECLINED_OFFLINE, card, null, false, "Hôte injoignable");
        }
    }

    private CardData readCardData(EntryMode mode, TerminalBridge.PinResult pin) {
        String aid = hex(0x4F);
        if (aid == null) aid = hex(0x84);
        String pan = hex(0x5A);
        if (pan != null) pan = pan.replace("F", "");
        String track2 = hex(0x57);
        if (track2 != null) track2 = track2.replace("F", "");
        if (pan == null && track2 != null) pan = track2.substring(0, track2.indexOf('D'));
        String exp = hex(0x5F24);
        exp = exp != null ? exp.substring(0, 4) : (track2 != null ? track2.substring(track2.indexOf('D') + 1, track2.indexOf('D') + 5) : null);
        String psn = hex(0x5F34);
        byte[] label = tag(0x50);
        return new CardData(aids.brandOf(aid), mode, aid, pan, psn, exp, track2,
                label != null ? new String(label) : null, collectDe55(),
                pin != null && pin.entered ? pin.pinBlock : null, pin != null ? pin.ksn : null);
    }

    private byte[] collectDe55() {
        List<Tlv> l = new ArrayList<>();
        for (int tg : DE55_TAGS) {
            byte[] v = tag(tg);
            if (v != null && v.length > 0) l.add(new Tlv(tg, v));
        }
        return TlvParser.encode(l);
    }

    /** CVM signature : 9F34 octet 1 (bits 1-6) = 1E ou 1F. */
    private boolean signature() {
        byte[] cvm = tag(0x9F34);
        if (cvm == null || cvm.length < 1) return false;
        int code = cvm[0] & 0x3F;
        return code == 0x1E || code == 0x1F;
    }

    private byte[] tag(int t0) { return t.getTag(t0); }
    private String hex(int t0) { byte[] v = tag(t0); return v == null ? null : Hex.encode(v); }

    /** Paramètres TLV d'un AID, prêts à être chargés dans le kernel par NewlandSdkBridge.loadAids(). */
    public static byte[] aidParams(AidEntry e) {
        List<Tlv> l = new ArrayList<>();
        l.add(Tlv.of("9F06", e.aid));
        l.add(Tlv.of("9F09", e.appVersion));
        l.add(new Tlv(0x9F1B, Hex.decode(String.format("%08X", e.floorLimit))));
        // Les tags TAC/plafonds sans contact sont propriétaires selon le SDK : le bridge les mappe.
        l.add(Tlv.of("DF8120", e.tacDefault));
        l.add(Tlv.of("DF8121", e.tacDenial));
        l.add(Tlv.of("DF8122", e.tacOnline));
        l.add(new Tlv(0xDF8124, Hex.amountToBcd(e.contactlessTxnLimit)));
        l.add(new Tlv(0xDF8126, Hex.amountToBcd(e.contactlessCvmLimit)));
        l.add(new Tlv(0xDF8123, Hex.amountToBcd(e.contactlessFloorLimit)));
        return TlvParser.encode(l);
    }
}
