package cn.wenyi.iching;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.TimeZone;

/** Deterministic rule layer. Line arrays are always bottom (index 0) to top (index 5). */
public final class DivinationEngine {
    public static final String RULE_VERSION = ProfessionalPlateEngine.VERSION+"+"+CalendarContext.VERSION+"+"+QuestionIntent.VERSION;
    public static final String QUICK_RULE_VERSION = "quick-hexagram-1.0";
    public static final String MODE_QUICK = "quick";
    public static final String MODE_PROFESSIONAL = "professional";
    private static final Map<String, Hexagram> HEXAGRAMS = new LinkedHashMap<>();
    private static final String[] POSITIONS = {"初爻", "二爻", "三爻", "四爻", "五爻", "上爻"};

    static {
        add(1,"111111","乾为天","元亨利贞。刚健中正，自强不息。"); add(2,"000000","坤为地","元亨，利牝马之贞。厚德载物。");
        add(3,"100010","水雷屯","元亨利贞，勿用有攸往，利建侯。"); add(4,"010001","山水蒙","亨。匪我求童蒙，童蒙求我。");
        add(5,"111010","水天需","有孚，光亨，贞吉，利涉大川。"); add(6,"010111","天水讼","有孚窒惕，中吉，终凶。");
        add(7,"010000","地水师","贞，丈人吉，无咎。"); add(8,"000010","水地比","吉。原筮，元永贞，无咎。");
        add(9,"111011","风天小畜","亨。密云不雨，自我西郊。"); add(10,"110111","天泽履","履虎尾，不咥人，亨。");
        add(11,"111000","地天泰","小往大来，吉亨。"); add(12,"000111","天地否","否之匪人，不利君子贞。");
        add(13,"101111","天火同人","同人于野，亨。利涉大川。"); add(14,"111101","火天大有","元亨。");
        add(15,"001000","地山谦","亨，君子有终。"); add(16,"000100","雷地豫","利建侯行师。");
        add(17,"100110","泽雷随","元亨利贞，无咎。"); add(18,"011001","山风蛊","元亨，利涉大川。");
        add(19,"110000","地泽临","元亨利贞。"); add(20,"000011","风地观","盥而不荐，有孚颙若。");
        add(21,"100101","火雷噬嗑","亨，利用狱。"); add(22,"101001","山火贲","亨，小利有攸往。");
        add(23,"000001","山地剥","不利有攸往。"); add(24,"100000","地雷复","亨。出入无疾，朋来无咎。");
        add(25,"100111","天雷无妄","元亨利贞。其匪正有眚。"); add(26,"111001","山天大畜","利贞，不家食吉，利涉大川。");
        add(27,"100001","山雷颐","贞吉。观颐，自求口实。"); add(28,"011110","泽风大过","栋桡，利有攸往，亨。");
        add(29,"010010","坎为水","习坎，有孚，维心亨，行有尚。"); add(30,"101101","离为火","利贞，亨。畜牝牛吉。");
        add(31,"001110","泽山咸","亨利贞，取女吉。"); add(32,"011100","雷风恒","亨，无咎，利贞，利有攸往。");
        add(33,"001111","天山遁","亨，小利贞。"); add(34,"111100","雷天大壮","利贞。");
        add(35,"000101","火地晋","康侯用锡马蕃庶，昼日三接。"); add(36,"101000","地火明夷","利艰贞。");
        add(37,"101011","风火家人","利女贞。"); add(38,"110101","火泽睽","小事吉。");
        add(39,"001010","水山蹇","利西南，不利东北；利见大人。"); add(40,"010100","雷水解","利西南。无所往，其来复吉。");
        add(41,"110001","山泽损","有孚，元吉，无咎，可贞。"); add(42,"100011","风雷益","利有攸往，利涉大川。");
        add(43,"111110","泽天夬","扬于王庭，孚号有厉。"); add(44,"011111","天风姤","女壮，勿用取女。");
        add(45,"000110","泽地萃","亨。王假有庙，利见大人。"); add(46,"011000","地风升","元亨，用见大人，勿恤。");
        add(47,"010110","泽水困","亨贞，大人吉，无咎。"); add(48,"011010","水风井","改邑不改井，无丧无得。");
        add(49,"101110","泽火革","己日乃孚，元亨利贞，悔亡。"); add(50,"011101","火风鼎","元吉，亨。");
        add(51,"100100","震为雷","亨。震来虩虩，笑言哑哑。"); add(52,"001001","艮为山","艮其背，不获其身，行其庭不见其人。");
        add(53,"001011","风山渐","女归吉，利贞。"); add(54,"110100","雷泽归妹","征凶，无攸利。");
        add(55,"101100","雷火丰","亨，王假之。勿忧，宜日中。"); add(56,"001101","火山旅","小亨，旅贞吉。");
        add(57,"011011","巽为风","小亨，利有攸往，利见大人。"); add(58,"110110","兑为泽","亨，利贞。");
        add(59,"010011","风水涣","亨。王假有庙，利涉大川。"); add(60,"110010","水泽节","亨。苦节不可贞。");
        add(61,"110011","风泽中孚","豚鱼吉，利涉大川，利贞。"); add(62,"001100","雷山小过","亨，利贞。可小事，不可大事。");
        add(63,"101010","水火既济","亨小，利贞。初吉终乱。"); add(64,"010101","火水未济","亨，小狐汔济，濡其尾，无攸利。");
    }

    private DivinationEngine() {}
    private static void add(int number, String code, String name, String judgment) { HEXAGRAMS.put(code, new Hexagram(number, code, name, judgment)); }

    public static Reading createFromRandomBytes(String question,String category,int[] bytes,String source) {
        return createFromRandomBytes(question,category,bytes,source,MODE_PROFESSIONAL);
    }

    public static Reading createFromRandomBytes(String question,String category,int[] bytes,String source,String interpretationMode) {
        if(bytes==null||bytes.length<18) throw new IllegalArgumentException("需要至少 18 个随机字节");
        int[] lines=new int[6];
        for(int line=0;line<6;line++) {
            int sum=0; for(int coin=0;coin<3;coin++) sum+=(bytes[line*3+coin]&1)==0?2:3;
            lines[line]=sum;
        }
        return create(question,category,lines,source,interpretationMode);
    }

    public static Reading create(String question, String category, int[] lines, String source) {
        return create(question,category,lines,source,MODE_PROFESSIONAL);
    }

    public static Reading create(String question, String category, int[] lines, String source,String interpretationMode) {
        if (lines == null || lines.length != 6) throw new IllegalArgumentException("需要六个爻值");
        for (int line : lines) if (line < 6 || line > 9) throw new IllegalArgumentException("爻值只能是 6、7、8、9");
        Reading reading = new Reading();
        reading.id = UUID.randomUUID().toString(); reading.question = question; reading.category = category;
        reading.lines = lines.clone(); reading.createdAt = System.currentTimeMillis(); reading.source = source;
        reading.original = fromLines(lines, false); reading.changed = fromLines(lines, true);
        reading.interpretationMode=normalizeMode(interpretationMode);reading.longitude=Double.NaN;reading.timezoneId=TimeZone.getDefault().getID();reading.locationLabel="未记录位置";
        applyMode(reading);
        return reading;
    }

    public static Reading enrich(Reading reading,double longitude,String timezoneId,String locationLabel) {
        reading.longitude=longitude;reading.timezoneId=timezoneId==null||timezoneId.isEmpty()?TimeZone.getDefault().getID():timezoneId;reading.locationLabel=locationLabel==null?"":locationLabel;
        applyMode(reading);return reading;
    }

    private static void applyMode(Reading reading) {
        reading.interpretationMode=normalizeMode(reading.interpretationMode);
        if(reading.isProfessional()) {
            reading.ruleVersion=RULE_VERSION;
            if(reading.questionIntent==null)reading.questionIntent=QuestionIntent.analyzeLocal(reading.question);
            reading.plate=ProfessionalPlateEngine.calculate(reading,reading.longitude,reading.timezoneId,reading.questionIntent);
            if(reading.selectedUseGod==null||reading.selectedUseGod.isEmpty())reading.selectedUseGod=reading.plate.useGod.primary;
            if(!reading.useGodManuallySelected)reading.useGodConfirmed=!reading.plate.useGod.needsConfirmation;
        } else {
            reading.ruleVersion=QUICK_RULE_VERSION;
            reading.plate=null;reading.questionIntent=null;
            reading.selectedUseGod="";
        }
    }

    public static Reading applyQuestionIntent(Reading reading,QuestionIntent intent) {
        if(reading==null||!reading.isProfessional()||intent==null)return reading;
        reading.questionIntent=intent;reading.plate=ProfessionalPlateEngine.calculate(reading,reading.longitude,reading.timezoneId,intent);
        if(!reading.useGodManuallySelected)reading.selectedUseGod=reading.plate.useGod.primary;
        reading.useGodConfirmed=reading.useGodManuallySelected||!reading.plate.useGod.needsConfirmation;
        return reading;
    }

    private static String normalizeMode(String mode) { return MODE_QUICK.equals(mode)?MODE_QUICK:MODE_PROFESSIONAL; }

    private static Hexagram fromLines(int[] lines, boolean changed) {
        StringBuilder code = new StringBuilder();
        for (int value : lines) {
            boolean yang = value == 7 || value == 9;
            if (changed && (value == 6 || value == 9)) yang = !yang;
            code.append(yang ? '1' : '0');
        }
        Hexagram result = HEXAGRAMS.get(code.toString());
        return result == null ? new Hexagram(0, code.toString(), "未知卦", "") : result;
    }

    public static boolean moving(int value) { return value == 6 || value == 9; }
    public static boolean yang(int value) { return value == 7 || value == 9; }
    public static String lineName(int index) { return POSITIONS[index]; }
    public static String lineType(int value) {
        if (value == 6) return "老阴 · 动"; if (value == 7) return "少阳";
        if (value == 8) return "少阴"; return "老阳 · 动";
    }

    public static String movingText(Reading r) {
        List<String> moving = new ArrayList<>();
        for (int i = 0; i < 6; i++) if (moving(r.lines[i])) moving.add(POSITIONS[i]);
        return moving.isEmpty() ? "无动爻" : String.join("、", moving);
    }

    public static String timeText(long time) { return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(time)); }

    public static String coreJudgment(Reading r) {
        int count = 0; for (int v : r.lines) if (moving(v)) count++;
        if (count == 0) return "卦势稳定，宜守正审势，在既有条件上稳步推进。";
        if (count <= 2) return "变化集中，关键在于把握当下最明确的转折点，循序而行。";
        if (count <= 4) return "动爻较多，局势正在转换；宜保留余地，以小步验证代替一次定局。";
        return "全局变化显著，旧有条件难以维持；先稳住根基，再顺势调整方向。";
    }

    public static String actionAdvice(Reading r) {
        if (r.category.equals("事业")) return "先确认核心目标和关键协作者，用一个可验证的小成果推动共识；重要承诺留出复盘节点。";
        if (r.category.equals("感情")) return "先表达真实感受，也给对方回应的空间；避免在情绪高点要求立即做出长期结论。";
        if (r.category.equals("健康")) return "把卦象仅作为自我反思参考。记录症状和变化，如有不适请及时咨询合格医疗专业人士。";
        return "把问题拆成可控制与不可控制两部分，先处理今天能够验证的一步，并在条件变化后重新评估。";
    }

    public static final class Hexagram {
        public final int number; public final String code; public final String name; public final String judgment;
        Hexagram(int number, String code, String name, String judgment) { this.number=number; this.code=code; this.name=name; this.judgment=judgment; }
    }

    public static final class Reading {
        public String id, question, category, source, ruleVersion,timezoneId,locationLabel,selectedUseGod,interpretationMode;
        public double longitude;public int[] lines; public long createdAt; public Hexagram original, changed;public ProfessionalPlateEngine.Plate plate;public QuestionIntent questionIntent;
        public boolean useGodConfirmed,useGodManuallySelected,intentAssistAttempted;

        public JSONObject toJson() throws JSONException {
            JSONObject object = new JSONObject(); JSONArray values = new JSONArray(); for (int value : lines) values.put(value);
            return object.put("id",id).put("question",question).put("category",category).put("source",source)
                    .put("ruleVersion",ruleVersion).put("createdAt",createdAt).put("lines",values).put("timezoneId",timezoneId).put("locationLabel",locationLabel)
                    .put("longitude",Double.isFinite(longitude)?longitude:JSONObject.NULL).put("interpretationMode",interpretationMode).put("selectedUseGod",selectedUseGod)
                    .put("questionIntent",questionIntent==null?JSONObject.NULL:questionIntent.toJson()).put("useGodConfirmed",useGodConfirmed).put("useGodManuallySelected",useGodManuallySelected).put("intentAssistAttempted",intentAssistAttempted)
                    .put("plateSnapshot",plate==null?JSONObject.NULL:plate.toJson());
        }

        public boolean isProfessional() { return MODE_PROFESSIONAL.equals(interpretationMode); }

        public static Reading fromJson(JSONObject object) throws JSONException {
            JSONArray array = object.getJSONArray("lines"); int[] lines = new int[6]; for(int i=0;i<6;i++) lines[i]=array.getInt(i);
            String mode=object.optString("interpretationMode",MODE_PROFESSIONAL);
            Reading r = create(object.getString("question"), object.optString("category","其他"), lines, object.optString("source","本机安全随机数"),mode);
            boolean legacyIntent=!object.has("questionIntent")||object.isNull("questionIntent");
            r.id=object.getString("id"); r.createdAt=object.getLong("createdAt");r.timezoneId=object.optString("timezoneId",TimeZone.getDefault().getID());r.locationLabel=object.optString("locationLabel","历史记录未保存位置");r.longitude=object.isNull("longitude")?Double.NaN:object.optDouble("longitude",Double.NaN);r.interpretationMode=normalizeMode(mode);r.selectedUseGod=legacyIntent?"":object.optString("selectedUseGod","");
            r.questionIntent=legacyIntent?null:QuestionIntent.fromJson(object.optJSONObject("questionIntent"));r.useGodManuallySelected=!legacyIntent&&object.optBoolean("useGodManuallySelected",false);r.intentAssistAttempted=!legacyIntent&&object.optBoolean("intentAssistAttempted",false);applyMode(r);r.useGodConfirmed=!legacyIntent&&object.has("useGodConfirmed")?object.optBoolean("useGodConfirmed",r.useGodConfirmed):r.useGodConfirmed;return r;
        }
    }
}
