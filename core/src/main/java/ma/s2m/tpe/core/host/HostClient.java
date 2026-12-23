package ma.s2m.tpe.core.host;

import java.io.IOException;
import ma.s2m.tpe.core.iso.IsoMessage;

/** Canal vers l'hôte d'autorisation (SPX ou autre switch). */
public interface HostClient {
    /** Envoie une requête et attend la réponse. Lève HostTimeoutException si pas de réponse. */
    IsoMessage exchange(IsoMessage request) throws IOException;

    final class HostTimeoutException extends IOException {
        public HostTimeoutException(String m) { super(m); }
    }
}
