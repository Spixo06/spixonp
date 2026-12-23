package ma.s2m.tpe.core.tlv;

import ma.s2m.tpe.core.util.Hex;

/** Élément BER-TLV (tag EMV). */
public final class Tlv {
    public final int tag;
    public final byte[] value;

    public Tlv(int tag, byte[] value) {
        this.tag = tag;
        this.value = value;
    }

    public static Tlv of(String tagHex, String valueHex) {
        return new Tlv(Integer.parseInt(tagHex, 16), Hex.decode(valueHex));
    }

    public String tagHex() { return Integer.toHexString(tag).toUpperCase(); }

    @Override public String toString() { return tagHex() + "=" + Hex.encode(value); }
}
