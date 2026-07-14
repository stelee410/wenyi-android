package cn.wenyi.iching;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Structured, auditable understanding of the user's question. */
final class QuestionIntent {
    static final String VERSION="question-intent-2.0";
    static final String SOURCE_LOCAL="local-rules";
    static final String SOURCE_AGENT="agentllm-c-iching";

    static final String[] TOPICS={"SELF_STATE","RELATIONSHIP","WEALTH","CAREER","HEALTH","STUDY_DOCUMENT","PROPERTY","FAMILY_ELDER","CHILD","PET_CREATIVE","PEER_COMPETITION","TRAVEL_LOCATION","LEGAL","LOST_ITEM","OTHER"};
    static final String[] FOCUSES={"SELF","OTHER_PERSON","RELATIONSHIP","OBJECT","ORGANIZATION","OUTCOME"};
    static final String[] TARGETS={"SELF","NAMED_PERSON","PARTNER","FAMILY","ORGANIZATION","MONEY","JOB","HEALTH","DOCUMENT","LOCATION","OBJECT","OTHER"};
    static final String[] GOALS={"SELF_RECOVERY","OTHER_INTENT","RELATIONSHIP_OUTCOME","MONEY_GAIN","FINANCING","CAREER_TENURE","CAREER_CHANGE","HEALTH_RECOVERY","DOCUMENT_RESULT","TRAVEL_DECISION","FIND_ITEM","GENERAL_OUTCOME"};

    final String topic,focus,target,goal,source,clarification;
    final double confidence;
    final List<String> evidence;
    final boolean needsClarification;

    QuestionIntent(String topic,String focus,String target,String goal,double confidence,List<String> evidence,String source,boolean needsClarification,String clarification) {
        this.topic=allowed(topic,TOPICS,"OTHER");this.focus=allowed(focus,FOCUSES,"OUTCOME");this.target=allowed(target,TARGETS,"OTHER");this.goal=allowed(goal,GOALS,"GENERAL_OUTCOME");
        this.confidence=Math.max(0d,Math.min(0.99d,confidence));this.evidence=new ArrayList<>(evidence==null?Collections.emptyList():evidence);this.source=source==null?SOURCE_LOCAL:source;
        this.needsClarification=needsClarification;this.clarification=clarification==null?"":clarification;
    }

    JSONObject toJson() {
        JSONObject out=new JSONObject();
        try{return out.put("version",VERSION).put("topic",topic).put("focus",focus).put("target",target).put("goal",goal).put("confidence",confidence).put("evidence",new JSONArray(evidence)).put("source",source).put("needs_clarification",needsClarification).put("clarification",clarification);}catch(Exception ignored){return out;}
    }

    static QuestionIntent fromJson(JSONObject value) {
        if(value==null)return null;List<String> evidence=new ArrayList<>();JSONArray array=value.optJSONArray("evidence");if(array!=null)for(int i=0;i<array.length();i++){String item=array.optString(i,"").trim();if(!item.isEmpty())evidence.add(item);}
        return new QuestionIntent(value.optString("topic"),value.optString("focus"),value.optString("target"),value.optString("goal"),value.optDouble("confidence",0.35),evidence,value.optString("source",SOURCE_LOCAL),value.optBoolean("needs_clarification",true),value.optString("clarification"));
    }

    static QuestionIntent fromAgentJson(String question,JSONObject value) {
        if(value==null)throw new IllegalArgumentException("问意分类为空");
        if(value.has("use_god")||value.has("primary_use_god"))throw new IllegalArgumentException("问意分类越权返回了用神");
        String topic=requireAllowed(value,"topic",TOPICS),focus=requireAllowed(value,"focus",FOCUSES),target=requireAllowed(value,"target",TARGETS),goal=requireAllowed(value,"goal",GOALS);
        JSONArray rawEvidence=value.optJSONArray("evidence");if(rawEvidence==null)throw new IllegalArgumentException("问意分类缺少证据");List<String> evidence=new ArrayList<>();
        for(int i=0;i<rawEvidence.length()&&evidence.size()<5;i++){String item=rawEvidence.optString(i,"").trim();if(!item.isEmpty()&&!genericEvidence(item)&&question.contains(item)&&!evidence.contains(item))evidence.add(item);}
        if(evidence.isEmpty())throw new IllegalArgumentException("问意分类证据无法对应原问题");
        double confidence=Math.max(0d,Math.min(0.95d,value.optDouble("confidence",0d)));if("OTHER".equals(topic))confidence=Math.min(confidence,0.64d);
        boolean ambiguous=value.optBoolean("needs_clarification",confidence<0.72d);String clarification=value.optString("clarification","").trim();if(ambiguous&&clarification.isEmpty())clarification="请确认这次主要想问自己、对方，还是事情结果";
        return new QuestionIntent(topic,focus,target,goal,confidence,evidence,SOURCE_AGENT,ambiguous||confidence<0.72d,clarification);
    }

    static QuestionIntent analyzeLocal(String question) {
        String q=question==null?"":question.trim().toLowerCase(Locale.CHINA);Map<String,Score> scores=new LinkedHashMap<>();
        score(scores,"RELATIONSHIP",q,2.4,"感情","恋爱","婚姻","结婚","对象","桃花","复合","分手","前任","暧昧","伴侣","男友","女友","丈夫","妻子","爱上","在一起");
        score(scores,"WEALTH",q,2.5,"钱","财运","收入","融资","投资","股票","基金","生意","订单","买卖","利润","工资","薪资","奖金","回款","借款","贷款","创业","发财","小财");
        score(scores,"CAREER",q,2.5,"工作","事业","前途","升职","晋升","职位","岗位","任职","录用","求职","跳槽","转岗","offer","考公","编制","领导","老板","公司","辞职","离职");
        score(scores,"HEALTH",q,2.7,"健康","身体","生病","疾病","不舒服","手术","康复","治疗","药效","症状","医院","医生");
        score(scores,"STUDY_DOCUMENT",q,2.5,"考试","学习","学业","成绩","证书","合同","协议","证件","签证","文书","材料","申请","录取");
        score(scores,"PROPERTY",q,2.5,"房子","房产","买房","卖房","租房","搬家","车子","汽车","店面","宅子");
        score(scores,"FAMILY_ELDER",q,2.5,"父亲","母亲","父母","长辈","爷爷","奶奶","外公","外婆","老师","师长");
        score(scores,"CHILD",q,2.6,"孩子","子女","怀孕","备孕","生产","宝宝","儿子","女儿");
        score(scores,"PET_CREATIVE",q,2.3,"宠物","猫","狗","作品","创作","产品","演出","娱乐");
        score(scores,"PEER_COMPETITION",q,2.4,"朋友","同事","兄弟","姐妹","竞争","竞标","合伙","合作","团队","同行","比赛");
        score(scores,"TRAVEL_LOCATION",q,2.5,"方位","方向","出行","旅行","旅游","搬去","迁居","目的地");
        score(scores,"LEGAL",q,2.8,"官司","诉讼","起诉","仲裁","报警","判决","纠纷");
        score(scores,"LOST_ITEM",q,3.0,"丢失","遗失","找不到","失物","钱包丢","手机丢","弄丢");
        score(scores,"SELF_STATE",q,2.8,"放下","走出来","释怀","焦虑","难过","纠结","内耗","情绪","心情","迷茫","怎么办");

        addPattern(scores,"CAREER",q,"在.{1,12}(待|呆)多久",3.2);addPattern(scores,"TRAVEL_LOCATION",q,"((想|要|准备|计划)?去|前往|去往).{1,10}(值不值得|合适|好吗|好不好|能不能|吗|么|\\?|？|$)",2.8);
        addPattern(scores,"RELATIONSHIP",q,"(想|忘不了|舍不得).{1,18}(放下|回来|回头|联系|复合)",3.4);
        addPattern(scores,"SELF_STATE",q,"(怎么|如何).{0,8}(放下|走出来|释怀)",4.2);
        addPattern(scores,"OTHER",q,"(见到|遇到|联系上).{1,12}(吗|么|\\?|？|$)",2.2);

        boolean latinName=Pattern.compile("[a-z][a-z0-9._-]{1,24}",Pattern.CASE_INSENSITIVE).matcher(q).find();boolean otherCue=latinName||contains(q,"对方","他","她","那个人","某人","回来","回头","联系我","见到","遇到");
        Score best=null,second=null;for(Score score:scores.values()){if(best==null||score.value>best.value){second=best;best=score;}else if(second==null||score.value>second.value)second=score;}
        String topic=best==null?"OTHER":best.topic;double confidence=best==null?0.34:Math.min(0.94,0.56+best.value*0.095);boolean competing=second!=null&&best.value-second.value<0.9;
        if(competing)confidence=Math.min(confidence,0.68);if("OTHER".equals(topic))confidence=Math.min(confidence,otherCue?0.66:0.38);

        String focus="OUTCOME",target="OTHER",goal="GENERAL_OUTCOME";
        if("SELF_STATE".equals(topic)){focus="SELF";target="SELF";goal="SELF_RECOVERY";}
        else if("RELATIONSHIP".equals(topic)){focus=contains(q,"怎么放下","如何放下","走出来","释怀")?"SELF":contains(q,"对方","他会","她会","回来","回头","联系我")?"OTHER_PERSON":"RELATIONSHIP";target=latinName?"NAMED_PERSON":"PARTNER";goal="SELF".equals(focus)?"SELF_RECOVERY":"OTHER_PERSON".equals(focus)?"OTHER_INTENT":"RELATIONSHIP_OUTCOME";}
        else if("WEALTH".equals(topic)){focus=contains(q,"融资","贷款","借款")?"ORGANIZATION":"OUTCOME";target="MONEY";goal=contains(q,"融资","贷款","借款")?"FINANCING":"MONEY_GAIN";}
        else if("CAREER".equals(topic)){focus="ORGANIZATION";target="JOB";goal=contains(q,"多久","留下","待多久","呆多久")?"CAREER_TENURE":contains(q,"跳槽","离职","辞职","转岗")?"CAREER_CHANGE":"GENERAL_OUTCOME";}
        else if("HEALTH".equals(topic)){focus="SELF";target="HEALTH";goal="HEALTH_RECOVERY";}
        else if("STUDY_DOCUMENT".equals(topic)){focus="OBJECT";target="DOCUMENT";goal="DOCUMENT_RESULT";}
        else if("PROPERTY".equals(topic)||"LOST_ITEM".equals(topic)){focus="OBJECT";target="OBJECT";goal="LOST_ITEM".equals(topic)?"FIND_ITEM":"GENERAL_OUTCOME";}
        else if("TRAVEL_LOCATION".equals(topic)){focus="OUTCOME";target="LOCATION";goal="TRAVEL_DECISION";}
        else if(otherCue){focus="OTHER_PERSON";target=latinName?"NAMED_PERSON":"OTHER";goal="OTHER_INTENT";}

        List<String> evidence=best==null?new ArrayList<>():best.evidence;if(otherCue&&latinName){Matcher name=Pattern.compile("[a-z][a-z0-9._-]{1,24}",Pattern.CASE_INSENSITIVE).matcher(q);if(name.find()&&!evidence.contains(name.group()))evidence.add(name.group());}
        boolean needs=confidence<0.72||competing;String clarification=needs?clarification(topic,focus):"";
        return new QuestionIntent(topic,focus,target,goal,confidence,evidence,SOURCE_LOCAL,needs,clarification);
    }

    String summary() {return topicName(topic)+" · "+goalName(goal);}
    String evidenceText(){return evidence.isEmpty()?"未找到明确语义证据":String.join("、",evidence);}

    static String topicName(String value){switch(value){case"SELF_STATE":return"自身状态";case"RELATIONSHIP":return"感情关系";case"WEALTH":return"资金财务";case"CAREER":return"工作事业";case"HEALTH":return"健康恢复";case"STUDY_DOCUMENT":return"学业文书";case"PROPERTY":return"房产资产";case"FAMILY_ELDER":return"父母长辈";case"CHILD":return"子女后辈";case"PET_CREATIVE":return"宠物作品";case"PEER_COMPETITION":return"同辈竞争";case"TRAVEL_LOCATION":return"出行去向";case"LEGAL":return"诉讼纠纷";case"LOST_ITEM":return"失物寻找";default:return"综合事项";}}
    private static String goalName(String value){switch(value){case"SELF_RECOVERY":return"自身调整";case"OTHER_INTENT":return"对方意向";case"RELATIONSHIP_OUTCOME":return"关系走向";case"MONEY_GAIN":return"求财结果";case"FINANCING":return"融资资金";case"CAREER_TENURE":return"工作去留";case"CAREER_CHANGE":return"职业变动";case"HEALTH_RECOVERY":return"康复情况";case"DOCUMENT_RESULT":return"手续结果";case"TRAVEL_DECISION":return"出行决策";case"FIND_ITEM":return"寻找失物";default:return"事情结果";}}

    private static void score(Map<String,Score> scores,String topic,String text,double weight,String...words){for(String word:words)if(text.contains(word)){Score score=scores.computeIfAbsent(topic,Score::new);score.value+=weight;if(!score.evidence.contains(word))score.evidence.add(word);}}
    private static void addPattern(Map<String,Score> scores,String topic,String text,String regex,double weight){Matcher matcher=Pattern.compile(regex,Pattern.CASE_INSENSITIVE).matcher(text);if(matcher.find()){Score score=scores.computeIfAbsent(topic,Score::new);score.value+=weight;String value=matcher.group();if(!score.evidence.contains(value))score.evidence.add(value);}}
    private static boolean contains(String text,String...values){for(String value:values)if(text.contains(value))return true;return false;}
    private static String clarification(String topic,String focus){if("RELATIONSHIP".equals(topic)||"SELF_STATE".equals(topic))return"请确认主要问自己的状态、对方的态度，还是两人的关系走向";if("OTHER".equals(topic)&&"OTHER_PERSON".equals(focus))return"请确认主要问对方的态度，还是这件事对自己的影响";return"请确认这次主要所问的人物、事项和希望判断的结果";}
    private static boolean genericEvidence(String text){return Arrays.asList("这件事","这个事情","能成吗","怎么样","如何","结果","可以吗","怎么办").contains(text);}
    private static String allowed(String value,String[] values,String fallback){return Arrays.asList(values).contains(value)?value:fallback;}
    private static String requireAllowed(JSONObject value,String key,String[] allowed){String result=value.optString(key,"");if(!Arrays.asList(allowed).contains(result))throw new IllegalArgumentException("问意分类字段无效："+key);return result;}
    private static final class Score {final String topic;double value;final List<String> evidence=new ArrayList<>();Score(String topic){this.topic=topic;}}
}
