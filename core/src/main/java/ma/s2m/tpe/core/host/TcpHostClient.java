package ma.s2m.tpe.core.host;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import javax.net.ssl.SSLSocketFactory;
import ma.s2m.tpe.core.iso.IsoMessage;
import ma.s2m.tpe.core.iso.IsoPacker;
import ma.s2m.tpe.core.util.Hex;

/**
 * Client TCP/TLS : en-tête longueur 2 octets binaire + TPDU optionnel + message ISO.
 * Une connexion par transaction (mode le plus courant sur TPE GPRS/4G/Wi-Fi).
 */
public final class TcpHostClient implements HostClient {
    private final String host; private final int port; private final boolean tls;
    private final int connectTimeoutMs, readTimeoutMs; private final byte[] tpdu;

    public TcpHostClient(String host, int port, boolean tls, int connectTimeoutMs, int readTimeoutMs, String tpduHex) {
        this.host = host; this.port = port; this.tls = tls;
        this.connectTimeoutMs = connectTimeoutMs; this.readTimeoutMs = readTimeoutMs;
        this.tpdu = tpduHex == null || tpduHex.isEmpty() ? new byte[0] : Hex.decode(tpduHex);
    }

    @Override
    public IsoMessage exchange(IsoMessage request) throws IOException {
        byte[] body = IsoPacker.pack(request);
        int len = tpdu.length + body.length;
        Socket s = tls ? SSLSocketFactory.getDefault().createSocket() : new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), connectTimeoutMs);
            s.setSoTimeout(readTimeoutMs);
            OutputStream os = s.getOutputStream();
            os.write(new byte[]{(byte) (len >> 8), (byte) len});
            os.write(tpdu);
            os.write(body);
            os.flush();

            DataInputStream in = new DataInputStream(s.getInputStream());
            int rlen = in.readUnsignedShort();
            byte[] resp = new byte[rlen];
            in.readFully(resp);
            byte[] iso = new byte[rlen - tpdu.length];
            System.arraycopy(resp, tpdu.length, iso, 0, iso.length);
            return IsoPacker.unpack(iso);
        } catch (SocketTimeoutException e) {
            throw new HostTimeoutException("Pas de réponse de l'hôte");
        } finally {
            try { s.close(); } catch (IOException ignored) { }
        }
    }
}
