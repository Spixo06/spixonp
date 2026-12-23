package ma.s2m.tpe.app;

import android.app.Application;
import ma.s2m.tpe.core.config.TerminalConfig;
import ma.s2m.tpe.core.emv.AidTable;
import ma.s2m.tpe.core.txn.Journal;
import ma.s2m.tpe.core.txn.TransactionEngine;

public final class TpeApp extends Application {
    private static TpeApp instance;
    private Platform platform;
    private TerminalConfig config;
    private TransactionEngine engine;

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        config = new TerminalConfig(); // TODO : charger depuis le TMS / téléparamétrage
        platform = PlatformFactory.create();
        platform.init(this);
        platform.kernel().loadParameters(AidTable.defaults()); // TODO : table AID + clés CA depuis le TMS
        // TODO : remplacer Journal par une implémentation persistante (Room/SQLite)
        engine = new TransactionEngine(config, platform.kernel(), platform.host(config), new Journal());
    }

    public static TpeApp get() { return instance; }
    public Platform platform() { return platform; }
    public TerminalConfig config() { return config; }
    public TransactionEngine engine() { return engine; }
}
