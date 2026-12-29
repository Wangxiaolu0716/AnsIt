package ltd.tgwgroup.ansit;

import java.io.File;
import org.json.JSONObject;

/** Opt-in automatic clicking of objective answers; both switches default to off. */
final class AutoAnswerConfig {
    static final String FILE_NAME = "auto-answer.json";
    final boolean clickOptions, advance;

    AutoAnswerConfig(boolean clickOptions, boolean advance) {
        this.clickOptions = clickOptions;
        this.advance = clickOptions && advance;
    }
    static AutoAnswerConfig disabled() { return new AutoAnswerConfig(false, false); }
    static AutoAnswerConfig read(File file) throws Exception {
        if (!file.isFile()) return disabled();
        JSONObject json = PrivateSettings.read(file, 1024);
        return new AutoAnswerConfig(json.optBoolean("clickOptions", false), json.optBoolean("advance", false));
    }
    JSONObject json() throws Exception {
        return new JSONObject().put("clickOptions", clickOptions).put("advance", advance);
    }
}
