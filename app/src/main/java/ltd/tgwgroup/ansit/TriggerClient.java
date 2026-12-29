package ltd.tgwgroup.ansit;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Used only on the worker, never the SystemUI touch thread. */
final class TriggerClient {
    static TriggerProtocol.Ready prepare() { return TriggerProtocol.parseReady(request(TriggerProtocol.PREPARE)); }
    static boolean confirm(String instance) {
        return TriggerProtocol.validInstance(instance)
            && TriggerProtocol.confirmed(instance).equals(request("TRIGGER_CHECK " + instance));
    }
    static void toggle(String instance) {
        if (TriggerProtocol.validInstance(instance)) request("TOGGLE " + instance);
    }
    static void next(String instance, long modeToken, boolean doubleTap) {
        if (!TriggerProtocol.validInstance(instance) || modeToken <= 0) return;
        request(TriggerProtocol.next(instance, modeToken, doubleTap));
    }
    /** Returns the answer text, "" when the service has none, or null when unavailable. */
    static String copyAnswer(String instance) {
        if (!TriggerProtocol.validInstance(instance)) return null;
        String reply = request(TriggerProtocol.copyCommand(instance), 1500);
        if (reply == null) return null;
        if (TriggerProtocol.ANSWER_EMPTY.equals(reply)) return "";
        if (!reply.startsWith(TriggerProtocol.ANSWER + " ")) return null;
        try {
            byte[] bytes = android.util.Base64.decode(reply.substring(TriggerProtocol.ANSWER.length() + 1),
                android.util.Base64.NO_WRAP);
            if (bytes.length == 0 || bytes.length > 96 * 1024) return "";
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception invalid) { return null; }
    }
    private static String request(String command) { return request(command, 300); }
    private static String request(String command, int timeoutMillis) {
        try (LocalSocket socket = new LocalSocket()) {
            socket.connect(new LocalSocketAddress(ServiceProtocol.CONTROL_SOCKET, LocalSocketAddress.Namespace.ABSTRACT));
            if (socket.getPeerCredentials().getUid() != 0) return null;
            socket.setSoTimeout(timeoutMillis);
            socket.getOutputStream().write((command + "\n").getBytes(StandardCharsets.UTF_8));
            return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)).readLine();
        } catch (Exception unavailable) { return null; } // Stopped service is routine, not a log-worthy failure.
    }
    private TriggerClient() { }
}
