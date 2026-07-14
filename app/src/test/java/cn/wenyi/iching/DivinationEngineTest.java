package cn.wenyi.iching;

import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class DivinationEngineTest {
    @Test public void allSixtyFourBinaryCodesResolveExactlyOnce() {
        Set<Integer> numbers = new HashSet<>();
        for (int mask=0; mask<64; mask++) {
            int[] lines=new int[6];
            for(int i=0;i<6;i++) lines[i]=(mask&(1<<i))==0?8:7;
            DivinationEngine.Reading reading=DivinationEngine.create("test","其他",lines,"test");
            assertTrue("missing mask "+mask,reading.original.number>0);
            numbers.add(reading.original.number);
        }
        assertEquals(64,numbers.size());
    }

    @Test public void oldYinChangesToYangAndOldYangChangesToYin() {
        DivinationEngine.Reading reading=DivinationEngine.create("test","事业",new int[]{6,9,7,8,7,8},"test");
        assertEquals('0',reading.original.code.charAt(0));
        assertEquals('1',reading.changed.code.charAt(0));
        assertEquals('1',reading.original.code.charAt(1));
        assertEquals('0',reading.changed.code.charAt(1));
    }

    @Test public void staticLinesKeepTheSameHexagram() {
        DivinationEngine.Reading reading=DivinationEngine.create("test","其他",new int[]{7,8,7,8,7,8},"test");
        assertEquals(reading.original.code,reading.changed.code);
        assertEquals("无动爻",DivinationEngine.movingText(reading));
    }

    @Test(expected=IllegalArgumentException.class)
    public void invalidManualLineIsRejected() {
        DivinationEngine.create("test","其他",new int[]{6,7,8,9,5,7},"test");
    }

    @Test public void eighteenExternalRandomBytesMapToSixCoinLines() {
        int[] bytes={0,0,0, 1,0,0, 1,1,0, 1,1,1, 2,3,4, 5,6,7};
        DivinationEngine.Reading reading=DivinationEngine.createFromRandomBytes("test","综合",bytes,"量子测试");
        assertArrayEquals(new int[]{6,7,8,9,7,8},reading.lines);
        assertEquals("量子测试",reading.source);
    }

    @Test public void quickModeDoesNotBuildProfessionalPlateAndSurvivesHistoryRoundTrip() throws Exception {
        DivinationEngine.Reading reading=DivinationEngine.create("今年是否适合换工作","综合",new int[]{7,8,7,8,7,8},"test",DivinationEngine.MODE_QUICK);
        assertFalse(reading.isProfessional());
        assertNull(reading.plate);
        assertEquals("",reading.selectedUseGod);
        assertEquals(DivinationEngine.QUICK_RULE_VERSION,reading.ruleVersion);
        DivinationEngine.Reading restored=DivinationEngine.Reading.fromJson(reading.toJson());
        assertFalse(restored.isProfessional());
        assertNull(restored.plate);
    }

    @Test public void historyWithoutModeRemainsProfessionalForBackwardCompatibility() throws Exception {
        DivinationEngine.Reading reading=DivinationEngine.create("旧记录","综合",new int[]{7,8,7,8,7,8},"test");
        org.json.JSONObject legacy=reading.toJson();
        legacy.remove("interpretationMode");
        DivinationEngine.Reading restored=DivinationEngine.Reading.fromJson(legacy);
        assertTrue(restored.isProfessional());
        assertNotNull(restored.plate);
    }

    @Test public void legacyKeywordUseGodIsRecomputedByStructuredIntent() throws Exception {
        DivinationEngine.Reading reading=DivinationEngine.create("这个创业融资能成功吗","综合",new int[]{7,8,7,8,7,8},"test");
        org.json.JSONObject legacy=reading.toJson();legacy.remove("questionIntent");legacy.remove("useGodConfirmed");legacy.remove("useGodManuallySelected");legacy.remove("intentAssistAttempted");legacy.put("selectedUseGod","世爻");
        DivinationEngine.Reading restored=DivinationEngine.Reading.fromJson(legacy);
        assertEquals("WEALTH",restored.questionIntent.topic);assertEquals("妻财",restored.selectedUseGod);assertTrue(restored.useGodConfirmed);
    }
}
