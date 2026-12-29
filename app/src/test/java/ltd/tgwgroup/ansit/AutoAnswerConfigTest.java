package ltd.tgwgroup.ansit;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class AutoAnswerConfigTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test public void aloneClickingIsAllowedAndAdvanceNeedsClicking() {
        AutoAnswerConfig config = new AutoAnswerConfig(true, true);
        assertTrue(config.clickOptions);
        assertTrue(config.advance);
        assertFalse(new AutoAnswerConfig(false, true).advance);
        assertFalse(AutoAnswerConfig.disabled().clickOptions);
    }

    @Test public void missingFileDefaultsOffAndSavedValuesRoundTrip() throws Exception {
        assertFalse(AutoAnswerConfig.read(temporary.getRoot().toPath().resolve("missing").toFile()).clickOptions);
        var file = temporary.newFile();
        AutoAnswerConfig config = new AutoAnswerConfig(true, true);
        Files.write(file.toPath(), config.json().toString().getBytes(StandardCharsets.UTF_8));
        AutoAnswerConfig read = AutoAnswerConfig.read(file);
        assertTrue(read.clickOptions);
        assertTrue(read.advance);
    }
}
