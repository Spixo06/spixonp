package ma.s2m.tpe.core.tlv;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Encodage / décodage BER-TLV (EMV Book 3, Annexe B). */
public final class TlvParser {
    private TlvParser() {}

    public static List<Tlv> parse(byte[] data) {
        List<Tlv> out = new ArrayList<>();
        int i = 0;
        while (i < data.length) {
            if (data[i] == 0x00 || data[i] == (byte) 0xFF) { i++; continue; } // padding
            int tag = data[i] & 0xFF;
            i++;
            if ((tag & 0x1F) == 0x1F) { // tag multi-octets
                do {
                    tag = (tag << 8) | (data[i] & 0xFF);
                } while ((data[i++] & 0x80) == 0x80);
            }
            int len = data[i] & 0xFF;
            i++;
            if (len > 0x80) {
                int n = len & 0x7F;
                len = 0;
                for (int k = 0; k < n; k++) len = (len << 8) | (data[i++] & 0xFF);
            }
            if (i + len > data.length) throw new IllegalArgumentException("TLV tronqué, tag " + Integer.toHexString(tag));
            byte[] v = new byte[len];
            System.arraycopy(data, i, v, 0, len);
            i += len;
            out.add(new Tlv(tag, v));
        }
        return out;
    }

    public static Map<Integer, byte[]> parseToMap(byte[] data) {
        Map<Integer, byte[]> m = new LinkedHashMap<>();
        for (Tlv t : parse(data)) m.put(t.tag, t.value);
        return m;
    }

    public static byte[] encode(List<Tlv> items) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        for (Tlv t : items) {
            writeTag(bos, t.tag);
            writeLength(bos, t.value.length);
            bos.write(t.value, 0, t.value.length);
        }
        return bos.toByteArray();
    }

    private static void writeTag(ByteArrayOutputStream bos, int tag) {
        if (tag > 0xFFFFFF) bos.write((tag >> 24) & 0xFF);
        if (tag > 0xFFFF) bos.write((tag >> 16) & 0xFF);
        if (tag > 0xFF) bos.write((tag >> 8) & 0xFF);
        bos.write(tag & 0xFF);
    }

    private static void writeLength(ByteArrayOutputStream bos, int len) {
        if (len < 0x80) {
            bos.write(len);
        } else if (len <= 0xFF) {
            bos.write(0x81); bos.write(len);
        } else {
            bos.write(0x82); bos.write((len >> 8) & 0xFF); bos.write(len & 0xFF);
        }
    }
}
