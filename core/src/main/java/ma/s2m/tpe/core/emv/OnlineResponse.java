package ma.s2m.tpe.core.emv;

/** Réponse de l'hôte transmise au kernel pour la 2e GENERATE AC. */
public final class OnlineResponse {
    public enum Status { APPROVED, DECLINED, NO_RESPONSE }

    public final Status status;
    public final String responseCode;  // DE39
    public final String authCode;      // DE38
    public final byte[] issuerData;    // DE55 retour (91, 71, 72...)

    public OnlineResponse(Status status, String responseCode, String authCode, byte[] issuerData) {
        this.status = status; this.responseCode = responseCode; this.authCode = authCode;
        this.issuerData = issuerData;
    }

    public static OnlineResponse noResponse() {
        return new OnlineResponse(Status.NO_RESPONSE, null, null, null);
    }
}
