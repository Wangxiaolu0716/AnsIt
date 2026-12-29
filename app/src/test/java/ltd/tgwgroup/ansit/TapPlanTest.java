package ltd.tgwgroup.ansit;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class TapPlanTest {
    @Test public void parsesRatiosPercentagesAndMultipleSelections() {
        String answer = "1.B  2.AC  3.对\nTAP 1 B 0.42 0.57\ntap 2 A 42 65\nTAP 2 C 0,44 0,65\nTAP 3 对 0.5 0.6";
        List<TapPlan.Tap> taps = TapPlan.parse(answer);
        assertEquals(4, taps.size());
        assertEquals(1, taps.get(0).number()); assertEquals("B", taps.get(0).choice());
        assertEquals(.42f, taps.get(0).x(), .001f); assertEquals(.42f, taps.get(1).x(), .001f);
        assertEquals(.65f, taps.get(1).y(), .001f); assertEquals(.44f, taps.get(2).x(), .001f);
        assertEquals(.65f, taps.get(2).y(), .001f); assertEquals("对", taps.get(3).choice());
        assertEquals("1.B  2.AC  3.对", TapPlan.strip(answer));
    }
    @Test public void dropsMalformedMixedOrOutOfRangeLinesAndCapsThePlan() {
        assertEquals(0, TapPlan.parse("TAP 1 B 1.5 0.5\nTAP 1 B 0.5\nTAP x B 0.5 0.5\nTAP 1 B 0.2\nTAP 1 B 0.5 120").size());
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 50; i++) many.append("TAP ").append(i).append(" A 0.5 0.5\n");
        assertEquals(TapPlan.MAX_TAPS, TapPlan.parse(many.toString()).size());
    }
    @Test public void stripKeepsReadableLinesAndDropsTapLines() {
        assertEquals("答案一\n\n说明", TapPlan.strip("答案一\nTAP 1 A 0.1 0.9\n\n说明\nTAP 2 B 0.3 0.4"));
        assertEquals("", TapPlan.strip("TAP 1 A 0.1 0.9"));
    }
}
