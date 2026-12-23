package ma.s2m.tpe.core.emv;

/**
 * Abstraction du kernel EMV L2. Implémentée par :
 *  - SimulatedEmvKernel (démo, tests) ;
 *  - NewlandEmvKernel (module app, s'appuie sur le SDK Newland et ses kernels certifiés
 *    contact EMV, Visa payWave (C-3), Mastercard PayPass (C-2) et PURE).
 *
 * L'appel est synchrone et bloquant : il doit être exécuté hors du thread UI.
 */
public interface EmvKernel {

    interface Callback {
        /** Affichage d'un message à l'utilisateur (« Présentez la carte », « Retirez la carte »...). */
        void onPrompt(String message);

        /** Choix d'application quand plusieurs AID sont candidats. Retourne l'index choisi ou -1. */
        int onSelectApplication(String[] labels);

        /** Le kernel a besoin d'une autorisation online. Doit retourner la réponse de l'hôte. */
        OnlineResponse onOnlineRequest(CardData card);
    }

    /** Charge AID, clés CA publiques et paramètres terminal dans le kernel. */
    void loadParameters(AidTable aids);

    EmvOutcome process(EmvRequest request, Callback callback);

    /** Interrompt une transaction en cours (bouton Annuler). */
    void abort();
}
