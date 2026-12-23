package ma.s2m.tpe.app;

import android.content.Context;
import java.util.List;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.emv.EmvKernel;
import ma.s2m.tpe.core.host.HostClient;

/** Services dépendants de la cible (démo ou terminal Newland). Fourni par PlatformFactory du flavor. */
public interface Platform {
    String name();
    void init(Context ctx);
    EmvKernel kernel();
    HostClient host(TerminalConfig cfg);
    ReceiptPrinter printer();

    /** Cartes simulées proposées à l'écran (flavor demo uniquement, liste vide sinon). */
    List<String> testCards();
    void selectTestCard(int index);
}
