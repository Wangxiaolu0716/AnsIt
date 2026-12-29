package ltd.tgwgroup.ansit;

import java.io.File;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class LastAnswerTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test public void roundTripsAndReplacesThePreviousAnswer() {
        File file = new File(temporary.getRoot(), LastAnswer.FILE_NAME);
        assertEquals("", LastAnswer.read(file));
        LastAnswer.write(file, "  第一题 B\n第二题 略  ");
        assertEquals("第一题 B\n第二题 略", LastAnswer.read(file));
        LastAnswer.write(file, "仅一题");
        assertEquals("仅一题", LastAnswer.read(file));
    }

    @Test public void truncationStaysBoundedAndNeverSplitsUtf8Characters() {
        File file = new File(temporary.getRoot(), LastAnswer.FILE_NAME);
        LastAnswer.write(file, "答".repeat(LastAnswer.MAX_BYTES));
        String saved = LastAnswer.read(file);
        assertTrue(saved.length() > 0);
        assertTrue(saved.length() <= LastAnswer.MAX_BYTES / 3);
        assertEquals(-1, saved.indexOf('\uFFFD'));
        assertTrue(file.length() <= LastAnswer.MAX_BYTES);
    }
}
