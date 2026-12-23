package ma.s2m.tpe.app.newland;

import android.content.Context;
import ma.s2m.tpe.core.emv.AidEntry;
import ma.s2m.tpe.core.emv.EntryMode;

/**
 * Contrat minimal entre l'application et le SDK Newland.
 * Toute la logique (choix du kernel, données DE55, gestion online, mapping des résultats)
 * est dans NewlandEmvKernel ; seule l'implémentation de cette interface (NewlandSdkBridge)
 * appelle directement le SDK fourni par Newland. Changer de version de SDK, voire de
 * constructeur, ne touche donc qu'une seule classe.
 */
public interface TerminalBridge {

    final class CardEvent {
        public final EntryMode mode;   // CHIP, CONTACTLESS, MAGSTRIPE
        public final String track2;    // uniquement pour MAGSTRIPE
        public final boolean chipCardSwiped; // service code 2xx/6xx -> fallback interdit sauf échec puce
        public CardEvent(EntryMode mode, String track2, boolean chipCardSwiped) {
            this.mode = mode; this.track2 = track2; this.chipCardSwiped = chipCardSwiped;
        }
    }

    enum KernelStatus {
        ONLINE_REQUEST, APPROVED_OFFLINE, DECLINED_OFFLINE, APPROVED, DECLINED,
        TRY_OTHER_INTERFACE, PRESENT_CARD_AGAIN, /** contactless : voir le téléphone (CDCVM) */ SEE_PHONE,
        CANCELLED, TIMEOUT, ERROR
    }

    final class PinResult {
        public final boolean entered, bypassed, cancelled;
        public final byte[] pinBlock; public final String ksn;
        public PinResult(boolean entered, boolean bypassed, boolean cancelled, byte[] pinBlock, String ksn) {
            this.entered = entered; this.bypassed = bypassed; this.cancelled = cancelled;
            this.pinBlock = pinBlock; this.ksn = ksn;
        }
    }

    interface AppSelector { int select(String[] labels); }

    void open(Context ctx);

    /** Efface puis charge les AID (contact et sans contact) et leurs paramètres TLV dans les kernels. */
    void loadAids(Iterable<AidEntry> aids);

    /** Charge les clés publiques CA (RID, index, module, exposant, checksum). Source : TMS/scheme. */
    void loadCaPublicKey(String rid, int index, byte[] modulus, byte[] exponent, byte[] checksum);

    /** Ouvre les lecteurs demandés et attend une carte. Retourne null si timeout ou annulation. */
    CardEvent waitForCard(boolean chip, boolean contactless, boolean magstripe, int timeoutSec);

    /**
     * Démarre le traitement EMV sur l'interface détectée (le SDK choisit le kernel :
     * EMV contact, payWave, PayPass, PURE...) jusqu'à la 1re GENERATE AC.
     */
    KernelStatus startEmv(EntryMode mode, long amount, String currencyCode, String txnTypeHex, AppSelector selector);

    /** Le kernel demande-t-il un PIN online (CVM) ? */
    boolean onlinePinRequired();

    /** Saisie PIN sur le PIN pad sécurisé (PCI PTS) ; le PIN ne quitte jamais le module sécurisé en clair. */
    PinResult inputOnlinePin(String pan, long amount, int timeoutSec);

    /** Lit un tag EMV de la session courante (null si absent). */
    byte[] getTag(int tag);

    /** Fournit la réponse de l'hôte au kernel et termine la transaction (2e GENERATE AC, scripts). */
    KernelStatus completeOnline(boolean hostResponded, String responseCode, byte[] issuerData);

    void cancel();

    void showLedAndBeep(boolean success);

    void close();
}
