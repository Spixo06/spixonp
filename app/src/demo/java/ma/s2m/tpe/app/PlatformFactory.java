package ma.s2m.tpe.app;

import android.content.Context;
import android.util.Log;
import java.util.Arrays;
import java.util.List;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.emv.EmvKernel;
import ma.s2m.tpe.core.emv.EntryMode;
import ma.s2m.tpe.core.emv.SimulatedEmvKernel;
import ma.s2m.tpe.core.host.HostClient;
import ma.s2m.tpe.core.host.SimulatedHost;

/** Flavor demo : tout est simulé, l'APK tourne sur n'importe quel smartphone Android. */
public final class PlatformFactory {
    private PlatformFactory() {}

    public static Platform create() {
        return new Platform() {
            private final SimulatedEmvKernel kernel = new SimulatedEmvKernel();
            private final SimulatedEmvKernel.TestCard[] cards = {
                    SimulatedEmvKernel.visa(EntryMode.CHIP), SimulatedEmvKernel.visa(EntryMode.CONTACTLESS),
                    SimulatedEmvKernel.mastercard(EntryMode.CHIP), SimulatedEmvKernel.mastercard(EntryMode.CONTACTLESS),
                    SimulatedEmvKernel.pure(EntryMode.CHIP), SimulatedEmvKernel.pure(EntryMode.CONTACTLESS)};

            @Override public String name() { return "DEMO"; }
            @Override public void init(Context ctx) { }
            @Override public EmvKernel kernel() { return kernel; }
            @Override public HostClient host(TerminalConfig cfg) { return new SimulatedHost(); }
            @Override public ReceiptPrinter printer() {
                return receipt -> { Log.i("TPE-TICKET", "\n" + receipt); return true; };
            }
            @Override public List<String> testCards() {
                return Arrays.asList("VISA puce", "VISA sans contact", "MASTERCARD puce",
                        "MASTERCARD sans contact", "PURE puce", "PURE sans contact");
            }
            @Override public void selectTestCard(int i) { kernel.presentCard(cards[i]); }
        };
    }
}
