package cn.wenyi.iching;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Deterministic Jing Fang eight-palace Na Jia / Wen Wang Gua rule engine. */
final class ProfessionalPlateEngine {
    static final String VERSION="jingfang-wenwanggua-1.1";
    private static final String[] STAGES={"本宫","一世","二世","三世","四世","五世","游魂","归魂"};
    private static final int[] SHI_BY_STAGE={6,1,2,3,4,5,4,3};
    private static final String[] SPIRITS={"青龙","朱雀","勾陈","螣蛇","白虎","玄武"};
    private static final String[] BRANCH_ORDER={"子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥"};
    private static final Map<String,Trigram> TRIGRAMS=new LinkedHashMap<>();

    static {
        add(new Trigram("乾","111","金","甲",new String[]{"子","寅","辰"},"壬",new String[]{"午","申","戌"}));
        add(new Trigram("兑","110","金","丁",new String[]{"巳","卯","丑"},"丁",new String[]{"亥","酉","未"}));
        add(new Trigram("离","101","火","己",new String[]{"卯","丑","亥"},"己",new String[]{"酉","未","巳"}));
        add(new Trigram("震","100","木","庚",new String[]{"子","寅","辰"},"庚",new String[]{"午","申","戌"}));
        add(new Trigram("巽","011","木","辛",new String[]{"丑","亥","酉"},"辛",new String[]{"未","巳","卯"}));
        add(new Trigram("坎","010","水","戊",new String[]{"寅","辰","午"},"戊",new String[]{"申","戌","子"}));
        add(new Trigram("艮","001","土","丙",new String[]{"辰","午","申"},"丙",new String[]{"戌","子","寅"}));
        add(new Trigram("坤","000","土","乙",new String[]{"未","巳","卯"},"癸",new String[]{"丑","亥","酉"}));
    }

    private ProfessionalPlateEngine(){}
    private static void add(Trigram trigram){TRIGRAMS.put(trigram.code,trigram);}

    static Plate calculate(DivinationEngine.Reading reading,double longitude,String timezoneId) {
        return calculate(reading,longitude,timezoneId,reading.questionIntent==null?QuestionIntent.analyzeLocal(reading.question):reading.questionIntent);
    }

    static Plate calculate(DivinationEngine.Reading reading,double longitude,String timezoneId,QuestionIntent intent) {
        CalendarContext calendar=CalendarContext.calculate(reading.createdAt,longitude,timezoneId);
        PalaceInfo palace=palaceFor(reading.original.code);Trigram lower=TRIGRAMS.get(reading.original.code.substring(0,3)),upper=TRIGRAMS.get(reading.original.code.substring(3,6));Line[] lines=new Line[6];
        int spiritStart=spiritStart(calendar.dayStem);
        for(int i=0;i<6;i++) {
            NaJia original=naJia(reading.original.code,i);NaJia changed=naJia(reading.changed.code,i);
            String relative=relative(palace.element,original.element),changedRelative=relative(palace.element,changed.element);
            Strength strength=strength(original.branch,original.element,calendar,reading.lines[i]);
            lines[i]=new Line(i+1,reading.lines[i],DivinationEngine.yang(reading.lines[i]),DivinationEngine.moving(reading.lines[i]),
                    original.stem,original.branch,original.element,relative,SPIRITS[(spiritStart+i)%6],i+1==palace.shiLine,i+1==palace.yingLine,
                    changed.stem,changed.branch,changed.element,changedRelative,strength.phase,strength.level,strength.score,strength.factors);
        }
        UseGod useGod=selectUseGod(intent,palace,lines);
        return new Plate(calendar,palace.name,palace.trigram,palace.element,palace.stage,lower.name,lower.element,upper.name,upper.element,palace.shiLine,palace.yingLine,lines,useGod);
    }

    static final class Plate {
        final CalendarContext calendar;final String palace,palaceTrigram,palaceElement,palaceStage,lowerTrigram,lowerElement,upperTrigram,upperElement;final int shiLine,yingLine;final Line[] lines;final UseGod useGod;
        Plate(CalendarContext calendar,String palace,String palaceTrigram,String palaceElement,String palaceStage,String lowerTrigram,String lowerElement,String upperTrigram,String upperElement,int shiLine,int yingLine,Line[] lines,UseGod useGod){this.calendar=calendar;this.palace=palace;this.palaceTrigram=palaceTrigram;this.palaceElement=palaceElement;this.palaceStage=palaceStage;this.lowerTrigram=lowerTrigram;this.lowerElement=lowerElement;this.upperTrigram=upperTrigram;this.upperElement=upperElement;this.shiLine=shiLine;this.yingLine=yingLine;this.lines=lines;this.useGod=useGod;}
        JSONObject toJson(){JSONObject o=new JSONObject();JSONArray rows=new JSONArray();for(Line line:lines)rows.put(line.toJson());try{return o.put("rule_version",VERSION).put("calendar",calendar.toJson()).put("palace",palace).put("palace_trigram",palaceTrigram).put("palace_element",palaceElement).put("palace_stage",palaceStage).put("lower_trigram",lowerTrigram).put("lower_element",lowerElement).put("upper_trigram",upperTrigram).put("upper_element",upperElement).put("shi_line",shiLine).put("ying_line",yingLine).put("month_build",calendar.monthBranch).put("day_branch",calendar.dayBranch).put("xun_kong",calendar.xunKong).put("use_god",useGod.toJson()).put("lines",rows);}catch(Exception ignored){return o;}}
    }

    static final class Line {
        final int position,rawValue;final boolean yang,moving,shi,ying;final String stem,branch,element,relative,spirit,changedStem,changedBranch,changedElement,changedRelative,monthPhase,strengthLevel,strengthFactors;final int strengthScore;
        Line(int position,int rawValue,boolean yang,boolean moving,String stem,String branch,String element,String relative,String spirit,boolean shi,boolean ying,String changedStem,String changedBranch,String changedElement,String changedRelative,String monthPhase,String strengthLevel,int strengthScore,String strengthFactors){this.position=position;this.rawValue=rawValue;this.yang=yang;this.moving=moving;this.stem=stem;this.branch=branch;this.element=element;this.relative=relative;this.spirit=spirit;this.shi=shi;this.ying=ying;this.changedStem=changedStem;this.changedBranch=changedBranch;this.changedElement=changedElement;this.changedRelative=changedRelative;this.monthPhase=monthPhase;this.strengthLevel=strengthLevel;this.strengthScore=strengthScore;this.strengthFactors=strengthFactors;}
        String marker(){return shi?"世":ying?"应":"";}
        JSONObject toJson(){JSONObject o=new JSONObject();try{return o.put("position",position).put("raw_value",rawValue).put("yin_yang",yang?"阳":"阴").put("moving",moving).put("heavenly_stem",stem).put("earthly_branch",branch).put("element",element).put("six_relative",relative).put("six_spirit",spirit).put("shi",shi).put("ying",ying).put("changed_stem",changedStem).put("changed_branch",changedBranch).put("changed_element",changedElement).put("changed_relative",changedRelative).put("month_phase",monthPhase).put("strength_level",strengthLevel).put("strength_score",strengthScore).put("strength_factors",strengthFactors);}catch(Exception ignored){return o;}}
    }

    static final class UseGod {
        final String primary,secondary,focus,basis,matchingLines,evidence,intentSource,clarification;
        final double confidence;final boolean needsConfirmation;
        UseGod(String primary,String secondary,String focus,String basis,String matchingLines,double confidence,String evidence,String intentSource,boolean needsConfirmation,String clarification){this.primary=primary;this.secondary=secondary;this.focus=focus;this.basis=basis;this.matchingLines=matchingLines;this.confidence=confidence;this.evidence=evidence;this.intentSource=intentSource;this.needsConfirmation=needsConfirmation;this.clarification=clarification;}
        JSONObject toJson(){JSONObject o=new JSONObject();try{return o.put("primary",primary).put("secondary",secondary).put("analysis_focus",focus).put("basis",basis).put("matching_lines",matchingLines).put("confidence",confidence).put("evidence",evidence).put("intent_source",intentSource).put("needs_confirmation",needsConfirmation).put("clarification",clarification).put("notice","LLM仅做封闭问意分类，最终用神由客户端确定性规则映射；歧义结果需用户确认");}catch(Exception ignored){return o;}}
    }

    private static PalaceInfo palaceFor(String code) {
        for(Trigram trigram:TRIGRAMS.values()) {
            String pure=trigram.code+trigram.code;char[] current=pure.toCharArray();
            String[] sequence=new String[8];sequence[0]=new String(current);
            for(int i=0;i<5;i++){flip(current,i);sequence[i+1]=new String(current);}
            flip(current,3);sequence[6]=new String(current);flip(current,0);flip(current,1);flip(current,2);sequence[7]=new String(current);
            for(int stage=0;stage<8;stage++)if(sequence[stage].equals(code)){int shi=SHI_BY_STAGE[stage],ying=((shi+2)%6)+1;return new PalaceInfo(trigram.name+"宫",trigram.name,trigram.element,STAGES[stage],shi,ying);}
        }
        throw new IllegalStateException("无法确定八宫归属："+code);
    }

    private static void flip(char[] lines,int index){lines[index]=lines[index]=='1'?'0':'1';}
    private static NaJia naJia(String code,int lineIndex){boolean lower=lineIndex<3;Trigram trigram=TRIGRAMS.get(lower?code.substring(0,3):code.substring(3,6));int within=lineIndex%3;String stem=lower?trigram.innerStem:trigram.outerStem;String branch=(lower?trigram.innerBranches:trigram.outerBranches)[within];return new NaJia(stem,branch,elementOfBranch(branch));}
    private static String relative(String palace,String line){if(palace.equals(line))return "兄弟";if(generates(line,palace))return "父母";if(generates(palace,line))return "子孙";if(controls(palace,line))return "妻财";return "官鬼";}

    private static Strength strength(String branch,String element,CalendarContext calendar,int rawValue) {
        String monthElement=elementOfBranch(calendar.monthBranch),dayElement=elementOfBranch(calendar.dayBranch);String phase;int score;
        if(element.equals(monthElement)){phase="旺";score=4;}else if(generates(monthElement,element)){phase="相";score=3;}else if(generates(element,monthElement)){phase="休";score=1;}else if(controls(element,monthElement)){phase="囚";score=0;}else{phase="死";score=-1;}
        StringBuilder factors=new StringBuilder("月令").append(phase);String monthOpposite=opposite(calendar.monthBranch),dayOpposite=opposite(calendar.dayBranch);
        if(branch.equals(calendar.monthBranch)){score+=3;append(factors,"临月建");}if(branch.equals(monthOpposite)){score-=3;append(factors,"月破");}
        if(branch.equals(calendar.dayBranch)){score+=3;append(factors,"临日辰");}else if(branch.equals(dayOpposite)){score-=3;append(factors,"日冲");}
        else if(element.equals(dayElement)){score+=2;append(factors,"日扶");}else if(generates(dayElement,element)){score+=2;append(factors,"日生");}else if(controls(dayElement,element)){score-=2;append(factors,"日克");}else if(generates(element,dayElement)){append(factors,"泄于日");}else append(factors,"克日");
        if(calendar.xunKong.contains(branch)){score-=2;append(factors,"旬空");}if(rawValue==6||rawValue==9){score+=1;append(factors,"发动");}
        String level=score>=6?"旺":score>=3?"相":score>=1?"平":score>=-1?"衰":"弱";return new Strength(phase,level,score,factors.toString());
    }

    private static UseGod selectUseGod(QuestionIntent intent,PalaceInfo palace,Line[] lines) {
        String primary,secondary,focus,basis;String topic=intent.topic;
        if("SELF_STATE".equals(topic)){primary="世爻";secondary="应爻";focus="自身状态与世应关系";basis="问意被识别为自身情绪或状态调整，以世爻为自身，涉及具体他人时辅看应爻";}
        else if("RELATIONSHIP".equals(topic)){
            focus="世应关系";
            if("SELF".equals(intent.focus)){primary="世爻";secondary="应爻";basis="问题核心是自身在关系中的状态，以世爻为主、应爻为对方";}
            else if("OTHER_PERSON".equals(intent.focus)){primary="应爻";secondary="世爻";basis="问题核心是对方的态度或行动，以应爻为主、世爻为问卦者";}
            else {primary="应爻";secondary="世爻、妻财、官鬼";basis="问题核心是关系走向，先看世应互动；未采集关系角色，妻财与官鬼仅列为传统配偶星候选，不擅定单一配偶星";}
        }
        else if("LOST_ITEM".equals(topic)){primary="妻财";secondary="世爻、应爻";focus="失物与归属";basis="问意被识别为寻找个人物品，以妻财为物，辅看世应远近与归属";}
        else if("WEALTH".equals(topic)){primary="妻财";secondary="FINANCING".equals(intent.goal)?"应爻、父母":"子孙";focus="资金取得与财源";basis="问意被识别为求财或融资，以妻财为资金；融资另辅看资金提供方之应爻与合同手续之父母爻";}
        else if("CAREER".equals(topic)){primary="官鬼";secondary="父母、世爻";focus="职位组织与自身承载";basis="问意被识别为工作、职位或去留，以官鬼为事业职位，父母辅看组织合同，世爻辅看自身";}
        else if("LEGAL".equals(topic)){primary="官鬼";secondary="父母、世应关系";focus="诉讼压力与证据文书";basis="问意被识别为诉讼纠纷，以官鬼为官非压力，父母辅看文书证据，世应辅看双方";}
        else if("HEALTH".equals(topic)){primary="世爻";secondary="官鬼、子孙";focus="自身状态、病因与恢复";basis="问意被识别为健康，以世爻为自身，官鬼候病因压力，子孙候制鬼、医药与恢复";}
        else if("STUDY_DOCUMENT".equals(topic)||"PROPERTY".equals(topic)||"FAMILY_ELDER".equals(topic)){primary="父母";secondary="世爻、官鬼";focus="文书承载与结果";basis="问意属于学业文书、房宅资产或父母长辈，以父母爻为用，辅看世爻与结果条件";}
        else if("CHILD".equals(topic)||"PET_CREATIVE".equals(topic)){primary="子孙";secondary="世爻";focus="子女、成果与恢复力";basis="问意属于子女、宠物、作品或成果，以子孙爻为用，辅看世爻关系";}
        else if("PEER_COMPETITION".equals(topic)){primary="兄弟";secondary="应爻、世爻";focus="同辈竞争与世应关系";basis="问意属于同辈、团队、合作或竞争，以兄弟爻为候选，辅看世应双方";}
        else if("TRAVEL_LOCATION".equals(topic)){primary="应爻";secondary="世爻";focus="外部地点与自身条件";basis="问意属于外部地点或去向，以应爻为目的地与外部环境，世爻为自身";}
        else if("OTHER_PERSON".equals(intent.focus)){primary="应爻";secondary="世爻";focus="对方与世应关系";basis="已识别到具体他人，但事项类型仍不明确；暂以应爻为对方，必须确认后用于专业解读";}
        else {primary="世爻";secondary="应爻";focus="待用户确认";basis="问意分类置信度不足，仅给出世爻、应爻候选，不作为已确认的自动取用结果";}
        boolean needs=intent.needsClarification||intent.confidence<0.72d;
        return new UseGod(primary,secondary,focus,basis,matching(primary,palace,lines),intent.confidence,intent.evidenceText(),intent.source,needs,intent.clarification);
    }

    private static String matching(String primary,PalaceInfo palace,Line[] lines){
        StringBuilder out=new StringBuilder();if(primary.contains("世爻"))out.append("世爻在").append(positionName(palace.shiLine));else if(primary.contains("应爻"))out.append("应爻在").append(positionName(palace.yingLine));else for(Line line:lines)if(primary.contains(line.relative)){if(out.length()>0)out.append("、");out.append(line.relative).append("在").append(positionName(line.position));}
        if(out.length()>0)return out.toString();
        String pureCode="";for(Map.Entry<String,Trigram> entry:TRIGRAMS.entrySet())if(entry.getValue().name.equals(palace.trigram)){pureCode=entry.getKey()+entry.getKey();break;}
        if(!pureCode.isEmpty())for(int i=0;i<6;i++){NaJia hidden=naJia(pureCode,i);String hiddenRelative=relative(palace.element,hidden.element);if(primary.contains(hiddenRelative)){if(out.length()==0)out.append("本卦未明现；");else out.append("、");Line flying=lines[i];out.append("伏神").append(hiddenRelative).append(' ').append(hidden.stem).append(hidden.branch).append(hidden.element).append("伏于").append(positionName(i+1)).append("之下（飞神").append(flying.relative).append(' ').append(flying.stem).append(flying.branch).append(flying.element).append("）");}}
        return out.length()==0?"本卦未明现，八纯宫亦未定位到对应伏神":out.toString();
    }
    private static String positionName(int position){return position==1?"初爻":position==6?"上爻":new String[]{"","","二爻","三爻","四爻","五爻"}[position];}
    private static void append(StringBuilder value,String factor){value.append("、").append(factor);}
    private static int spiritStart(String stem){if("甲乙".contains(stem))return 0;if("丙丁".contains(stem))return 1;if("戊".equals(stem))return 2;if("己".equals(stem))return 3;if("庚辛".contains(stem))return 4;return 5;}
    private static String opposite(String branch){for(int i=0;i<BRANCH_ORDER.length;i++)if(BRANCH_ORDER[i].equals(branch))return BRANCH_ORDER[(i+6)%12];return "";}
    static String elementOfBranch(String branch){if("亥子".contains(branch))return "水";if("寅卯".contains(branch))return "木";if("巳午".contains(branch))return "火";if("申酉".contains(branch))return "金";return "土";}
    static boolean generates(String from,String to){return (from.equals("木")&&to.equals("火"))||(from.equals("火")&&to.equals("土"))||(from.equals("土")&&to.equals("金"))||(from.equals("金")&&to.equals("水"))||(from.equals("水")&&to.equals("木"));}
    static boolean controls(String from,String to){return (from.equals("木")&&to.equals("土"))||(from.equals("土")&&to.equals("水"))||(from.equals("水")&&to.equals("火"))||(from.equals("火")&&to.equals("金"))||(from.equals("金")&&to.equals("木"));}

    private static final class Trigram {final String name,code,element,innerStem,outerStem;final String[] innerBranches,outerBranches;Trigram(String name,String code,String element,String innerStem,String[] innerBranches,String outerStem,String[] outerBranches){this.name=name;this.code=code;this.element=element;this.innerStem=innerStem;this.innerBranches=innerBranches;this.outerStem=outerStem;this.outerBranches=outerBranches;}}
    private static final class PalaceInfo {final String name,trigram,element,stage;final int shiLine,yingLine;PalaceInfo(String name,String trigram,String element,String stage,int shiLine,int yingLine){this.name=name;this.trigram=trigram;this.element=element;this.stage=stage;this.shiLine=shiLine;this.yingLine=yingLine;}}
    private static final class NaJia {final String stem,branch,element;NaJia(String stem,String branch,String element){this.stem=stem;this.branch=branch;this.element=element;}}
    private static final class Strength {final String phase,level,factors;final int score;Strength(String phase,String level,int score,String factors){this.phase=phase;this.level=level;this.score=score;this.factors=factors;}}
}
