package ma.s2m.tpe.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import ma.s2m.tpe.app.TpeApp;
import ma.s2m.tpe.core.receipt.ReceiptBuilder;
import ma.s2m.tpe.core.txn.TransactionEngine;
import ma.s2m.tpe.core.txn.TransactionResult;
import ma.s2m.tpe.core.txn.TransactionType;

/** Écran de paiement : déroulé carte, statut en direct, résultat, ticket. */
public final class PaymentActivity extends Activity {
    static final String EXTRA_TYPE = "type", EXTRA_AMOUNT = "amount", EXTRA_STAN = "stan";

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TextView status, result, receiptView;
    private Button cancel, print, done;
    private volatile boolean running;
    private TransactionResult last;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TransactionType type = TransactionType.valueOf(getIntent().getStringExtra(EXTRA_TYPE));
        long amount = getIntent().getLongExtra(EXTRA_AMOUNT, 0);
        String stan = getIntent().getStringExtra(EXTRA_STAN);
        String cur = TpeApp.get().config().currencySymbol;

        LinearLayout root = Ui.column(this);
        TextView title = Ui.text(this, type.label, 22, true);
        title.setTextColor(Ui.BLUE);
        root.addView(title);
        if (type != TransactionType.VOID) root.addView(Ui.text(this, ReceiptBuilder.formatAmount(amount) + " " + cur, 36, true));
        else root.addView(Ui.text(this, "STAN " + stan, 20, false));

        status = Ui.text(this, "Préparation...", 20, false);
        root.addView(status);
        result = Ui.text(this, "", 24, true);
        root.addView(result);
        receiptView = Ui.text(this, "", 13, false);
        receiptView.setTypeface(Typeface.MONOSPACE);
        root.addView(receiptView);

        cancel = Ui.button(this, "Annuler");
        cancel.setBackgroundColor(Color.rgb(190, 30, 45));
        cancel.setOnClickListener(v -> { TpeApp.get().platform().kernel().abort(); status.setText("Annulation..."); });
        root.addView(cancel);
        print = Ui.button(this, "Imprimer ticket client");
        print.setOnClickListener(v -> printCustomerCopy());
        done = Ui.button(this, "Terminer");
        done.setOnClickListener(v -> finish());

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);

        running = true;
        worker.execute(() -> {
            TransactionEngine e = TpeApp.get().engine();
            TransactionResult r = type == TransactionType.VOID
                    ? e.voidTransaction(stan, listener)
                    : e.run(type, amount, listener);
            main.post(() -> showResult(r));
        });
    }

    private final TransactionEngine.UiListener listener = new TransactionEngine.UiListener() {
        @Override public void onStatus(String m) { main.post(() -> status.setText(m)); }

        @Override public int onSelectApplication(String[] labels) {
            // Appelé depuis le thread de transaction : on bloque jusqu'au choix du porteur.
            CountDownLatch latch = new CountDownLatch(1);
            AtomicInteger choice = new AtomicInteger(-1);
            main.post(() -> new AlertDialog.Builder(PaymentActivity.this).setTitle("Choisissez l'application")
                    .setItems(labels, (d, w) -> { choice.set(w); latch.countDown(); })
                    .setOnCancelListener(d -> latch.countDown()).show());
            try { latch.await(); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            return choice.get();
        }
    };

    private void showResult(TransactionResult r) {
        running = false;
        last = r;
        LinearLayout root = (LinearLayout) cancel.getParent();
        root.removeView(cancel);
        status.setText("");
        result.setText(r.message);
        result.setTextColor(r.approved ? Color.rgb(0, 140, 70) : Color.rgb(190, 30, 45));
        if (r.receipt != null) {
            receiptView.setText(r.receipt);
            // Ticket commerçant imprimé automatiquement
            if (!TpeApp.get().platform().printer().print(r.receipt)) {
                Toast.makeText(this, "Impression impossible (papier ?)", Toast.LENGTH_LONG).show();
            }
            if (r.record != null) root.addView(print);
        }
        root.addView(done);
    }

    private void printCustomerCopy() {
        if (last == null || last.record == null) return;
        String copy = ReceiptBuilder.build(TpeApp.get().config(), last.record, true, false);
        if (!TpeApp.get().platform().printer().print(copy)) Toast.makeText(this, "Impression impossible", Toast.LENGTH_LONG).show();
    }

    @Override public void onBackPressed() {
        if (running) { Toast.makeText(this, "Transaction en cours, utilisez Annuler", Toast.LENGTH_SHORT).show(); return; }
        super.onBackPressed();
    }

    @Override protected void onDestroy() { worker.shutdown(); super.onDestroy(); }
}
