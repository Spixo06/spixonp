package ma.s2m.tpe.core.receipt;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.txn.ResponseCodes;
import ma.s2m.tpe.core.txn.TransactionRecord;

/** Ticket texte 32 colonnes (largeur standard des imprimantes thermiques Newland 58 mm). */
public final class ReceiptBuilder {
    private static final int W = 32;
    private ReceiptBuilder() {}

    public static String build(TerminalConfig cfg, TransactionRecord r, boolean customerCopy, boolean signature) {
        StringBuilder sb = new StringBuilder();
        center(sb, cfg.merchantName);
        center(sb, cfg.merchantCity);
        line(sb, '-');
        String d = new SimpleDateFormat("dd/MM/yyyy  HH:mm:ss", Locale.FRANCE).format(new Date(r.timestamp));
        sb.append(d).append('\n');
        kv(sb, "TID", cfg.terminalId);
        kv(sb, "MID", cfg.merchantId);
        line(sb, '-');
        center(sb, r.type.label);
        kv(sb, "CARTE", r.brand.label);
        kv(sb, "", r.maskedPan);
        kv(sb, "MODE", r.entryMode.name());
        if (r.aid != null) kv(sb, "AID", r.aid);
        if (r.appLabel != null) kv(sb, "APP", r.appLabel);
        kv(sb, "STAN", r.stan);
        if (r.rrn != null) kv(sb, "RRN", r.rrn);
        if (r.authCode != null) kv(sb, "AUTO", r.authCode);
        line(sb, '-');
        kv(sb, "MONTANT", formatAmount(r.amount) + " " + cfg.currencySymbol);
        line(sb, '-');
        center(sb, r.approved ? "TRANSACTION APPROUVEE" : ResponseCodes.label(r.responseCode));
        if (r.approved && signature && !customerCopy) {
            sb.append("\nSIGNATURE :\n\n\n");
        }
        sb.append('\n');
        center(sb, customerCopy ? "TICKET CLIENT" : "TICKET COMMERCANT");
        return sb.toString();
    }

    public static String formatAmount(long minor) {
        return String.format(Locale.FRANCE, "%d,%02d", minor / 100, minor % 100);
    }

    private static void center(StringBuilder sb, String s) {
        if (s.length() > W) s = s.substring(0, W);
        int pad = (W - s.length()) / 2;
        for (int i = 0; i < pad; i++) sb.append(' ');
        sb.append(s).append('\n');
    }
    private static void kv(StringBuilder sb, String k, String v) {
        int spaces = Math.max(1, W - k.length() - v.length());
        sb.append(k);
        for (int i = 0; i < spaces; i++) sb.append(' ');
        sb.append(v).append('\n');
    }
    private static void line(StringBuilder sb, char c) {
        for (int i = 0; i < W; i++) sb.append(c);
        sb.append('\n');
    }
}
