package cn.wenyi.iching;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class AgentResponseFormatterTest {
    @Test public void keepsPlainTextUnchanged() {
        assertEquals("稳中求进。", AgentResponseFormatter.text("稳中求进。"));
    }

    @Test public void formatsNestedObjectWithoutJsonPunctuation() throws Exception {
        JSONObject value = new JSONObject()
                .put("facts", new JSONObject().put("宫位", "乾宫").put("世爻", "三爻"))
                .put("conclusion", "宜先验证再推进");
        String formatted = AgentResponseFormatter.text(value);
        assertTrue(formatted.contains("排盘事实"));
        assertTrue(formatted.contains("宫位：乾宫"));
        assertTrue(formatted.contains("结论：宜先验证再推进"));
        assertFalse(formatted.contains("{\""));
    }

    @Test public void formatsArraysAsBullets() throws Exception {
        String formatted = AgentResponseFormatter.text(new JSONArray().put("先明确职责").put("再小步推进"));
        assertEquals("• 先明确职责\n• 再小步推进", formatted);
    }

    @Test public void parsesStringifiedJsonValue() {
        String formatted = AgentResponseFormatter.text("{\"basis\":\"世爻发动\",\"suggestion\":\"保留余地\"}");
        assertTrue(formatted.contains("依据：世爻发动"));
        assertTrue(formatted.contains("建议：保留余地"));
        assertFalse(formatted.contains("\"basis\""));
    }

    @Test public void localizesProfessionalKeysAndBooleans() throws Exception {
        String formatted = AgentResponseFormatter.text(new JSONObject()
                .put("calendar", new JSONObject().put("year_ganzhi", "丙午").put("xun_kong", "午未"))
                .put("use_god_line", new JSONObject().put("six_relative", "父母").put("moving", true).put("strength_score", 5)));
        assertTrue(formatted.contains("历法"));
        assertTrue(formatted.contains("年柱：丙午"));
        assertTrue(formatted.contains("旬空：午未"));
        assertTrue(formatted.contains("用神爻"));
        assertTrue(formatted.contains("六亲：父母"));
        assertTrue(formatted.contains("是否发动：是"));
        assertTrue(formatted.contains("旺衰分：5"));
        assertFalse(formatted.contains("year ganzhi"));
    }
}
