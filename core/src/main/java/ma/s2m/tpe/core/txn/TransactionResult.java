package ma.s2m.tpe.core.txn;

/** Résultat présenté à l'écran / imprimé. */
public final class TransactionResult {
    public final boolean approved;
    public final String message;
    public final TransactionRecord record; // null si la carte n'a pas été lue
    public final String receipt;           // ticket commerçant/client, ou null

    public TransactionResult(boolean approved, String message, TransactionRecord record, String receipt) {
        this.approved = approved; this.message = message; this.record = record; this.receipt = receipt;
    }
}
