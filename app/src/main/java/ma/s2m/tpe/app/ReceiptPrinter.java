package ma.s2m.tpe.app;

public interface ReceiptPrinter {
    /** Imprime un ticket texte ; retourne false si l'imprimante est absente, sans papier, etc. */
    boolean print(String receipt);
}
