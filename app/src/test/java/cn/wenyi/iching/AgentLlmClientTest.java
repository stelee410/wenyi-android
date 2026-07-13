package cn.wenyi.iching;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AgentLlmClientTest {
    @Test public void quickContextContainsNoProfessionalPlateOrUseGod() {
        DivinationEngine.Reading reading=DivinationEngine.create("今年适合换工作吗","综合",new int[]{7,8,9,8,7,8},"test",DivinationEngine.MODE_QUICK);
        String context=AgentLlmClient.readingContext(reading,classic());
        assertTrue(context.contains("快速解卦（不排专业六爻盘）"));
        assertTrue(context.contains("禁止补算或补全排盘字段"));
        assertFalse(context.contains("结构化专业排盘 JSON"));
        assertFalse(context.contains("用户确认用神"));
        assertFalse(context.contains("六爻原始值"));
    }

    @Test public void professionalContextContainsPlateAndRecommendedUseGod() {
        DivinationEngine.Reading reading=DivinationEngine.create("今年适合换工作吗","综合",new int[]{7,8,9,8,7,8},"test");
        String context=AgentLlmClient.readingContext(reading,classic());
        assertTrue(context.contains("结构化专业排盘 JSON"));
        assertTrue(context.contains("用户确认用神：官鬼"));
        assertTrue(context.contains("六爻原始值"));
    }

    private static ClassicTextRepository.ClassicText classic() {
        ClassicTextRepository.ClassicText text=new ClassicTextRepository.ClassicText();
        text.judgment="测试卦辞";text.greatImage="测试大象";text.lineTexts[2]="测试动爻";return text;
    }
}
