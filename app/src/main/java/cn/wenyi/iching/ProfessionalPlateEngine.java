package cn.wenyi.iching;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Deterministic Jing Fang eight-palace Na Jia / Wen Wang Gua rule engine. */
final class ProfessionalPlateEngine {
    static final String VERSION="jingfang-wenwanggua-1.0";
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
        UseGod useGod=selectUseGod(reading.question,palace,lines);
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
        final String primary,secondary,basis,matchingLines;
        UseGod(String primary,String secondary,String basis,String matchingLines){this.primary=primary;this.secondary=secondary;this.basis=basis;this.matchingLines=matchingLines;}
        JSONObject toJson(){JSONObject o=new JSONObject();try{return o.put("primary",primary).put("secondary",secondary).put("basis",basis).put("matching_lines",matchingLines).put("notice","关键词规则给出候选，用神最终取舍需结合具体问意");}catch(Exception ignored){return o;}}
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

    private static UseGod selectUseGod(String question,PalaceInfo palace,Line[] lines) {
        String q=question==null?"":question.toLowerCase(Locale.CHINA);String primary,secondary,basis;
        if(has(q,"感情","恋爱","婚姻","结婚","对象","桃花","复合","男友","女友","丈夫","妻子","伴侣")){primary="世应关系";secondary="妻财、官鬼";basis="问题命中婚恋关系；先看世应互动，因未采集问卦者性别而并列配偶星，避免擅定单一妻财或官鬼";}
        else if(has(q,"丢失","遗失","找不到","失物","钱包","手机丢","物品")){primary="妻财";secondary="世应关系";basis="问题命中失物与个人财物；以妻财为物，辅看世应远近与归属";}
        else if(has(q,"钱","财运","收入","投资","股票","基金","生意","订单","买卖","利润","薪资","工资","奖金","回款","债务","借款")){primary="妻财";secondary="子孙";basis="问题命中求财、交易或资金；以妻财为用，子孙作为财源与生财条件";}
        else if(has(q,"工作","事业","前途","升职","晋升","职位","岗位","任职","录用","求职","跳槽","转岗","offer","考公","编制","领导","老板","官司","诉讼")){primary="官鬼";secondary="父母";basis="问题命中事业、职位、功名或诉讼；以官鬼为主，父母辅看合同、手续、组织与证据";}
        else if(has(q,"健康","身体","生病","疾病","不舒服","手术","康复","治疗","药效","症状")){primary="世爻";secondary="官鬼、子孙";basis="问题命中健康；先看世爻状态，官鬼候病因压力，子孙候制鬼、恢复与药效";}
        else if(has(q,"考试","学习","学业","成绩","证书","合同","协议","证件","签证","房子","房产","买房","租房","车子","父亲","母亲","父母","长辈","文书","材料")){primary="父母";secondary="世爻、官鬼";basis="问题命中学业文书、房宅车辆或长辈；以父母为用，辅看自身承载与功名结果";}
        else if(has(q,"孩子","子女","怀孕","备孕","生产","宠物","猫","狗","娱乐","作品","创作","产品")){primary="子孙";secondary="世爻";basis="问题命中子女、宠物、作品或成果；以子孙为用，辅看世爻与其关系";}
        else if(has(q,"朋友","同事","兄弟","姐妹","竞争","竞标","合伙","合作","团队","同行")){primary="兄弟";secondary="世应关系";basis="问题命中同辈、竞争、团队或合伙；以兄弟为候选，辅看世应关系";}
        else if(has(q,"对方","客户","某人","方位","方向","去哪里","出行","旅行","能不能去","是否适合去")){primary="应爻";secondary="世爻";basis="问题命中外部对象、地点或去向；以应爻为事与对方，辅看世爻自身条件";}
        else {primary="世爻";secondary="应爻";basis="问意未命中专类规则，先以世为己、应为事与对方";}
        return new UseGod(primary,secondary,basis,matching(primary,secondary,palace,lines));
    }

    private static String matching(String primary,String secondary,PalaceInfo palace,Line[] lines){StringBuilder out=new StringBuilder();if(primary.contains("世爻")||primary.contains("世应"))out.append("世").append(palace.shiLine).append("、应").append(palace.yingLine);for(Line line:lines)if(primary.contains(line.relative)||secondary.contains(line.relative)){if(out.length()>0)out.append("；");out.append(line.relative).append("在").append(positionName(line.position));}return out.toString();}
    private static String positionName(int position){return position==1?"初爻":position==6?"上爻":new String[]{"","","二爻","三爻","四爻","五爻"}[position];}
    private static boolean has(String text,String... words){for(String word:words)if(text.contains(word))return true;return false;}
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
