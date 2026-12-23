package ma.s2m.tpe.app.newland;

import android.util.Log;
import ma.s2m.tpe.app.ReceiptPrinter;

/** Impression thermique via le SDK Newland. */
public final class NewlandPrinter implements ReceiptPrinter {
    @Override public boolean print(String receipt) {
        // TODO SDK (module imprimante) : vérifier l'état (papier, surchauffe), imprimer le texte en
        //   police monospace 32 colonnes, avancer le papier, attendre la fin d'impression.
        Log.i("TPE-TICKET", "\n" + receipt);
        return false;
    }
}
