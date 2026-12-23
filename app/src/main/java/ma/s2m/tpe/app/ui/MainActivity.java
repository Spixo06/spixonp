package ma.s2m.tpe.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AdapterView;
import android.view.View;
import java.util.List;
import ma.s2m.tpe.app.Platform;
import ma.s2m.tpe.app.TpeApp;
import ma.s2m.tpe.core.txn.TransactionType;

/** Écran d'accueil : saisie du montant et choix de l'opération. */
public final class MainActivity extends Activity {
    private EditText amount;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Platform p = TpeApp.get().platform();
        LinearLayout root = Ui.column(this);

        TextView title = Ui.text(this, "S2M Paiement", 26, true);
        title.setTextColor(Ui.BLUE);
        root.addView(title);
        root.addView(Ui.text(this, "VISA  ·  MASTERCARD  ·  PURE      [" + p.name() + "]", 14, false));

        amount = new EditText(this);
        amount.setHint("Montant (" + TpeApp.get().config().currencySymbol + ")");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setTextSize(32);
        amount.setGravity(Gravity.END);
        root.addView(amount);

        List<String> cards = p.testCards();
        if (!cards.isEmpty()) {
            root.addView(Ui.text(this, "Carte simulée :", 14, false));
            Spinner s = new Spinner(this);
            s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cards));
            s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> a, View v, int pos, long id) { p.selectTestCard(pos); }
                @Override public void onNothingSelected(AdapterView<?> a) { }
            });
            root.addView(s);
            root.addView(Ui.text(this, "Centimes .51 = refus provision, .55 = PIN erroné, .91 = pas de réponse", 12, false));
        }

        add(root, "Achat", TransactionType.PURCHASE);
        add(root, "Remboursement", TransactionType.REFUND);
        add(root, "Pré-autorisation", TransactionType.PREAUTH);
        root.addView(withClick(Ui.button(this, "Annulation"), v -> askStanForVoid()));
        root.addView(withClick(Ui.button(this, "Journal et totaux"),
                v -> startActivity(new Intent(this, JournalActivity.class))));

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    private void add(LinearLayout root, String label, TransactionType type) {
        root.addView(withClick(Ui.button(this, label), v -> {
            long minor = parseAmount(amount.getText().toString());
            if (minor <= 0) { Toast.makeText(this, "Saisissez un montant", Toast.LENGTH_SHORT).show(); return; }
            Intent i = new Intent(this, PaymentActivity.class);
            i.putExtra(PaymentActivity.EXTRA_TYPE, type.name());
            i.putExtra(PaymentActivity.EXTRA_AMOUNT, minor);
            startActivity(i);
        }));
    }

    private void askStanForVoid() {
        EditText stan = new EditText(this);
        stan.setInputType(InputType.TYPE_CLASS_NUMBER);
        stan.setHint("N° STAN (voir ticket)");
        new AlertDialog.Builder(this).setTitle("Annulation").setView(stan)
                .setPositiveButton("Valider", (d, w) -> {
                    String s = String.format("%06d", Integer.parseInt("0" + stan.getText().toString().trim()));
                    Intent i = new Intent(this, PaymentActivity.class);
                    i.putExtra(PaymentActivity.EXTRA_TYPE, TransactionType.VOID.name());
                    i.putExtra(PaymentActivity.EXTRA_STAN, s);
                    startActivity(i);
                })
                .setNegativeButton("Retour", null).show();
    }

    static long parseAmount(String s) {
        s = s.trim().replace(',', '.');
        if (s.isEmpty()) return 0;
        try { return Math.round(Double.parseDouble(s) * 100); } catch (NumberFormatException e) { return 0; }
    }

    private static <T extends View> T withClick(T v, View.OnClickListener l) { v.setOnClickListener(l); return v; }
}
