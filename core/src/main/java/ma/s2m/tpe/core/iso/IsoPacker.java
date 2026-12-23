package ma.s2m.tpe.core.iso;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import ma.s2m.tpe.core.util.Hex;

/** Sérialisation ISO 8583 (MTI ASCII, bitmap binaire, champs ASCII, binaires bruts). */
public final class IsoPacker {
    private IsoPacker() {}

    public static byte[] pack(IsoMessage m) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, m.mti().getBytes(StandardCharsets.US_ASCII));
        boolean secondary = false;
        for (int f : m.fields().keySet()) if (f > 64) secondary = true;
        byte[] bitmap = new byte[secondary ? 16 : 8];
        if (secondary) bitmap[0] |= (byte) 0x80;
        for (int f : m.fields().keySet()) bitmap[(f - 1) / 8] |= (byte) (0x80 >> ((f - 1) % 8));
        write(out, bitmap);

        for (Map.Entry<Integer, String> e : m.fields().entrySet()) {
            IsoField def = IsoSpec.get(e.getKey());
            byte[] data;
            if (def.type == IsoField.Type.B) {
                data = Hex.decode(e.getValue());
            } else {
                String v = e.getValue();
                if (def.len == IsoField.Len.FIXED) v = pad(v, def);
                data = v.getBytes(StandardCharsets.US_ASCII);
            }
            if (data.length > def.max) throw new IllegalArgumentException("Champ " + def.number + " trop long");
            if (def.len == IsoField.Len.LLVAR) write(out, String.format("%02d", data.length).getBytes(StandardCharsets.US_ASCII));
            if (def.len == IsoField.Len.LLLVAR) write(out, String.format("%03d", data.length).getBytes(StandardCharsets.US_ASCII));
            write(out, data);
        }
        return out.toByteArray();
    }

    public static IsoMessage unpack(byte[] b) {
        int p = 0;
        IsoMessage m = new IsoMessage(new String(b, 0, 4, StandardCharsets.US_ASCII));
        p += 4;
        boolean secondary = (b[p] & 0x80) != 0;
        int bmLen = secondary ? 16 : 8;
        byte[] bitmap = new byte[bmLen];
        System.arraycopy(b, p, bitmap, 0, bmLen);
        p += bmLen;
        for (int f = 2; f <= bmLen * 8; f++) {
            if ((bitmap[(f - 1) / 8] & (0x80 >> ((f - 1) % 8))) == 0) continue;
            IsoField def = IsoSpec.get(f);
            int len;
            if (def.len == IsoField.Len.FIXED) {
                len = def.max;
            } else {
                int n = def.len == IsoField.Len.LLVAR ? 2 : 3;
                len = Integer.parseInt(new String(b, p, n, StandardCharsets.US_ASCII));
                p += n;
            }
            byte[] v = new byte[len];
            System.arraycopy(b, p, v, 0, len);
            p += len;
            if (def.type == IsoField.Type.B) m.setBinary(f, v);
            else m.set(f, new String(v, StandardCharsets.US_ASCII));
        }
        return m;
    }

    private static String pad(String v, IsoField def) {
        if (v.length() > def.max) throw new IllegalArgumentException("Champ " + def.number + " trop long");
        StringBuilder sb = new StringBuilder();
        if (def.type == IsoField.Type.N) {
            for (int i = v.length(); i < def.max; i++) sb.append('0');
            return sb.append(v).toString();
        }
        sb.append(v);
        while (sb.length() < def.max) sb.append(' ');
        return sb.toString();
    }

    private static void write(ByteArrayOutputStream o, byte[] d) { o.write(d, 0, d.length); }
}
