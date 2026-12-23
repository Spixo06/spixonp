package ma.s2m.tpe.core.host;

import java.io.IOException;
import java.util.Random;
import ma.s2m.tpe.core.iso.IsoMessage;
import ma.s2m.tpe.core.iso.IsoPacker;

/**
 * Hôte simulé. Règles de démo sur les centimes du montant (DE4) :
 *   ...00 à ...50 -> approuvé (00)
 *   ...51 -> refus 51 (provision insuffisante)
 *   ...55 -> refus 55 (PIN erroné)
 *   ...91 -> pas de réponse (déclenche une annulation automatique)
 */
public final class SimulatedHost implements HostClient {
    private final Random rnd = new Random();
    public int requestCount;

    @Override
    public IsoMessage exchange(IsoMessage req) throws IOException {
        requestCount++;
        // aller-retour sérialisé pour valider le packing
        req = IsoPacker.unpack(IsoPacker.pack(req));
        String mti = req.mti();
        IsoMessage r = new IsoMessage(String.format("%04d", Integer.parseInt(mti) + 10));
        for (int f : new int[]{2, 3, 4, 7, 11, 12, 13, 22, 41, 42, 49}) if (req.has(f)) r.set(f, req.get(f));
        r.set(37, String.format("%012d", Math.abs(rnd.nextLong()) % 1_000_000_000_000L));

        if (mti.equals("0400") || mti.equals("0500")) { r.set(39, "00"); return IsoPacker.unpack(IsoPacker.pack(r)); }

        long amount = Long.parseLong(req.get(4));
        int cents = (int) (amount % 100);
        String rc;
        if (cents == 91) throw new HostTimeoutException("Simulation : pas de réponse");
        else if (cents == 51) rc = "51";
        else if (cents == 55) rc = "55";
        else rc = "00";
        r.set(39, rc);
        if (rc.equals("00")) {
            r.set(38, String.format("%06d", rnd.nextInt(1_000_000)));
            r.set(55, "910A1122334455667788303000"); // 91 Issuer Authentication Data (démo)
        }
        return IsoPacker.unpack(IsoPacker.pack(r));
    }
}
