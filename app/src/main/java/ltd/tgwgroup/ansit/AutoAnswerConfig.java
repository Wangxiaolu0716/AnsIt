package ltd.tgwgroup.ansit;

import java.io.File;
import org.json.JSONObject;

/** Opt-in automatic clicking of objective answers; off by default. */
final class AutoAnswerConfig {
    static final String FILE_NAME = "auto-answer.json";
    final boolean clickOptions;

    AutoAnswerConfig(boolean clickOptions) { this.clickOptions = clickOptions; }
    static AutoAnswerConfig disabled() { return new AutoAnswerConfig(false); }
    static AutoAnswerConfig read(File file) throws Exception {
        if (!file.isFile()) return disabled();
        JSONObject json = PrivateSettings.read(file, 1024);
        // Older builds stored an "advance" flag for the removed auto-next; it is ignored now.
        return new AutoAnswerConfig(json.optBoolean("clickOptions", false));
    }
    JSONObject json() throws Exception { return new JSONObject().put("clickOptions", clickOptions); }
}
