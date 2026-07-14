package cn.wenyi.iching;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class QuestionIntentTest {
    @Test public void understandsSelfRecoveryWithNamedPerson() {
        QuestionIntent intent=QuestionIntent.analyzeLocal("我还是想Jess，怎么才能放下？");
        assertEquals("SELF_STATE",intent.topic);assertEquals("SELF",intent.focus);assertEquals("SELF_RECOVERY",intent.goal);
        DivinationEngine.Reading reading=DivinationEngine.create("我还是想Jess，怎么才能放下？","综合",lines(),"test");
        assertEquals("世爻",reading.plate.useGod.primary);assertTrue(reading.plate.useGod.focus.contains("世应"));
        assertFalse(reading.plate.useGod.basis.contains("未命中"));
    }

    @Test public void understandsFinancingCareerTenureAndSmallWealth() {
        QuestionIntent financing=QuestionIntent.analyzeLocal("这个创业融资能成吗");
        assertEquals("WEALTH",financing.topic);assertEquals("FINANCING",financing.goal);
        assertEquals("妻财",DivinationEngine.create("这个创业融资能成吗","综合",lines(),"test").plate.useGod.primary);

        QuestionIntent tenure=QuestionIntent.analyzeLocal("我还能在国美呆多久");
        assertEquals("CAREER",tenure.topic);assertEquals("CAREER_TENURE",tenure.goal);
        assertEquals("官鬼",DivinationEngine.create("我还能在国美呆多久","综合",lines(),"test").plate.useGod.primary);

        assertEquals("妻财",DivinationEngine.create("我今天能发个小财吗","综合",lines(),"test").plate.useGod.primary);
    }

    @Test public void unclearNamedPersonQuestionRequestsAgentOrConfirmation() {
        QuestionIntent intent=QuestionIntent.analyzeLocal("我近期能见到王源吗");
        assertEquals("OTHER",intent.topic);assertEquals("OTHER_PERSON",intent.focus);assertTrue(intent.needsClarification);
        DivinationEngine.Reading reading=DivinationEngine.create("我近期能见到王源吗","综合",lines(),"test");
        assertEquals("应爻",reading.plate.useGod.primary);assertFalse(reading.useGodConfirmed);
    }

    @Test public void acceptsOnlyGroundedClosedSchemaAgentClassification() throws Exception {
        String question="我近期能见到王源吗";
        JSONObject json=new JSONObject().put("topic","OTHER").put("focus","OTHER_PERSON").put("target","NAMED_PERSON").put("goal","OTHER_INTENT").put("confidence",0.86)
                .put("evidence",new JSONArray().put("见到王源")).put("needs_clarification",false).put("clarification","");
        QuestionIntent intent=QuestionIntent.fromAgentJson(question,json);
        assertEquals(QuestionIntent.SOURCE_AGENT,intent.source);assertTrue(intent.needsClarification);assertTrue(intent.confidence<=0.64d);
    }

    @Test(expected=IllegalArgumentException.class) public void rejectsAgentEvidenceNotPresentInQuestion() throws Exception {
        JSONObject json=new JSONObject().put("topic","WEALTH").put("focus","OUTCOME").put("target","MONEY").put("goal","MONEY_GAIN").put("confidence",0.9)
                .put("evidence",new JSONArray().put("投资利润")).put("needs_clarification",false);
        QuestionIntent.fromAgentJson("我今天怎么样",json);
    }

    @Test(expected=IllegalArgumentException.class) public void rejectsAgentAttemptToSelectUseGod() throws Exception {
        JSONObject json=new JSONObject().put("topic","WEALTH").put("focus","OUTCOME").put("target","MONEY").put("goal","MONEY_GAIN").put("confidence",0.9)
                .put("evidence",new JSONArray().put("钱")).put("needs_clarification",false).put("use_god","妻财");
        QuestionIntent.fromAgentJson("我能赚到钱吗",json);
    }

    private static int[] lines(){return new int[]{7,8,9,8,7,8};}
}
