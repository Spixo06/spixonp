package ma.s2m.tpe.app;

import android.content.Context;
import java.util.Collections;
import java.util.List;
import ma.s2m.tpe.app.newland.NewlandEmvKernel;
import ma.s2m.tpe.app.newland.NewlandPrinter;
import ma.s2m.tpe.app.newland.NewlandSdkBridge;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.emv.EmvKernel;
import ma.s2m.tpe.core.host.HostClient;
import ma.s2m.tpe.core.host.TcpHostClient;

/** Flavor newland : matériel Newland réel + hôte TCP/TLS (SPX). */
public final class PlatformFactory {
    private PlatformFactory() {}

    public static Platform create() {
        final NewlandSdkBridge bridge = new NewlandSdkBridge();
        final NewlandEmvKernel kernel = new NewlandEmvKernel(bridge);
        final NewlandPrinter printer = new NewlandPrinter();
        return new Platform() {
            @Override public String name() { return "NEWLAND"; }
            @Override public void init(Context ctx) { bridge.open(ctx); }
            @Override public EmvKernel kernel() { return kernel; }
            @Override public HostClient host(TerminalConfig c) {
                return new TcpHostClient(c.hostAddress, c.hostPort, c.hostTls, c.connectTimeoutMs, c.responseTimeoutMs, c.tpdu);
            }
            @Override public ReceiptPrinter printer() { return printer; }
            @Override public List<String> testCards() { return Collections.emptyList(); }
            @Override public void selectTestCard(int i) { }
        };
    }
}
