package ma.s2m.tpe.core;

import java.util.List;
import java.util.Map;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.emv.AidTable;
import ma.s2m.tpe.core.emv.CardBrand;
import ma.s2m.tpe.core.emv.EntryMode;
import ma.s2m.tpe.core.emv.SimulatedEmvKernel;
import ma.s2m.tpe.core.host.SimulatedHost;
import ma.s2m.tpe.core.iso.IsoMessage;
import ma.s2m.tpe.core.iso.IsoPacker;
import ma.s2m.tpe.core.tlv.Tlv;
import ma.s2m.tpe.core.tlv.TlvParser;
import ma.s2m.tpe.core.txn.Journal;
import ma.s2m.tpe.core.txn.TransactionEngine;
import ma.s2m.tpe.core.txn.TransactionResult;
import ma.s2m.tpe.core.txn.TransactionType;
import ma.s2m.tpe.core.util.Hex;

/** Tests autonomes (sans JUnit) : java -cp out ma.s2m.tpe.core.CoreSelfTest */
public final class CoreSelfTest {
    static int passed, failed;

    static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "  OK   " : "  ECHEC ") + name);
    }

    public static void main(String[] a) {
        System.out.println("== TLV");
        byte[] tlv = Hex.decode("9F2608AABBCCDDEEFF00119F270180" + "5F2A020504");
        List<Tlv> l = TlvParser.parse(tlv);
        check("3 tags parsés", l.size() == 3);
        check("tag 9F26", l.get(0).tag == 0x9F26 && l.get(0).value.length == 8);
        check("round-trip", Hex.encode(TlvParser.encode(l)).equals(Hex.encode(tlv)));
        byte[] big = new byte[200];
        byte[] enc = TlvParser.encode(java.util.Collections.singletonList(new Tlv(0x70, big)));
        check("longueur 81xx", enc[1] == (byte) 0x81 && TlvParser.parse(enc).get(0).value.length == 200);

        System.out.println("== AID / marques");
        AidTable t = AidTable.defaults();
        check("Visa", t.brandOf("A0000000031010") == CardBrand.VISA);
        check("Visa sélection partielle", t.brandOf("A000000003101001") == CardBrand.VISA);
        check("Mastercard", t.brandOf("A0000000041010") == CardBrand.MASTERCARD);
        check("Maestro -> MC", t.brandOf("A0000000043060") == CardBrand.MASTERCARD);
        check("PURE (AID démo)", t.brandOf(AidTable.PURE_AID_EXEMPLE) == CardBrand.PURE);
        check("Inconnu", t.brandOf("A0000000651010") == CardBrand.UNKNOWN);

        System.out.println("== ISO 8583");
        IsoMessage m = new IsoMessage("0200").set(2, "4761739001010010").set(3, "000000").set(4, "1500")
                .set(11, "000001").set(41, "TID1").set(42, "MID").set(49, "504")
                .setBinary(55, Hex.decode("9F2701809F360200FF")).set(90, "0200000001" + "1220101010" + "0000000000000000000000");
        IsoMessage u = IsoPacker.unpack(IsoPacker.pack(m));
        check("MTI", u.mti().equals("0200"));
        check("DE4 complété à 12", u.get(4).equals("000000001500"));
        check("DE41 complété à 8", u.get(41).equals("TID1    "));
        check("DE55 binaire", u.get(55).equals("9F2701809F360200FF"));
        check("bitmap secondaire (DE90)", u.has(90));
        check("masquage PAN log", !m.toLogString().contains("4761739001010010"));

        System.out.println("== Transactions de bout en bout");
        TerminalConfig cfg = new TerminalConfig();
        SimulatedEmvKernel k = new SimulatedEmvKernel();
        SimulatedHost host = new SimulatedHost();
        Journal j = new Journal();
        TransactionEngine e = new TransactionEngine(cfg, k, host, j);
        TransactionEngine.UiListener ui = new TransactionEngine.UiListener() {
            public void onStatus(String s) { }
            public int onSelectApplication(String[] labels) { return 0; }
        };

        k.presentCard(SimulatedEmvKernel.visa(EntryMode.CHIP));
        TransactionResult r = e.run(TransactionType.PURCHASE, 15000, ui);
        check("Visa puce approuvée", r.approved && r.record.brand == CardBrand.VISA && r.record.authCode != null);
        check("ticket sans PAN complet", r.receipt.contains("476173******0010") && !r.receipt.contains("4761739001010010"));
        String stanVisa = r.record.stan;

        k.presentCard(SimulatedEmvKernel.mastercard(EntryMode.CONTACTLESS));
        r = e.run(TransactionType.PURCHASE, 2000, ui);
        check("MC sans contact approuvée", r.approved && r.record.brand == CardBrand.MASTERCARD
                && r.record.entryMode == EntryMode.CONTACTLESS);

        k.presentCard(SimulatedEmvKernel.pure(EntryMode.CHIP));
        r = e.run(TransactionType.PURCHASE, 3000, ui);
        check("PURE puce approuvée", r.approved && r.record.brand == CardBrand.PURE);

        k.presentCard(SimulatedEmvKernel.mastercard(EntryMode.CONTACTLESS));
        r = e.run(TransactionType.PURCHASE, 500000, ui);
        check("sans contact > plafond -> autre interface", !r.approved && r.record == null);

        k.presentCard(SimulatedEmvKernel.visa(EntryMode.CHIP));
        r = e.run(TransactionType.PURCHASE, 10051, ui);
        check("refus 51", !r.approved && "51".equals(r.record.responseCode));

        k.presentCard(SimulatedEmvKernel.visa(EntryMode.CHIP));
        int before = host.requestCount;
        r = e.run(TransactionType.PURCHASE, 10091, ui);
        check("timeout -> refus + annulation auto envoyée", !r.approved && j.pendingReversal() == null
                && host.requestCount == before + 2);

        k.presentCard(new SimulatedEmvKernel.TestCard(CardBrand.VISA, EntryMode.CHIP, "A0000000031010",
                "4761739001010010", "2812", "VISA", true));
        before = host.requestCount;
        r = e.run(TransactionType.PURCHASE, 4000, ui);
        check("refus carte après accord -> annulation", !r.approved && host.requestCount == before + 2);

        r = e.voidTransaction(stanVisa, ui);
        check("annulation commerçant", r.approved && j.findByStan(stanVisa).voided);
        r = e.voidTransaction(stanVisa, ui);
        check("double annulation refusée", !r.approved);

        k.presentCard(SimulatedEmvKernel.visa(EntryMode.CHIP));
        r = e.run(TransactionType.REFUND, 1000, ui);
        check("remboursement", r.approved && r.record.type == TransactionType.REFUND);

        long[] tot = j.batchTotals();
        check("totaux lot (2 achats 5000, 1 remb 1000)", tot[0] == 2 && tot[1] == 5000 && tot[2] == 1 && tot[3] == 1000);

        System.out.println("\nTicket exemple :\n" + r.receipt);
        System.out.println(passed + " réussis, " + failed + " échoués");
        if (failed > 0) System.exit(1);
    }
}
