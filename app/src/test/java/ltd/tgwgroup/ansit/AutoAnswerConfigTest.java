package ltd.tgwgroup.ansit;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class AutoAnswerConfigTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test public void defaultsOffAndRoundTrips() throws Exception {
        assertFalse(AutoAnswerConfig.read(temporary.getRoot().toPath().resolve("missing").toFile()).clickOptions);
        var file = temporary.newFile();
        Files.write(file.toPath(), new AutoAnswerConfig(true).json().toString().getBytes(StandardCharsets.UTF_8));
        assertTrue(AutoAnswerConfig.read(file).clickOptions);
        assertFalse(AutoAnswerConfig.disabled().clickOptions);
    }

    @Test public void legacyAdvanceFieldIsIgnoredAfterRemoval() throws Exception {
        var file = temporary.newFile();
        Files.write(file.toPath(), "{\"clickOptions\":true,\"advance\":true}".getBytes(StandardCharsets.UTF_8));
        AutoAnswerConfig read = AutoAnswerConfig.read(file);
        assertTrue(read.clickOptions);
        assertFalse(read.json().has("advance"));
    }
}
