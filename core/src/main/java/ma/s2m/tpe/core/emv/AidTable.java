package ma.s2m.tpe.core.emv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Table des AID acceptés. En production elle est téléchargée depuis le TMS / l'hôte ;
 * les valeurs par défaut ci-dessous servent au développement.
 *
 * IMPORTANT PURE : l'AID PURE n'est pas universel. Chaque scheme domestique ou label privé
 * utilisant PURE dispose de son propre RID/AID. Remplacez PURE_AID_EXEMPLE par l'AID
 * communiqué par le scheme (avec ses TAC, limites et clés CA).
 */
public final class AidTable {

    /** AID fictif réservé à la démo. NE PAS utiliser en production. */
    public static final String PURE_AID_EXEMPLE = "F0000000000001";

    private final List<AidEntry> entries = new ArrayList<>();

    public static AidTable defaults() {
        AidTable t = new AidTable();
        // TAC et limites = valeurs de développement, à aligner sur les exigences acquéreur / scheme.
        t.add(new AidEntry("A0000000031010", CardBrand.VISA, "VISA CREDIT/DEBIT", true, "008C",
                "DC4000A800", "0010000000", "DC4004F800", 0, 200000, 50000, 0));
        t.add(new AidEntry("A0000000032010", CardBrand.VISA, "VISA ELECTRON", true, "008C",
                "DC4000A800", "0010000000", "DC4004F800", 0, 200000, 50000, 0));
        t.add(new AidEntry("A0000000041010", CardBrand.MASTERCARD, "MASTERCARD", true, "0002",
                "FE50BCA000", "0000000000", "FE50BCF800", 0, 200000, 50000, 0));
        t.add(new AidEntry("A0000000043060", CardBrand.MASTERCARD, "MAESTRO", true, "0002",
                "FE50BCA000", "0000000000", "FE50BCF800", 0, 200000, 50000, 0));
        t.add(new AidEntry(PURE_AID_EXEMPLE, CardBrand.PURE, "PURE (DEMO)", true, "0001",
                "FC50ACA000", "0000000000", "FC50ACF800", 0, 200000, 50000, 0));
        return t;
    }

    public void add(AidEntry e) { entries.add(e); }
    public void clear() { entries.clear(); }
    public List<AidEntry> all() { return Collections.unmodifiableList(entries); }

    /** Retrouve l'entrée correspondant à l'AID sélectionné (correspondance exacte puis partielle). */
    public AidEntry find(String selectedAid) {
        if (selectedAid == null) return null;
        String s = selectedAid.toUpperCase();
        for (AidEntry e : entries) if (e.aid.equals(s)) return e;
        for (AidEntry e : entries) if (e.partialMatch && s.startsWith(e.aid)) return e;
        return null;
    }

    public CardBrand brandOf(String selectedAid) {
        AidEntry e = find(selectedAid);
        if (e != null) return e.brand;
        if (selectedAid == null) return CardBrand.UNKNOWN;
        String s = selectedAid.toUpperCase();
        if (s.startsWith("A000000003")) return CardBrand.VISA;
        if (s.startsWith("A000000004")) return CardBrand.MASTERCARD;
        return CardBrand.UNKNOWN;
    }
}
