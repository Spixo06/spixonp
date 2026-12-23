package ma.s2m.tpe.core.txn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import ma.s2m.tpe.core.iso.IsoMessage;

/**
 * Journal des transactions et annulation automatique en attente.
 * Implémentation mémoire ; sur Android, la remplacer par une version persistante (Room/SQLite)
 * pour que l'annulation automatique survive à un redémarrage du terminal.
 */
public class Journal {
    private final List<TransactionRecord> records = new ArrayList<>();
    private IsoMessage pendingReversal;
    private int stan = 0;

    public synchronized String nextStan() {
        stan = stan % 999999 + 1;
        return String.format("%06d", stan);
    }

    public synchronized void add(TransactionRecord r) { records.add(r); }
    public synchronized List<TransactionRecord> all() { return Collections.unmodifiableList(new ArrayList<>(records)); }

    public synchronized TransactionRecord findByStan(String s) {
        for (TransactionRecord r : records) if (r.stan.equals(s)) return r;
        return null;
    }

    public synchronized void setPendingReversal(IsoMessage m) { pendingReversal = m; }
    public synchronized IsoMessage pendingReversal() { return pendingReversal; }
    public synchronized void clearPendingReversal() { pendingReversal = null; }

    /** Totaux du lot pour la clôture : [nb achats, montant achats, nb remb., montant remb.]. */
    public synchronized long[] batchTotals() {
        long[] t = new long[4];
        for (TransactionRecord r : records) {
            if (!r.approved || r.voided) continue;
            if (r.type == TransactionType.PURCHASE) { t[0]++; t[1] += r.amount; }
            if (r.type == TransactionType.REFUND) { t[2]++; t[3] += r.amount; }
        }
        return t;
    }
}
