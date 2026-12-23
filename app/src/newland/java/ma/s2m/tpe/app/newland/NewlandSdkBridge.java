package ma.s2m.tpe.app.newland;

import android.content.Context;
import ma.s2m.tpe.core.emv.AidEntry;
import ma.s2m.tpe.core.emv.EntryMode;

/**
 * SEULE classe à compléter avec le SDK Newland.
 *
 * Les noms de classes du SDK varient selon la génération de terminaux et la version livrée par
 * Newland : ils ne sont volontairement pas écrits ici. Pour chaque méthode, le commentaire indique
 * le module du SDK concerné ; reportez-vous à la documentation et aux exemples livrés avec le SDK.
 *
 * Tant qu'elle n'est pas complétée, l'APK « newland » démarre mais toute transaction renvoie
 * une erreur explicite.
 */
public final class NewlandSdkBridge implements TerminalBridge {

    private static UnsupportedOperationException todo(String what) {
        return new UnsupportedOperationException("SDK Newland non intégré : " + what);
    }

    @Override public void open(Context ctx) {
        // TODO SDK : initialiser le service terminal / se lier au service système Newland,
        //            ouvrir les modules lecteur puce, sans contact, piste, PIN pad, imprimante.
    }

    @Override public void loadAids(Iterable<AidEntry> aids) {
        // TODO SDK (module EMV L2) : effacer la liste AID, puis pour chaque entrée :
        //   9F06 = AID, partial select (ASI), 9F09 version appli, TAC default/denial/online (DF8120..22
        //   ou tags propriétaires du SDK), 9F1B floor limit ; pour le sans contact : plafond transaction,
        //   plafond CVM, floor limit sans contact, et l'identifiant de kernel
        //   (Visa payWave = C-3, Mastercard PayPass = C-2, PURE = kernel PURE fourni par Newland).
        //   Utiliser NewlandEmvKernel.aidParams(entry) qui prépare ces TLV.
    }

    @Override public void loadCaPublicKey(String rid, int index, byte[] modulus, byte[] exponent, byte[] checksum) {
        // TODO SDK (module EMV L2) : ajouter la CAPK. Les clés de test et de production
        //   Visa / Mastercard / PURE sont fournies par les schemes et l'acquéreur.
    }

    @Override public CardEvent waitForCard(boolean chip, boolean contactless, boolean magstripe, int timeoutSec) {
        // TODO SDK (module lecteurs) : ouvrir les lecteurs demandés, attendre l'événement
        //   carte insérée / tapée / glissée. Pour la piste : récupérer la piste 2 et indiquer
        //   si le service code commence par 2 ou 6 (carte à puce).
        throw todo("détection carte");
    }

    @Override public KernelStatus startEmv(EntryMode mode, long amount, String currencyCode, String txnTypeHex,
                                           AppSelector selector) {
        // TODO SDK (module EMV L2) : renseigner 9F02, 5F2A, 9C, 9A, 9F21 puis lancer le flux EMV.
        //   Brancher la callback de sélection d'application sur selector.select(labels).
        //   Retourner ONLINE_REQUEST quand la carte renvoie un ARQC.
        throw todo("démarrage EMV");
    }

    @Override public boolean onlinePinRequired() {
        // TODO SDK : lire le résultat CVM fourni par le kernel (ou le tag 9F34).
        return false;
    }

    @Override public PinResult inputOnlinePin(String pan, long amount, int timeoutSec) {
        // TODO SDK (PIN pad) : saisie PIN online, format ISO 9564 format 0 (ou 4 si exigé),
        //   chiffrement DUKPT ou Master/Session selon le mode de gestion de clés retenu avec SPX.
        throw todo("saisie PIN");
    }

    @Override public byte[] getTag(int tag) {
        // TODO SDK (module EMV L2) : lecture d'un tag de la session courante.
        throw todo("lecture tag");
    }

    @Override public KernelStatus completeOnline(boolean hostResponded, String responseCode, byte[] issuerData) {
        // TODO SDK (module EMV L2) : fournir 8A (code réponse ASCII), 91 (Issuer Authentication Data),
        //   scripts 71/72 puis exécuter la 2e GENERATE AC. Retourner APPROVED ou DECLINED.
        throw todo("fin de transaction online");
    }

    @Override public void cancel() {
        // TODO SDK : annuler la détection carte / le flux EMV en cours.
    }

    @Override public void showLedAndBeep(boolean success) {
        // TODO SDK : LED sans contact (exigence EMV contactless) et bip.
    }

    @Override public void close() {
        // TODO SDK : fermer les modules.
    }
}
