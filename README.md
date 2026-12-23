# S2M Paiement — application TPE Newland (VISA · Mastercard · PURE)

Application de paiement Android pour terminaux Newland (N910, N950, X800…), acceptant
VISA, Mastercard et PURE (Thales) en puce, sans contact et piste, avec autorisation
ISO 8583 vers l'hôte (SPX).

## 1. Contenu

```
core/   Moteur de paiement en Java pur, sans dépendance Android (testé : 28 tests OK)
        tlv/      BER-TLV
        emv/      Table AID et détection VISA / MC / PURE, contrat du kernel, kernel simulé
        iso/      ISO 8583 (packer, dictionnaire, masquage PAN dans les logs)
        host/     Client TCP/TLS (en-tête 2 octets + TPDU), hôte simulé
        txn/      Moteur de transaction, journal, annulation automatique, codes réponse
        receipt/  Ticket 32 colonnes
app/    Application Android
        src/main     Écrans (accueil/montant, paiement, journal et totaux)
        src/demo     Flavor « demo » : kernel + hôte simulés, s'installe sur tout Android
        src/newland  Flavor « newland » : adaptateur EMV Newland + hôte TCP réel
```

Fonctions : achat, remboursement, pré-autorisation, annulation par STAN, annulation
automatique (timeout, refus carte après accord hôte), fallback piste, PIN online, choix
d'application, ticket commerçant et client, journal et totaux du lot.

## 2. Obtenir l'APK de démo

**Option A : Android Studio** (Hedgehog ou plus récent, JDK 17)
1. Ouvrir le dossier du projet.
2. Build Variants : choisir `demoDebug`.
3. Build › Build APK(s). L'APK est dans `app/build/outputs/apk/demo/debug/`.

En ligne de commande : `./gradlew :app:assembleDemoDebug`

**Option B : GitHub, sans rien installer**
Pousser le projet sur un dépôt GitHub (privé). Le workflow `.github/workflows/build-apk.yml`
lance les tests puis compile l'APK. Le fichier se télécharge dans l'onglet Actions,
artefact `apk-demo`.

Dans l'APK de démo, choisissez la carte simulée (VISA, MC ou PURE, puce ou sans contact).
Les centimes du montant pilotent la réponse : `.51` refus provision, `.55` PIN erroné,
`.91` pas de réponse (déclenche l'annulation automatique), autres montants approuvés.

## 3. Passer sur un vrai terminal Newland

1. **Obtenir de Newland** (sous NDA, via votre contact commercial ou FAE Newland) :
   le SDK terminal, les kernels EMV L2 certifiés (contact, Visa payWave, Mastercard PayPass,
   PURE), la documentation et un terminal de développement débloqué.
2. Copier les `.jar` / `.aar` dans `app/libs/`.
3. Compléter **une seule classe** : `app/src/newland/.../newland/NewlandSdkBridge.java`.
   Chaque méthode indique le module du SDK à appeler. Toute la logique EMV (choix
   d'interface, fallback, PIN, DE55, 2e GENERATE AC, mapping des résultats) est déjà dans
   `NewlandEmvKernel`.
4. Compléter `NewlandPrinter` (impression) et ajouter dans le manifeste les permissions
   propriétaires indiquées par le SDK.
5. Compiler la variante `newlandRelease`, puis **signer l'APK avec l'outil de signature
   Newland** : un terminal de production refuse les APK non signés par ce circuit.

## 4. Points à aligner avant production

| Sujet | Où | À faire |
|---|---|---|
| Spec d'interface hôte | `core/iso/IsoSpec`, `TransactionEngine` | Encodage (ASCII/BCD), TPDU, champs privés, MAC, DE90, clôture 0500 selon la spec SPX |
| AID PURE | `AidTable` | Remplacer l'AID fictif `F0000000000001` par celui du scheme PURE concerné (+ TAC, plafonds) |
| Paramètres EMV | `AidTable`, `TerminalConfig` | TAC, plafonds sans contact, clés CA : à recevoir du TMS / de l'acquéreur |
| Gestion de clés PIN | `NewlandSdkBridge.inputOnlinePin` | DUKPT ou Master/Session, injection de clés |
| Journal | `Journal` | Version persistante (Room/SQLite) pour que l'annulation automatique survive à un redémarrage |
| Téléparamétrage | `TpeApp` | Charger config, AID et CAPK depuis le TMS Newland ou SPX |
| Liste DE55 | `NewlandEmvKernel.DE55_TAGS` | Valider avec SPX et les exigences PURE |

## 5. Certifications à prévoir

- **Terminal** : PCI PTS et EMV L1/L2 portés par Newland pour le matériel et les kernels
  (vérifier que les versions de kernels livrées sont certifiées pour votre modèle).
- **Application (L3)** : tests d'intégration avec l'acquéreur pour chaque marque
  (outils de test Visa et Mastercard pour contact et sans contact ; plan de tests défini
  par le scheme PURE concerné).
- **Hôte** : recette de l'interface ISO 8583 avec SPX.

## 6. Tests du moteur

```
./gradlew :core:selfTest
```
