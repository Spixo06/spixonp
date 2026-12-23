package ma.s2m.tpe.core.iso;

import java.util.Map;
import java.util.TreeMap;
import ma.s2m.tpe.core.util.Hex;

/** Message ISO 8583 : MTI + champs. Les champs binaires sont stockés en hex. */
public final class IsoMessage {
    private String mti;
    private final TreeMap<Integer, String> fields = new TreeMap<>();

    public IsoMessage(String mti) { this.mti = mti; }

    public String mti() { return mti; }
    public void setMti(String mti) { this.mti = mti; }

    public IsoMessage set(int field, String value) {
        if (value != null) fields.put(field, value); else fields.remove(field);
        return this;
    }
    public IsoMessage setBinary(int field, byte[] value) {
        return set(field, value == null ? null : Hex.encode(value));
    }
    public String get(int field) { return fields.get(field); }
    public byte[] getBinary(int field) { String v = fields.get(field); return v == null ? null : Hex.decode(v); }
    public boolean has(int field) { return fields.containsKey(field); }
    public Map<Integer, String> fields() { return fields; }

    /** Trace lisible, avec masquage PAN/piste 2/PIN (jamais de données sensibles dans les logs). */
    public String toLogString() {
        StringBuilder sb = new StringBuilder("MTI=").append(mti);
        for (Map.Entry<Integer, String> e : fields.entrySet()) {
            String v = e.getValue();
            switch (e.getKey()) {
                case 2: v = mask(v); break;
                case 35: v = "****"; break;
                case 52: v = "****"; break;
                case 55: v = "<" + v.length() / 2 + " octets>"; break;
                default: break;
            }
            sb.append(" | ").append(e.getKey()).append('=').append(v);
        }
        return sb.toString();
    }

    public static String mask(String pan) {
        if (pan == null || pan.length() < 10) return "****";
        return pan.substring(0, 6) + "******".substring(0, Math.max(0, pan.length() - 10)) + pan.substring(pan.length() - 4);
    }
}
