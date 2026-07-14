package cn.wenyi.iching;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ExternalInterpretationPromptTest {
    @Test public void professionalPromptContainsClassicsMovingLinesAndPlateFacts() {
        DivinationEngine.Reading reading=DivinationEngine.create("今年适合换工作吗","综合",new int[]{6,7,8,9,7,8},"量子测试");
        ClassicTextRepository.ClassicText original=classic("本卦卦辞","本卦大象");
        ClassicTextRepository.ClassicText changed=classic("变卦卦辞","变卦大象");
        original.lineTexts[0]="初爻测试爻辞";original.smallImages[0]="初爻测试小象";

        String prompt=ExternalInterpretationPrompt.build(reading,original,changed);

        assertTrue(prompt.contains("【问心 · 六爻解卦提示词】"));
        assertTrue(prompt.contains("初爻〔老阴 · 动〕：初爻测试爻辞"));
        assertTrue(prompt.contains("《象》曰：初爻测试小象"));
        assertTrue(prompt.contains("【专业排盘事实】"));
        assertTrue(prompt.contains("本次用神：官鬼"));
        assertTrue(prompt.contains("不要重新起卦"));
    }

    @Test public void quickPromptStatesBoundaryAndDoesNotInventPlate() {
        DivinationEngine.Reading reading=DivinationEngine.create("这件事如何","综合",new int[]{7,8,7,8,7,8},"硬件测试",DivinationEngine.MODE_QUICK);
        String prompt=ExternalInterpretationPrompt.build(reading,classic("卦辞","大象"),null);

        assertTrue(prompt.contains("快速解卦（未排纳甲盘）"));
        assertTrue(prompt.contains("无变卦（无动爻）"));
        assertTrue(prompt.contains("本次未生成纳甲、六亲、六神"));
        assertFalse(prompt.contains("【专业排盘事实】"));
    }

    private static ClassicTextRepository.ClassicText classic(String judgment,String image) {
        ClassicTextRepository.ClassicText text=new ClassicTextRepository.ClassicText();
        text.judgment=judgment;text.greatImage=image;
        for(int i=0;i<6;i++)text.lineTexts[i]="第"+(i+1)+"爻辞";
        return text;
    }
}
