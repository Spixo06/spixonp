package ma.s2m.tpe.core.txn;

public enum TransactionType {
    PURCHASE("ACHAT", "0200", "000000", "00"),
    REFUND("REMBOURSEMENT", "0200", "200000", "20"),
    PREAUTH("PRE-AUTORISATION", "0100", "300000", "30"),
    VOID("ANNULATION", "0400", "000000", "00");

    public final String label, mti, processingCode, emvTypeHex;

    TransactionType(String label, String mti, String processingCode, String emvTypeHex) {
        this.label = label; this.mti = mti; this.processingCode = processingCode; this.emvTypeHex = emvTypeHex;
    }
}
