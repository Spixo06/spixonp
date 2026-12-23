package ma.s2m.tpe.core.txn;

/** Libellés DE39 (ISO 8583:1987). À compléter selon le référentiel de l'hôte. */
public final class ResponseCodes {
    private ResponseCodes() {}

    public static String label(String rc) {
        if (rc == null) return "PAS DE REPONSE";
        switch (rc) {
            case "00": return "APPROUVEE";
            case "01": case "02": return "APPELER L'EMETTEUR";
            case "04": case "07": return "CARTE A CAPTURER";
            case "05": return "REFUSEE";
            case "12": return "TRANSACTION INVALIDE";
            case "13": return "MONTANT INVALIDE";
            case "14": return "CARTE INVALIDE";
            case "51": return "PROVISION INSUFFISANTE";
            case "54": return "CARTE EXPIREE";
            case "55": return "CODE PIN ERRONE";
            case "57": case "58": return "TRANSACTION NON PERMISE";
            case "61": return "PLAFOND DEPASSE";
            case "75": return "NOMBRE D'ESSAIS PIN DEPASSE";
            case "91": case "96": return "EMETTEUR INDISPONIBLE";
            default: return "REFUSEE (" + rc + ")";
        }
    }
}
