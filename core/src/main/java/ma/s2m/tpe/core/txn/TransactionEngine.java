package ma.s2m.tpe.core.txn;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.emv.CardData;
import ma.s2m.tpe.core.emv.EmvKernel;
import ma.s2m.tpe.core.emv.EmvOutcome;
import ma.s2m.tpe.core.emv.EmvRequest;
import ma.s2m.tpe.core.emv.EntryMode;
import ma.s2m.tpe.core.emv.OnlineResponse;
import ma.s2m.tpe.core.host.HostClient;
import ma.s2m.tpe.core.iso.IsoMessage;
import ma.s2m.tpe.core.receipt.ReceiptBuilder;

/**
 * Orchestration d'une transaction : annulation en attente -> kernel EMV -> autorisation
 * ISO 8583 -> 2e GEN AC -> journal -> ticket. Indépendant du matériel (testable en JVM).
 */
public final class TransactionEngine {

    public interface UiListener { void onStatus(String message); int onSelectApplication(String[] labels); }

    private final TerminalConfig cfg; private final EmvKernel kernel;
    private final HostClient host; private final Journal journal;

    public TransactionEngine(TerminalConfig cfg, EmvKernel kernel, HostClient host, Journal journal) {
        this.cfg = cfg; this.kernel = kernel; this.host = host; this.journal = journal;
    }

    public Journal journal() { return journal; }

    // ---------------------------------------------------------------- Achat / remboursement / pré-auto
    public TransactionResult run(TransactionType type, long amount, UiListener ui) {
        if (type == TransactionType.VOID) throw new IllegalArgumentException("Utiliser voidTransaction()");
        if (amount <= 0) return new TransactionResult(false, "Montant invalide", null, null);

        sendPendingReversal(ui);

        final String stan = journal.nextStan();
        final Date now = new Date();
        final String de7 = fmt("MMddHHmmss", now, true);
        final IsoMessage[] lastResponse = new IsoMessage[1];

        EmvRequest req = new EmvRequest(type, amount, cfg.currencyCode,
                cfg.contactEnabled, cfg.contactlessEnabled && type != TransactionType.REFUND, cfg.magstripeEnabled);

        EmvOutcome out = kernel.process(req, new EmvKernel.Callback() {
            @Override public void onPrompt(String m) { ui.onStatus(m); }
            @Override public int onSelectApplication(String[] labels) { return ui.onSelectApplication(labels); }
            @Override public OnlineResponse onOnlineRequest(CardData card) {
                IsoMessage msg = buildFinancialRequest(type, amount, stan, now, de7, card);
                // L'annulation est mémorisée AVANT l'envoi : si le terminal s'éteint, elle partira au prochain démarrage.
                journal.setPendingReversal(buildReversal(msg, "68"));
                try {
                    IsoMessage resp = host.exchange(msg);
                    journal.clearPendingReversal();
                    lastResponse[0] = resp;
                    String rc = resp.get(39);
                    OnlineResponse.Status st = "00".equals(rc) ? OnlineResponse.Status.APPROVED : OnlineResponse.Status.DECLINED;
                    return new OnlineResponse(st, rc, resp.get(38), resp.getBinary(55));
                } catch (IOException e) {
                    return OnlineResponse.noResponse();
                }
            }
        });

        IsoMessage resp = lastResponse[0];
        CardData card = out.card;
        switch (out.decision) {
            case APPROVED_ONLINE:
            case APPROVED_OFFLINE: {
                TransactionRecord r = record(type, amount, stan, resp, card, true, de7);
                journal.add(r);
                return new TransactionResult(true, "APPROUVEE", r, ReceiptBuilder.build(cfg, r, false, out.signatureRequired));
            }
            case DECLINED_BY_CARD_AFTER_ONLINE: {
                // Hôte a approuvé mais la carte refuse : annulation obligatoire.
                IsoMessage original = buildFinancialRequest(type, amount, stan, now, de7, card);
                journal.setPendingReversal(buildReversal(original, "E1"));
                sendPendingReversal(ui);
                TransactionRecord r = record(type, amount, stan, resp, card, false, de7);
                journal.add(r);
                return new TransactionResult(false, "REFUSEE PAR LA CARTE", r, ReceiptBuilder.build(cfg, r, false, false));
            }
            case DECLINED_ONLINE:
            case DECLINED_OFFLINE: {
                if (resp == null && journal.pendingReversal() != null) sendPendingReversal(ui);
                if (card == null) return new TransactionResult(false, out.message, null, null);
                TransactionRecord r = record(type, amount, stan, resp, card, false, de7);
                journal.add(r);
                String label = resp != null ? ResponseCodes.label(resp.get(39)) : "PAS DE REPONSE DE L'HOTE";
                return new TransactionResult(false, label, r, ReceiptBuilder.build(cfg, r, false, false));
            }
            default:
                return new TransactionResult(false, out.message, null, null);
        }
    }

    // ---------------------------------------------------------------- Annulation commerçant
    public TransactionResult voidTransaction(String stan, UiListener ui) {
        TransactionRecord orig = journal.findByStan(stan);
        if (orig == null || !orig.approved || orig.voided) {
            return new TransactionResult(false, "Transaction introuvable ou non annulable", null, null);
        }
        sendPendingReversal(ui);
        ui.onStatus("Annulation en cours...");
        IsoMessage m = new IsoMessage("0400");
        m.set(3, orig.type.processingCode).set(4, String.valueOf(orig.amount))
         .set(7, fmt("MMddHHmmss", new Date(), true)).set(11, journal.nextStan())
         .set(24, cfg.nii).set(25, "00").set(37, orig.rrn).set(38, orig.authCode)
         .set(41, cfg.terminalId).set(42, cfg.merchantId).set(49, cfg.currencyCode)
         .set(90, originalData(orig.type.mti, orig.stan, orig.transmissionDateTime));
        try {
            IsoMessage r = host.exchange(m);
            if (!"00".equals(r.get(39))) return new TransactionResult(false, ResponseCodes.label(r.get(39)), orig, null);
            orig.voided = true;
            TransactionRecord v = new TransactionRecord(TransactionType.VOID, orig.amount, m.get(11), orig.rrn,
                    orig.authCode, "00", orig.brand, orig.entryMode, orig.maskedPan, orig.aid, orig.appLabel,
                    System.currentTimeMillis(), true, m.get(7));
            journal.add(v);
            return new TransactionResult(true, "ANNULATION ACCEPTEE", v, ReceiptBuilder.build(cfg, v, false, false));
        } catch (IOException e) {
            return new TransactionResult(false, "Hôte injoignable, réessayez", orig, null);
        }
    }

    // ---------------------------------------------------------------- Annulation automatique
    public void sendPendingReversal(UiListener ui) {
        IsoMessage rev = journal.pendingReversal();
        if (rev == null) return;
        ui.onStatus("Envoi annulation automatique...");
        try {
            IsoMessage r = host.exchange(rev);
            if (r != null) journal.clearPendingReversal();
        } catch (IOException e) {
            // reste en attente, renvoyée à la prochaine transaction
        }
    }

    // ---------------------------------------------------------------- Construction des messages
    IsoMessage buildFinancialRequest(TransactionType type, long amount, String stan, Date now, String de7, CardData c) {
        IsoMessage m = new IsoMessage(type.mti);
        m.set(2, c.pan)
         .set(3, type.processingCode)
         .set(4, String.valueOf(amount))
         .set(7, de7)
         .set(11, stan)
         .set(12, fmt("HHmmss", now, false))
         .set(13, fmt("MMdd", now, false))
         .set(14, c.expiry)
         .set(22, c.entryMode.isoCode + (c.pinBlock != null ? "1" : "2"))
         .set(24, cfg.nii)
         .set(25, "00")
         .set(35, c.track2.replace('D', '='))
         .set(41, cfg.terminalId)
         .set(42, cfg.merchantId)
         .set(49, cfg.currencyCode);
        if (c.panSequence != null && (c.entryMode == EntryMode.CHIP || c.entryMode == EntryMode.CONTACTLESS)) {
            m.set(23, "0" + c.panSequence);
        }
        if (c.pinBlock != null) m.setBinary(52, c.pinBlock);
        if (c.iccData != null && c.iccData.length > 0) m.setBinary(55, c.iccData);
        return m;
    }

    IsoMessage buildReversal(IsoMessage original, String reasonCode) {
        IsoMessage r = new IsoMessage("0400");
        for (int f : new int[]{2, 3, 4, 11, 14, 22, 23, 24, 25, 41, 42, 49, 55}) if (original.has(f)) r.set(f, original.get(f));
        r.set(7, original.get(7));
        r.set(39, reasonCode);
        r.set(90, originalData(original.mti(), original.get(11), original.get(7)));
        return r;
    }

    private String originalData(String mti, String stan, String de7) {
        // DE90 : MTI(4) STAN(6) DE7(10) code acquéreur(11) code forwarding(11)
        return mti + stan + de7 + "00000000000" + "00000000000";
    }

    private TransactionRecord record(TransactionType type, long amount, String stan, IsoMessage resp, CardData c,
                                     boolean approved, String de7) {
        return new TransactionRecord(type, amount, stan,
                resp != null ? resp.get(37) : null, resp != null ? resp.get(38) : null,
                resp != null ? resp.get(39) : null, c.brand, c.entryMode, IsoMessage.mask(c.pan),
                c.aid, c.appLabel, System.currentTimeMillis(), approved, de7);
    }

    private static String fmt(String pattern, Date d, boolean gmt) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
        if (gmt) f.setTimeZone(TimeZone.getTimeZone("GMT"));
        return f.format(d);
    }
}
