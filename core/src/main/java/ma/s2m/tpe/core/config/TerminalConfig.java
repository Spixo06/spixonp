package ma.s2m.tpe.core.config;

/** Paramètres terminal (en production : chargés depuis le TMS Newland / l'hôte). */
public final class TerminalConfig {
    public String terminalId = "S2MTPE01";        // DE41
    public String merchantId = "000000000123456"; // DE42
    public String merchantName = "COMMERCANT DEMO";
    public String merchantCity = "CASABLANCA";
    public String currencyCode = "504";           // MAD
    public String currencySymbol = "MAD";
    public String countryCode = "504";
    public String nii = "001";                    // DE24
    public boolean contactEnabled = true;
    public boolean contactlessEnabled = true;
    public boolean magstripeEnabled = true;

    public String hostAddress = "10.0.0.10";
    public int hostPort = 5000;
    public boolean hostTls = true;
    public int connectTimeoutMs = 10_000;
    public int responseTimeoutMs = 30_000;
    public String tpdu = "6000010000";
}
