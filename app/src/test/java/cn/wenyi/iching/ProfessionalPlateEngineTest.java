package cn.wenyi.iching;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

import static org.junit.Assert.*;

public class ProfessionalPlateEngineTest {
    @Test public void qianPureHexagramHasCanonicalNaJiaAndRelatives() {
        DivinationEngine.Reading reading=reading("111111");
        String[] stems={"甲","甲","甲","壬","壬","壬"};
        String[] branches={"子","寅","辰","午","申","戌"};
        String[] relatives={"子孙","妻财","父母","官鬼","兄弟","父母"};
        for(int i=0;i<6;i++){assertEquals(stems[i],reading.plate.lines[i].stem);assertEquals(branches[i],reading.plate.lines[i].branch);assertEquals(relatives[i],reading.plate.lines[i].relative);}
        assertEquals("乾宫",reading.plate.palace);assertEquals("本宫",reading.plate.palaceStage);assertEquals(6,reading.plate.shiLine);assertEquals(3,reading.plate.yingLine);
    }

    @Test public void qianPalaceStagesAndShiYingMatchEightPalaceSequence() {
        String[] codes={"111111","011111","001111","000111","000011","000001","000101","111101"};
        String[] stages={"本宫","一世","二世","三世","四世","五世","游魂","归魂"};
        int[] shi={6,1,2,3,4,5,4,3};int[] ying={3,4,5,6,1,2,1,6};
        for(int i=0;i<codes.length;i++){DivinationEngine.Reading reading=reading(codes[i]);assertEquals("code "+codes[i],"乾宫",reading.plate.palace);assertEquals(stages[i],reading.plate.palaceStage);assertEquals(shi[i],reading.plate.shiLine);assertEquals(ying[i],reading.plate.yingLine);}
    }

    @Test public void exactSolarTermCalendarAndJiaDayDriveSixSpiritsAndXunKong() {
        DivinationEngine.Reading reading=reading("111111");reading.createdAt=shanghaiMillis(2024,2,10,12,0,0);
        DivinationEngine.enrich(reading,120d,"Asia/Shanghai","上海");
        assertEquals("甲辰",reading.plate.calendar.yearGanZhi);assertEquals("丙寅",reading.plate.calendar.monthGanZhi);assertEquals("甲辰",reading.plate.calendar.dayGanZhi);assertEquals("寅卯",reading.plate.calendar.xunKong);
        assertEquals("青龙",reading.plate.lines[0].spirit);assertEquals("朱雀",reading.plate.lines[1].spirit);assertEquals("玄武",reading.plate.lines[5].spirit);
        assertTrue(reading.plate.calendar.totalCorrectionMinutes<-13d);assertTrue(reading.plate.calendar.totalCorrectionMinutes>-16d);
    }

    @Test public void noLongitudeNeverPretendsToApplyTrueSolarCorrection() {
        CalendarContext context=CalendarContext.calculate(shanghaiMillis(2024,2,10,12,0,0),Double.NaN,"Asia/Shanghai");
        assertEquals(0d,context.totalCorrectionMinutes,0d);assertEquals(context.standardTime,context.trueSolarTime);assertTrue(context.timeMode.contains("无经度校正"));
    }

    @Test public void questionSelectsAuditableUseGodCandidate() {
        DivinationEngine.Reading wealth=DivinationEngine.create("这笔投资什么时候有利润","综合",lines("111111"),"test");
        assertEquals("妻财",wealth.plate.useGod.primary);assertTrue(wealth.plate.useGod.matchingLines.contains("妻财"));
        DivinationEngine.Reading health=DivinationEngine.create("最近身体不舒服如何康复","综合",lines("111111"),"test");
        assertEquals("世爻",health.plate.useGod.primary);assertTrue(health.plate.useGod.secondary.contains("官鬼"));
        DivinationEngine.Reading career=DivinationEngine.create("在公司还有前途吗，是否应该跳槽","综合",lines("111111"),"test");
        assertEquals("官鬼",career.plate.useGod.primary);assertEquals(career.plate.useGod.primary,career.selectedUseGod);
        DivinationEngine.Reading lost=DivinationEngine.create("找不到的钱包还能找回来吗","综合",lines("111111"),"test");
        assertEquals("妻财",lost.plate.useGod.primary);
        DivinationEngine.Reading direction=DivinationEngine.create("这个办公室适合坐在哪个方位","综合",lines("111111"),"test");
        assertEquals("应爻",direction.plate.useGod.primary);
    }

    @Test public void missingVisibleUseGodIsLocatedAsPalaceHiddenSpirit() {
        boolean found=false;
        for(int mask=0;mask<64;mask++){
            int[] values=new int[6];for(int i=0;i<6;i++)values[i]=(mask&(1<<i))==0?8:7;
            DivinationEngine.Reading reading=DivinationEngine.create("这笔钱什么时候到账","综合",values,"test");
            boolean visible=false;for(ProfessionalPlateEngine.Line line:reading.plate.lines)if("妻财".equals(line.relative))visible=true;
            if(!visible){found=true;assertTrue(reading.plate.useGod.matchingLines.contains("伏神妻财"));assertTrue(reading.plate.useGod.matchingLines.contains("飞神"));break;}
        }
        assertTrue("64卦中应存在妻财不明现的卦",found);
    }

    private static DivinationEngine.Reading reading(String code){return DivinationEngine.create("测试","综合",lines(code),"test");}
    private static int[] lines(String code){int[] lines=new int[6];for(int i=0;i<6;i++)lines[i]=code.charAt(i)=='1'?7:8;return lines;}
    private static long shanghaiMillis(int year,int month,int day,int hour,int minute,int second){Calendar calendar=Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"));calendar.clear();calendar.set(year,month-1,day,hour,minute,second);return calendar.getTimeInMillis();}
}
