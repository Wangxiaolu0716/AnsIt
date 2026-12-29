package ltd.tgwgroup.ansit;

import android.system.Os;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Text of the most recent successful answer, shared between the root service and the app. */
final class LastAnswer {
    static final String FILE_NAME = "last-answer.txt";
    static final int MAX_BYTES = 64 * 1024;

    static String read(File file) {
        try {
            if (!file.isFile()) return "";
            byte[] bytes;
            try (FileInputStream input = new FileInputStream(file)) { bytes = StreamCompat.readNBytes(input, MAX_BYTES + 1); }
            return new String(bytes, 0, Math.min(bytes.length, MAX_BYTES), StandardCharsets.UTF_8).trim();
        } catch (Exception unavailable) { return ""; }
    }

    static void write(File file, String text) {
        try {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            int length = Math.min(bytes.length, MAX_BYTES);
            if (length < bytes.length) {
                int leadIndex = length - 1;
                while (leadIndex >= 0 && (bytes[leadIndex] & 0xC0) == 0x80) leadIndex--;
                if (leadIndex < 0) length = 0;
                else {
                    int lead = bytes[leadIndex] & 0xFF;
                    int expected = lead < 0x80 ? 1 : (lead & 0xE0) == 0xC0 ? 2
                        : (lead & 0xF0) == 0xE0 ? 3 : (lead & 0xF8) == 0xF0 ? 4 : 1;
                    if (leadIndex + expected > length) length = leadIndex;
                }
            }
            File staging = new File(file.getParentFile(), file.getName() + ".new");
            try (FileOutputStream out = new FileOutputStream(staging)) { out.write(bytes, 0, length); }
            try { Os.chmod(staging.getPath(), 0644); } catch (Exception ignored) { }
            if (!staging.renameTo(file)) {
                staging.delete();
                try (FileOutputStream out = new FileOutputStream(file)) { out.write(bytes, 0, length); }
                try { Os.chmod(file.getPath(), 0644); } catch (Exception ignored) { }
            }
        } catch (IOException unavailable) { }
    }
    private LastAnswer() { }
}
