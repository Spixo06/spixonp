package ma.s2m.tpe.app.ui;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import ma.s2m.tpe.app.TpeApp;
import ma.s2m.tpe.core.receipt.ReceiptBuilder;
import ma.s2m.tpe.core.txn.TransactionRecord;

/** Journal des transactions et totaux du lot (pré-clôture). */
public final class JournalActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String cur = TpeApp.get().config().currencySymbol;
        LinearLayout root = Ui.column(this);
        TextView t = Ui.text(this, "Journal", 22, true);
        t.setTextColor(Ui.BLUE);
        root.addView(t);

        long[] tot = TpeApp.get().engine().journal().batchTotals();
        root.addView(Ui.text(this, "Achats : " + tot[0] + " · " + ReceiptBuilder.formatAmount(tot[1]) + " " + cur
                + "\nRemboursements : " + tot[2] + " · " + ReceiptBuilder.formatAmount(tot[3]) + " " + cur
                + "\nNet : " + ReceiptBuilder.formatAmount(tot[1] - tot[3]) + " " + cur, 16, true));

        List<TransactionRecord> all = TpeApp.get().engine().journal().all();
        SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE);
        StringBuilder sb = new StringBuilder();
        for (int i = all.size() - 1; i >= 0; i--) {
            TransactionRecord r = all.get(i);
            sb.append(f.format(new Date(r.timestamp))).append("  STAN ").append(r.stan).append('\n')
              .append(r.type.label).append("  ").append(r.brand.label).append(' ').append(r.maskedPan).append('\n')
              .append(ReceiptBuilder.formatAmount(r.amount)).append(' ').append(cur).append("  ")
              .append(r.approved ? "OK" : "REFUS " + (r.responseCode == null ? "-" : r.responseCode))
              .append(r.voided ? "  (ANNULEE)" : "").append("\n\n");
        }
        TextView list = Ui.text(this, all.isEmpty() ? "Aucune transaction." : sb.toString(), 13, false);
        list.setTypeface(Typeface.MONOSPACE);
        root.addView(list);
        // TODO : bouton « Clôture » -> message de réconciliation 0500 vers l'hôte puis remise à zéro du lot.

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }
}
