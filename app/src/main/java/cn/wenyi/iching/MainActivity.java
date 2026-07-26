package cn.wenyi.iching;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.text.InputType;
import android.text.method.LinkMovementMethod;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends android.app.Activity {
    private static final int IVORY=Color.rgb(251,248,244), INK=Color.rgb(36,35,33), JADE=Color.rgb(79,141,112),
            JADE_DARK=Color.rgb(52,107,81), GOLD=Color.rgb(201,154,61), MUTED=Color.rgb(119,115,109), LINE=Color.rgb(231,226,221);
    private Typeface FONT_BODY;
    private Typeface FONT_LIGHT;
    private Typeface FONT_MEDIUM;
    private Typeface FONT_DISPLAY;
    private final Handler handler = new Handler();
    private final ExecutorService ioExecutor=Executors.newFixedThreadPool(2);
    private AnimatorSet agentMascotAnimator;
    private ReadingStore store;
    private AgentLlmConfig agentConfig;
    private ClassicTextRepository classicTexts;
    private EditText questionInput;
    private String selectedCategory="综合";
    private boolean fingerEntropyMode;
    private boolean professionalMode=true;
    private boolean intentAssistEnabled=true;
    private DivinationEngine.Reading current;
    private AgentLlmClient.Interpretation currentInterpretation;
    private LinearLayout content;
    private String screen="home";
    private String locationName="正在获取位置…";
    private String locationDetail="GPS 定位中";
    private double currentLongitude=Double.NaN,currentLatitude=Double.NaN;
    private TextView locationValueView,locationFootView;
    private String currentResultTab="卦象",intentAssistInFlightId="";
    private LocationManager locationManager;
    private final LocationListener locationListener=this::applyLocation;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window window=getWindow(); window.setStatusBarColor(IVORY); window.setNavigationBarColor(IVORY);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        initFonts(); store=new ReadingStore(this); agentConfig=new AgentLlmConfig(this);classicTexts=new ClassicTextRepository(this); locationManager=(LocationManager)getSystemService(LOCATION_SERVICE);
        fingerEntropyMode=getPreferences(MODE_PRIVATE).getBoolean("fingerEntropyMode",false);
        professionalMode=getPreferences(MODE_PRIVATE).getBoolean("professionalMode",true);
        intentAssistEnabled=getPreferences(MODE_PRIVATE).getBoolean("intentAssistEnabled",true);
        if(state!=null) {
            selectedCategory=state.getString("category","综合");
            fingerEntropyMode=state.getBoolean("fingerEntropyMode",fingerEntropyMode);
            professionalMode=state.getBoolean("professionalMode",professionalMode);
            locationName=state.getString("locationName",locationName); locationDetail=state.getString("locationDetail",locationDetail);
            currentLongitude=state.getDouble("longitude",Double.NaN);currentLatitude=state.getDouble("latitude",Double.NaN);
            try { if(state.containsKey("reading")) current=DivinationEngine.Reading.fromJson(new JSONObject(state.getString("reading"))); if(state.containsKey("interpretation"))currentInterpretation=AgentLlmClient.Interpretation.fromJson(state.getString("interpretation")); } catch(Exception ignored) { }
            String restored=state.getString("screen","home");
            if(current!=null && !restored.equals("home")) { store.save(current); if(restored.equals("interpretation")&&currentInterpretation!=null) showInterpretation(current,currentInterpretation); else showResult(current,"卦象"); }
            else { showHome(); questionInput.setText(state.getString("draft","")); }
        } else showHome();
        if (!getPreferences(MODE_PRIVATE).getBoolean("introduced",false)) handler.postDelayed(this::showIntroduction,350);
        else handler.postDelayed(this::ensureLocation,350);
    }

    private void showIntroduction() {
        new AlertDialog.Builder(this).setTitle("欢迎使用问心")
                .setMessage("问心以可复算的六爻排盘为基础，帮助你梳理问题与行动。\n\n卦象与解读仅供文化研究和自我反思，不替代医疗、法律、投资等专业意见。位置权限不是起卦的必要条件，本版本默认不上传精确位置。\n\n专业模式问意不明确时，若已配置 AgentLLM，系统会仅发送问题文字进行结构化分类；可在“我的”中关闭。")
                .setPositiveButton("我已了解",(d,w)->{getPreferences(MODE_PRIVATE).edit().putBoolean("introduced",true).apply();ensureLocation();})
                .setCancelable(false).show();
    }

    private void initFonts() {
        Typeface sans=getResources().getFont(R.font.noto_sans_sc);
        Typeface serif=getResources().getFont(R.font.noto_serif_sc_display);
        if(Build.VERSION.SDK_INT>=28) {
            FONT_LIGHT=Typeface.create(sans,350,false);
            FONT_BODY=Typeface.create(sans,400,false);
            FONT_MEDIUM=Typeface.create(sans,520,false);
            FONT_DISPLAY=Typeface.create(serif,500,false);
        } else {
            FONT_LIGHT=FONT_BODY=sans;
            FONT_MEDIUM=Typeface.create(sans,Typeface.BOLD);
            FONT_DISPLAY=serif;
        }
    }

    private void ensureLocation() {
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) {
            startLocation(); return;
        }
        boolean asked=getPreferences(MODE_PRIVATE).getBoolean("locationAsked",false);
        if(!asked) requestLocationPermission(); else updateLocationUi("未授权定位","点此允许 GPS 权限");
    }

    private void requestLocationPermission() {
        getPreferences(MODE_PRIVATE).edit().putBoolean("locationAsked",true).apply();
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},42);
    }

    private void startLocation() {
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) return;
        updateLocationUi("正在获取位置…","GPS 定位中");
        try {
            Location best=locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location network=locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if(network!=null&&(best==null||network.getTime()>best.getTime())) best=network;
            if(best!=null) applyLocation(best);
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED&&locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER))
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,5,locationListener);
            else locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,1000,10,locationListener);
        } catch(Exception error) { updateLocationUi("定位暂不可用","请检查系统定位开关"); }
    }

    private void applyLocation(Location location) {
        if(location==null)return;
        currentLongitude=location.getLongitude();currentLatitude=location.getLatitude();
        String coordinates=String.format(Locale.CHINA,"%.4f°, %.4f°",location.getLatitude(),location.getLongitude());
        String provider=LocationManager.GPS_PROVIDER.equals(location.getProvider())?"GPS":"网络定位";
        updateLocationUi("当前位置",provider+" · "+coordinates);
        try { locationManager.removeUpdates(locationListener); } catch(Exception ignored) { }
        ioExecutor.execute(()->{
            try {
                List<Address> addresses=new Geocoder(this,Locale.CHINA).getFromLocation(location.getLatitude(),location.getLongitude(),1);
                if(addresses!=null&&!addresses.isEmpty()) {
                    Address a=addresses.get(0); String city=a.getLocality(); if(city==null)city=a.getSubAdminArea(); if(city==null)city=a.getAdminArea();
                    String district=a.getSubLocality(); String resolved=city==null?"当前位置":city+(district==null?"":" · "+district);
                    runOnUiThread(()->updateLocationUi(resolved,provider+" · "+coordinates));
                }
            } catch(Exception ignored) { }
        });
    }

    private void updateLocationUi(String name,String detail) {
        locationName=name; locationDetail=detail;
        if(locationValueView!=null)locationValueView.setText(name); if(locationFootView!=null)locationFootView.setText(detail);
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==42) {
            boolean granted=false; for(int value:grantResults)if(value==PackageManager.PERMISSION_GRANTED)granted=true;
            if(granted)startLocation(); else updateLocationUi("未授权定位","点此允许 GPS 权限");
        }
    }

    private void showHome() {
        screen="home";
        boolean compact=isCompactWidth();
        LinearLayout page=page("问心",false);
        LinearLayout welcome=new LinearLayout(this); welcome.setOrientation(LinearLayout.HORIZONTAL); welcome.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout bubble=vertical(); bubble.setGravity(Gravity.CENTER); TextView hello=tv("你好呀，我在这里\n陪你一起问心解惑～",14,INK); hello.setTypeface(FONT_LIGHT); hello.setGravity(Gravity.CENTER); hello.setLineSpacing(dp(4),1); bubble.addView(hello,new LinearLayout.LayoutParams(-1,-2));
        cardStyle(bubble,16,Color.rgb(255,252,249),LINE); welcome.addView(bubble,new LinearLayout.LayoutParams(0,dp(compact?76:80),1));
        ImageView mascot=new ImageView(this); mascot.setImageResource(cn.wenyi.iching.R.drawable.mascot); mascot.setScaleType(ImageView.ScaleType.CENTER_INSIDE); mascot.setContentDescription("问心神算子灵兽"); welcome.addView(mascot,new LinearLayout.LayoutParams(dp(compact?74:144),dp(compact?92:128)));
        page.addView(welcome);

        questionInput=new EditText(this); questionInput.setHint("请写下你想问的事"); questionInput.setTextSize(16); questionInput.setTypeface(FONT_LIGHT); questionInput.setGravity(Gravity.TOP); questionInput.setPadding(dp(18),dp(18),dp(18),dp(18));
        questionInput.setMaxLines(8); questionInput.setMinLines(compact?3:5); questionInput.setTextColor(INK); questionInput.setHintTextColor(Color.rgb(167,160,153)); questionInput.setBackground(round(Color.WHITE,18,LINE,1));
        page.addView(questionInput,new LinearLayout.LayoutParams(-1,dp(compact?142:184)));

        page.addView(label("解卦方式"));
        LinearLayout readingModes=new LinearLayout(this);readingModes.setGravity(Gravity.CENTER);
        Button quick=resultTab("快速解卦",!professionalMode);quick.setOnClickListener(v->setProfessionalMode(false));readingModes.addView(quick);
        Button professional=resultTab("专业排盘",professionalMode);professional.setOnClickListener(v->setProfessionalMode(true));readingModes.addView(professional);
        page.addView(readingModes,lp(-1,dp(52),0));
        page.addView(center(professionalMode?"自动推荐用神 · 纳甲、世应、六亲六神与旺衰":"不排纳甲盘 · 依据卦象、动爻和经典快速解读",12,MUTED),lp(-1,dp(36),4));

        page.addView(label("起卦随机源"));
        LinearLayout modes=new LinearLayout(this);modes.setGravity(Gravity.CENTER);
        Button automatic=resultTab("自动真随机",!fingerEntropyMode);automatic.setOnClickListener(v->setFingerEntropyMode(false));modes.addView(automatic);
        Button finger=resultTab("指绘起卦",fingerEntropyMode);finger.setOnClickListener(v->setFingerEntropyMode(true));modes.addView(finger);
        page.addView(modes,lp(-1,dp(52),0));

        page.addView(label("时间与地点"));
        LinearLayout time=card(); LinearLayout timeCols=new LinearLayout(this); timeCols.setOrientation(compact?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        timeCols.addView(infoColumn("◷  时间",DivinationEngine.timeText(System.currentTimeMillis()),"系统标准时间"),new LinearLayout.LayoutParams(compact?-1:0,-2,compact?0:1));
        LinearLayout location=locationColumn(); location.setOnClickListener(v->{
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) startLocation();
            else requestLocationPermission();
        });
        if(compact)timeCols.addView(dividerView(),new LinearLayout.LayoutParams(-1,dp(1)));
        timeCols.addView(location,new LinearLayout.LayoutParams(compact?-1:0,-2,compact?0:1)); time.addView(timeCols); page.addView(time);

        Button start=primary("☯  开始起卦"); start.setOnClickListener(v->startRandom()); page.addView(start,lp(-1,dp(62),12));
        TextView source=center(fingerEntropyMode?"跳过网络与硬件随机 · 由你的指绘轨迹生成":"量子真随机优先 · StrongBox 硬件真随机备用",12,MUTED); page.addView(source,lp(-1,dp(42),8));
        setPage(page,0);
    }

    private void startRandom() {
        String q=questionInput.getText().toString().trim();
        if(q.isEmpty()) { questionInput.setError("请先写下一个具体问题"); questionInput.requestFocus(); return; }
        if(q.length()>500) { questionInput.setError("问题请控制在 500 字以内"); return; }
        hideKeyboard();if(fingerEntropyMode){showFingerEntropy(q,false,null);return;}showQuantumLoading();
        String mode=professionalMode?DivinationEngine.MODE_PROFESSIONAL:DivinationEngine.MODE_QUICK;
        ioExecutor.execute(()->{
            QuantumRandomClient.CastResult result=QuantumRandomClient.cast(this,q,mode);
            runOnUiThread(()->{
                if(result.reading==null){showFingerEntropy(q,true,result.error);return;}
                current=DivinationEngine.enrich(result.reading,currentLongitude,TimeZone.getDefault().getID(),locationName);
                if(result.fallback) Toast.makeText(this,"QRandom 不可用，已切换 StrongBox 硬件真随机",Toast.LENGTH_LONG).show();
                showCasting(current);
            });
        });
    }

    private void showQuantumLoading() {
        screen="quantum"; LinearLayout page=page("起卦",true);
        Space space=new Space(this); page.addView(space,new LinearLayout.LayoutParams(1,dp(isCompactWidth()?24:72)));
        ImageView mascot=new ImageView(this); mascot.setImageResource(R.drawable.mascot); mascot.setScaleType(ImageView.ScaleType.CENTER_INSIDE); mascot.setContentDescription("神算子正在连接量子随机源"); page.addView(mascot,new LinearLayout.LayoutParams(-1,dp(isCompactWidth()?170:260)));
        TextView title=center("正在连接全球量子随机源",18,INK); title.setTypeface(FONT_MEDIUM); page.addView(title,lp(-1,dp(52),14));
        TextView detail=center("请求 18 个量子随机字节\n失败时切换 StrongBox 硬件真随机，不使用伪随机",13,MUTED); detail.setLineSpacing(dp(5),1); page.addView(detail,lp(-1,dp(70),4)); setPage(page,-1);
    }

    private void showFingerEntropy(String question,boolean automaticFallback,String detail) {
        screen="fingerEntropy";LinearLayout page=page("指绘起卦",true);
        if(automaticFallback){TextView badge=center("QRandom 与 StrongBox 不可用 · 已切换指绘熵",12,Color.WHITE);badge.setBackground(round(GOLD,14,GOLD,0));page.addView(badge,lp(-1,dp(38),4));}
        TextView title=center("把你的动作变成这一卦的随机源",18,INK);title.setTypeface(FONT_MEDIUM);page.addView(title,lp(-1,dp(52),10));
        TextView guide=center("在面板上连续、随意地画动手指\n系统采集轨迹、微小时序与触控压力，不上传轨迹",13,MUTED);guide.setLineSpacing(dp(5),1);page.addView(guide,lp(-1,dp(66),2));
        FingerEntropyView entropy=new FingerEntropyView(this);page.addView(entropy,new LinearLayout.LayoutParams(-1,dp(isCompactWidth()?230:330)));
        TextView status=center("熵采集 0% · 请开始绘制",13,JADE_DARK);page.addView(status,lp(-1,dp(46),10));
        Button finish=primary("完成指绘并生成六爻");finish.setEnabled(false);finish.setAlpha(0.42f);page.addView(finish,lp(-1,dp(60),4));
        entropy.setListener((percent,samples,ready)->{status.setText(ready?"熵采集完成 · "+samples+" 个轨迹采样":"熵采集 "+percent+"% · "+samples+" 个轨迹采样");finish.setEnabled(ready);finish.setAlpha(ready?1f:0.42f);});
        finish.setOnClickListener(v->{try{int samples=entropy.getSampleCount();long duration=entropy.getDurationMs();int[] bytes=entropy.finish(18);String mode=professionalMode?DivinationEngine.MODE_PROFESSIONAL:DivinationEngine.MODE_QUICK;current=DivinationEngine.enrich(DivinationEngine.createFromRandomBytes(question,"综合",bytes,"用户指绘熵 · 轨迹/时序/压力 "+samples+" 点 · "+duration+"ms · SHA-256 提取",mode),currentLongitude,TimeZone.getDefault().getID(),locationName);showCasting(current);}catch(Exception error){Toast.makeText(this,"指绘熵提取失败，请重新绘制",Toast.LENGTH_LONG).show();showFingerEntropy(question,automaticFallback,detail);}});
        if(automaticFallback&&detail!=null){TextView reason=center("自动随机源状态："+detail,11,MUTED);page.addView(reason,lp(-1,dp(36),8));}
        TextView source=center("来源将记录为“用户指绘熵”，不会标记成量子或硬件 TRNG",11,MUTED);page.addView(source,lp(-1,dp(42),8));setPage(page,-1);
    }

    private void showCasting(DivinationEngine.Reading reading) {
        screen="casting";
        LinearLayout page=page("起卦",true); TextView sub=center("从下往上生成六爻",14,MUTED); page.addView(sub);
        LinearLayout linesBox=vertical(); page.addView(linesBox,lp(-1,-2,20));
        for(int visual=5;visual>=0;visual--) {
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); TextView name=tv(DivinationEngine.lineName(visual),15,visual==0?GOLD:INK); row.addView(name,new LinearLayout.LayoutParams(dp(72),dp(52)));
            TextView line=tv("· · ·",25,Color.rgb(202,196,190)); line.setGravity(Gravity.CENTER); line.setTag("line"+visual); row.addView(line,new LinearLayout.LayoutParams(0,dp(52),1)); linesBox.addView(row);
        }
        TextView status=center("正在生成第 1 爻",19,GOLD); page.addView(status,lp(-1,dp(54),10));
        ProfessionalPlateEngine.Plate plate=reading.plate;String solarValue=plate==null?DivinationEngine.timeText(reading.createdAt).substring(11):plate.calendar.trueSolarTime.substring(11,16);String solarFoot=plate==null?"快速模式 · 不计算专业排盘":String.format(Locale.CHINA,"%+.1f 分钟 · %s",plate.calendar.totalCorrectionMinutes,plate.calendar.timeMode);
        boolean compact=isCompactWidth();LinearLayout facts=new LinearLayout(this); facts.setOrientation(compact?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL); facts.addView(infoCard(plate==null?"◷  标准时间":"☼  真太阳时",solarValue,solarFoot),new LinearLayout.LayoutParams(compact?-1:0,dp(compact?108:142),compact?0:1));
        Space factGap=new Space(this); facts.addView(factGap,new LinearLayout.LayoutParams(compact?1:dp(12),compact?dp(8):1));
        facts.addView(infoCard("♢  随机来源",randomSourceLabel(reading.source),reading.source),new LinearLayout.LayoutParams(compact?-1:0,dp(compact?108:142),compact?0:1)); page.addView(facts);
        TextView note=center("结果在动画开始前已确定，切换页面不会改变",12,MUTED); page.addView(note,lp(-1,dp(44),6)); setPage(page,-1);
        for(int i=0;i<6;i++) { final int index=i; handler.postDelayed(()->{
            TextView line=linesBox.findViewWithTag("line"+index); int value=reading.lines[index];
            line.setText(DivinationEngine.yang(value)?"━━━━━━━━":"━━━━  ━━━━"); line.setTextColor(DivinationEngine.moving(value)?GOLD:INK);
            status.setText(index<5?"正在生成第 "+(index+2)+" 爻":"卦象已成");
            if(index==5) handler.postDelayed(()->{ store.save(reading); showResult(reading,"卦象"); },500);
        },450L*(i+1)); }
    }

    private void showResult(DivinationEngine.Reading reading,String tab) {
        screen="result";
        if(!reading.isProfessional()&&tab.equals("排盘"))tab="卦象";
        current=reading;currentResultTab=tab;boolean startIntentAssist=shouldStartIntentAssist(reading);if(startIntentAssist){reading.intentAssistAttempted=true;intentAssistInFlightId=reading.id;store.save(reading);} LinearLayout page=page("卦象",true);
        LinearLayout hero=card(); LinearLayout diagrams=new LinearLayout(this); diagrams.setOrientation(LinearLayout.HORIZONTAL); diagrams.setGravity(Gravity.CENTER);
        diagrams.addView(hexColumn("本卦",reading,false),new LinearLayout.LayoutParams(0,-2,1)); TextView arrow=center("→",27,MUTED); diagrams.addView(arrow,new LinearLayout.LayoutParams(dp(34),dp(180)));
        diagrams.addView(hexColumn("变卦",reading,true),new LinearLayout.LayoutParams(0,-2,1)); hero.addView(diagrams);
        TextView moving=center("▰  动爻："+DivinationEngine.movingText(reading),14,GOLD); hero.addView(moving,lp(-1,dp(34),0)); page.addView(hero);
        LinearLayout tabs=new LinearLayout(this); tabs.setGravity(Gravity.CENTER); tabs.setPadding(0,dp(4),0,dp(6));
        String[] tabNames=reading.isProfessional()?new String[]{"卦象","排盘","经典"}:new String[]{"卦象","经典"};
        for(String name:tabNames) { Button b=resultTab(name,name.equals(tab)); b.setOnClickListener(v->showResult(reading,name)); tabs.addView(b); } page.addView(tabs,lp(-1,dp(58),6));
        if(tab.equals("卦象")) addOverview(page,reading); else if(tab.equals("排盘")) addPlate(page,reading); else addClassics(page,reading);
        Button copyPrompt=secondary("⧉  复制爻辞与解卦提示词");copyPrompt.setOnClickListener(v->copyExternalPrompt(reading));page.addView(copyPrompt,lp(-1,dp(52),14));
        Button explain=primary(reading.isProfessional()?"✦  请 AgentLLM 专业解卦":"✦  请 AgentLLM 快速解卦"); explain.setOnClickListener(v->beginAgentInterpretation(reading)); page.addView(explain,lp(-1,dp(60),10));
        setPage(page,-1);if(startIntentAssist)requestIntentAssist(reading);
    }

    private void addOverview(LinearLayout page,DivinationEngine.Reading r) {
        LinearLayout card=card(); card.addView(sectionTitle("问卦信息")); card.addView(body(r.question)); card.addView(divider()); card.addView(body("方式　"+(r.isProfessional()?"专业排盘 · 自动推荐用神":"快速解卦 · 不排纳甲盘")+"\n时间　"+DivinationEngine.timeText(r.createdAt)+"\n地点　"+r.locationLabel+"\n来源　"+r.source+"\n规则　"+r.ruleVersion)); page.addView(card);
        if(r.isProfessional()&&r.plate!=null)addUseGodPanel(page,r);
        LinearLayout hint=card(); hint.addView(sectionTitle("卦势提示")); hint.addView(body(DivinationEngine.coreJudgment(r))); page.addView(hint);
    }

    private void addPlate(LinearLayout page,DivinationEngine.Reading r) {
        ProfessionalPlateEngine.Plate plate=r.plate;if(plate==null){page.addView(body("专业排盘数据缺失，请重新起卦。"));return;}
        LinearLayout context=card();context.addView(sectionTitle("京房八宫纳甲"));context.addView(body("宫位　"+plate.palace+" · "+plate.palaceStage+"　宫五行 "+plate.palaceElement+"\n上下卦　"+plate.upperTrigram+plate.upperElement+" / "+plate.lowerTrigram+plate.lowerElement+"\n世爻　"+plate.shiLine+"爻　　应爻　"+plate.yingLine+"爻\n规则　"+ProfessionalPlateEngine.VERSION));page.addView(context);
        LinearLayout calendar=card();calendar.addView(sectionTitle("历法与旺衰依据"));calendar.addView(body("标准时间　"+plate.calendar.standardTime+"\n真太阳时　"+plate.calendar.trueSolarTime+String.format(Locale.CHINA,"（校正 %+.2f 分）",plate.calendar.totalCorrectionMinutes)+"\n四柱　"+plate.calendar.yearGanZhi+"年　"+plate.calendar.monthGanZhi+"月　"+plate.calendar.dayGanZhi+"日　"+plate.calendar.timeGanZhi+"时\n月建　"+plate.calendar.monthBranch+"　日辰　"+plate.calendar.dayBranch+"　旬空　"+plate.calendar.xunKong+"\n节气　"+plate.calendar.previousJie+" → "+plate.calendar.nextJie));page.addView(calendar);
        LinearLayout card=card(); card.addView(sectionTitle("六爻专业排盘（上爻在上）"));
        for(int visual=5;visual>=0;visual--) {
            ProfessionalPlateEngine.Line line=plate.lines[visual];
            boolean compact=isCompactWidth();LinearLayout row=new LinearLayout(this); row.setOrientation(compact?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0,dp(7),0,dp(7));
            TextView name=tv(DivinationEngine.lineName(visual),14,MUTED);
            TextView symbol=tv(DivinationEngine.yang(r.lines[visual])?"━━━━":"━━  ━━",19,DivinationEngine.moving(r.lines[visual])?GOLD:INK); symbol.setGravity(Gravity.CENTER);
            if(compact){LinearLayout lineHead=new LinearLayout(this);lineHead.setGravity(Gravity.CENTER_VERTICAL);lineHead.addView(name,new LinearLayout.LayoutParams(dp(46),dp(46)));lineHead.addView(symbol,new LinearLayout.LayoutParams(0,dp(46),1));row.addView(lineHead,new LinearLayout.LayoutParams(-1,dp(46)));}
            else{row.addView(name,new LinearLayout.LayoutParams(dp(46),dp(46)));row.addView(symbol,new LinearLayout.LayoutParams(dp(104),dp(46)));}
            String changed=line.moving?"\n→ "+line.changedRelative+" "+line.changedStem+line.changedBranch+line.changedElement:"";
            TextView detail=tv(line.spirit+"　"+line.relative+" "+line.stem+line.branch+line.element+(line.marker().isEmpty()?"":"　"+line.marker())+changed+"\n"+line.strengthLevel+"〔"+line.strengthScore+"〕· "+line.strengthFactors,12,INK); detail.setGravity(Gravity.CENTER_VERTICAL); row.addView(detail,new LinearLayout.LayoutParams(compact?-1:0,compact?-2:dp(line.moving?78:66),compact?0:1)); card.addView(row);
        }
        page.addView(card);addUseGodPanel(page,r);
    }

    private void addUseGodPanel(LinearLayout page,DivinationEngine.Reading r) {
        ProfessionalPlateEngine.UseGod useGod=r.plate.useGod;boolean assisting=r.id.equals(intentAssistInFlightId);String source=QuestionIntent.SOURCE_AGENT.equals(useGod.intentSource)?"AgentLLM 结构化分类":"本地结构化规则";
        LinearLayout use=card();String title=assisting?"AgentLLM 正在复核问意…":r.useGodConfirmed?"系统推荐用神 · "+useGod.primary:"待确认用神 · 初步候选 "+useGod.primary;use.addView(sectionTitle(title));
        String adopted=r.useGodManuallySelected?"用户已选择　"+r.selectedUseGod:r.useGodConfirmed?"已自动采用　"+r.selectedUseGod:"尚未确认　"+r.selectedUseGod;
        use.addView(body("问意识别　"+(r.questionIntent==null?"未识别":r.questionIntent.summary())+"\n识别来源　"+source+"　置信度 "+Math.round(useGod.confidence*100)+"%\n语义证据　"+useGod.evidence+"\n"+adopted+"　　辅看　"+useGod.secondary+"\n分析重点　"+useGod.focus+"\n落爻　"+useGod.matchingLines+"\n推荐依据　"+useGod.basis+(!r.useGodConfirmed&&!useGod.clarification.isEmpty()?"\n需要确认　"+useGod.clarification:"")));
        Button choose=secondary(r.useGodConfirmed?"调整本次用神":"确认或调整用神");choose.setOnClickListener(v->showUseGodDialog(r,null));use.addView(choose,lp(-1,dp(46),10));page.addView(use);
    }

    private void showUseGodDialog(DivinationEngine.Reading reading,Runnable afterConfirm) {
        String[] choices={"世爻","应爻","父母","兄弟","子孙","妻财","官鬼"};int checked=0;for(int i=0;i<choices.length;i++)if(choices[i].equals(reading.selectedUseGod))checked=i;
        new AlertDialog.Builder(this).setTitle(reading.useGodConfirmed?"调整本次用神":"确认本次用神后继续").setMessage(reading.plate==null?"":reading.plate.useGod.clarification).setSingleChoiceItems(choices,checked,null).setNegativeButton("取消",null).setPositiveButton("确定",(dialog,which)->{int position=((AlertDialog)dialog).getListView().getCheckedItemPosition();if(position>=0){reading.selectedUseGod=choices[position];reading.useGodConfirmed=true;reading.useGodManuallySelected=true;store.save(reading);showResult(reading,currentResultTab);if(afterConfirm!=null)afterConfirm.run();}}).show();
    }

    private void addClassics(LinearLayout page,DivinationEngine.Reading r) {
        ClassicTextRepository.ClassicText originalText=classicTexts.get(r.original.number);LinearLayout original=card(); original.addView(sectionTitle("第 "+r.original.number+" 卦 · "+r.original.name)); original.addView(body("卦辞　"+(originalText.judgment.isEmpty()?r.original.judgment:originalText.judgment)+"\n\n大象　"+originalText.greatImage)); page.addView(original);
        LinearLayout lines=card();lines.addView(sectionTitle("本卦六爻经文"));for(int visual=5;visual>=0;visual--){TextView line=body(originalText.lineTexts[visual]+(originalText.smallImages[visual].isEmpty()?"":"\n《象》曰："+originalText.smallImages[visual]));line.setTextColor(DivinationEngine.moving(r.lines[visual])?GOLD:INK);line.setPadding(0,dp(10),0,dp(10));lines.addView(line);}page.addView(lines);
        if(!r.original.code.equals(r.changed.code)) { ClassicTextRepository.ClassicText changedText=classicTexts.get(r.changed.number);LinearLayout changed=card(); changed.addView(sectionTitle("之卦 · "+r.changed.name)); changed.addView(body("卦辞　"+changedText.judgment+"\n\n大象　"+changedText.greatImage)); page.addView(changed); }
        TextView source=tv("经典版本："+ClassicTextRepository.VERSION+"\n来源："+ClassicTextRepository.SOURCE+"\n"+ClassicTextRepository.SOURCE_URL,12,MUTED); source.setPadding(dp(8),dp(6),dp(8),dp(6)); page.addView(source);
    }

    private void beginAgentInterpretation(DivinationEngine.Reading reading) {
        if(reading.id.equals(intentAssistInFlightId)){Toast.makeText(this,"AgentLLM 正在识别问意，请稍候",Toast.LENGTH_SHORT).show();return;}
        if(reading.isProfessional()&&!reading.useGodConfirmed){showUseGodDialog(reading,()->beginAgentInterpretation(reading));return;}
        if(!agentConfig.isConfigured()){showApiKeyDialog(()->requestAgentInterpretation(reading));return;} requestAgentInterpretation(reading);
    }

    private boolean shouldStartIntentAssist(DivinationEngine.Reading reading) {
        if(!reading.isProfessional()||reading.questionIntent==null||reading.intentAssistAttempted||!intentAssistEnabled||!agentConfig.isConfigured())return false;
        return reading.questionIntent.needsClarification||reading.questionIntent.confidence<0.82d;
    }

    private void requestIntentAssist(DivinationEngine.Reading reading) {
        String key=agentConfig.getApiKey();QuestionIntent local=reading.questionIntent;
        ioExecutor.execute(()->{try{QuestionIntent classified=AgentLlmClient.classifyQuestionIntent(key,reading.question,local);DivinationEngine.applyQuestionIntent(reading,classified);store.save(reading);runOnUiThread(()->{intentAssistInFlightId="";if(current!=null&&current.id.equals(reading.id)&&screen.equals("result"))showResult(reading,currentResultTab);});}
        catch(Exception error){runOnUiThread(()->{intentAssistInFlightId="";if(current!=null&&current.id.equals(reading.id)&&screen.equals("result")){Toast.makeText(this,"AgentLLM 问意识别失败，已保留本地候选，请手动确认",Toast.LENGTH_LONG).show();showResult(reading,currentResultTab);}});}});
    }

    private void requestAgentInterpretation(DivinationEngine.Reading reading) {
        showAgentLoading(reading,reading.isProfessional()?"c-iching 正在解读专业排盘…":"c-iching 正在快速解读卦象…"); String key=agentConfig.getApiKey();
        ioExecutor.execute(()->{try{AgentLlmClient.Interpretation result=AgentLlmClient.interpret(key,reading,classicTexts.get(reading.original.number));runOnUiThread(()->{currentInterpretation=result;showInterpretation(reading,result);});}
        catch(Exception error){runOnUiThread(()->showAgentError(reading,error.getMessage()==null?"AgentLLM 请求失败":error.getMessage()));}});
    }

    private void showAgentLoading(DivinationEngine.Reading reading,String status) {
        screen="agent_loading"; boolean compact=isCompactWidth();LinearLayout page=page("解卦",true); Space top=new Space(this);page.addView(top,new LinearLayout.LayoutParams(1,dp(compact?24:70)));
        FrameLayout stage=new FrameLayout(this);stage.setClipChildren(false);FrameLayout mascotBody=new FrameLayout(this);
        ImageView mascot=new ImageView(this);mascot.setImageResource(R.drawable.mascot);mascot.setScaleType(ImageView.ScaleType.CENTER_INSIDE);mascot.setContentDescription("问心灵兽正在解卦");mascotBody.addView(mascot,new FrameLayout.LayoutParams(-1,-1));
        MascotEyeGlintView eyeGlints=new MascotEyeGlintView(this);mascotBody.addView(eyeGlints,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout.LayoutParams mascotParams=new FrameLayout.LayoutParams(dp(compact?180:250),dp(compact?180:250),Gravity.CENTER);stage.addView(mascotBody,mascotParams);page.addView(stage,new LinearLayout.LayoutParams(-1,dp(compact?190:260)));
        TextView title=center(status,18,INK);title.setTypeface(FONT_MEDIUM);page.addView(title,lp(-1,dp(54),14));page.addView(center("AgentLLM · "+AgentLlmConfig.MODEL,13,MUTED),lp(-1,dp(40),2));setPage(page,-1);startAgentMascotAnimation(mascotBody,eyeGlints);
    }

    private void startAgentMascotAnimation(View body,View eyes) {
        ObjectAnimator floatY=ObjectAnimator.ofFloat(body,"translationY",dp(-8),dp(10));floatY.setDuration(1650);floatY.setRepeatCount(ValueAnimator.INFINITE);floatY.setRepeatMode(ValueAnimator.REVERSE);
        ObjectAnimator sway=ObjectAnimator.ofFloat(body,"rotation",-3.2f,3.2f);sway.setDuration(1900);sway.setRepeatCount(ValueAnimator.INFINITE);sway.setRepeatMode(ValueAnimator.REVERSE);
        ObjectAnimator breatheX=ObjectAnimator.ofFloat(body,"scaleX",0.97f,1.04f);breatheX.setDuration(1350);breatheX.setRepeatCount(ValueAnimator.INFINITE);breatheX.setRepeatMode(ValueAnimator.REVERSE);
        ObjectAnimator breatheY=ObjectAnimator.ofFloat(body,"scaleY",0.97f,1.04f);breatheY.setDuration(1350);breatheY.setRepeatCount(ValueAnimator.INFINITE);breatheY.setRepeatMode(ValueAnimator.REVERSE);
        ObjectAnimator look=ObjectAnimator.ofFloat(eyes,"translationX",dp(-5.5f),dp(5.5f));look.setDuration(950);look.setStartDelay(160);look.setRepeatCount(ValueAnimator.INFINITE);look.setRepeatMode(ValueAnimator.REVERSE);
        ObjectAnimator shimmer=ObjectAnimator.ofFloat(eyes,"alpha",0.48f,1f);shimmer.setDuration(720);shimmer.setRepeatCount(ValueAnimator.INFINITE);shimmer.setRepeatMode(ValueAnimator.REVERSE);
        agentMascotAnimator=new AnimatorSet();agentMascotAnimator.setInterpolator(new AccelerateDecelerateInterpolator());agentMascotAnimator.playTogether(floatY,sway,breatheX,breatheY,look,shimmer);agentMascotAnimator.start();
    }

    private void showAgentError(DivinationEngine.Reading reading,String message) {
        screen="agent_error"; LinearLayout page=page("解卦",true); Space top=new Space(this);page.addView(top,new LinearLayout.LayoutParams(1,dp(90)));
        page.addView(center("连接 AgentLLM 失败",20,INK),lp(-1,dp(54),10)); TextView detail=center(message,14,MUTED);detail.setLineSpacing(dp(5),1);page.addView(detail,lp(-1,dp(90),6));
        Button retry=primary("重新请求");retry.setOnClickListener(v->requestAgentInterpretation(reading));page.addView(retry,lp(-1,dp(56),18));
        Button config=secondary("配置 API Key");config.setOnClickListener(v->showApiKeyDialog(()->requestAgentInterpretation(reading)));page.addView(config,lp(-1,dp(50),10));setPage(page,-1);
    }

    private void showInterpretation(DivinationEngine.Reading r,AgentLlmClient.Interpretation interpretation) {
        screen="interpretation"; currentInterpretation=interpretation; LinearLayout page=page("解卦",true);
        LinearLayout badge=new LinearLayout(this); TextView agent=tv("◉ AgentLLM · "+AgentLlmConfig.MODEL,13,Color.WHITE); agent.setPadding(dp(13),dp(7),dp(13),dp(7)); agent.setBackground(round(JADE,18,JADE,0)); badge.addView(agent); page.addView(badge,lp(-1,-2,6));
        LinearLayout mini=card(); TextView summary=center((r.isProfessional()?"专业排盘":"快速解卦")+"\n"+r.original.name+"　→　"+r.changed.name+"\n动爻　"+DivinationEngine.movingText(r),16,INK); summary.setLineSpacing(dp(5),1); mini.addView(summary,lp(-1,dp(92),0)); page.addView(mini);
        if(!interpretation.core.isEmpty())page.addView(interpretCard("◎  核心判断",interpretation.core,JADE));
        if(!interpretation.overview.isEmpty())page.addView(interpretCard("◇  卦象总论",interpretation.overview,JADE));
        if(!interpretation.moving.isEmpty())page.addView(interpretCard("◉  动爻解析",interpretation.moving,JADE));
        if(!interpretation.trend.isEmpty())page.addView(interpretCard("↗  本卦到变卦",interpretation.trend,JADE));
        if(!interpretation.timeBasis.isEmpty())page.addView(interpretCard("◷  时间与旺衰依据",interpretation.timeBasis,GOLD));
        if(!interpretation.advice.isEmpty())page.addView(interpretCard("▽  行动建议",interpretation.advice,GOLD));
        if(!interpretation.risk.isEmpty())page.addView(interpretCard("△  风险与边界",interpretation.risk,Color.rgb(156,111,66)));
        TextView source=tv("真实解读来源：AgentLLM · "+AgentLlmConfig.MODEL+"　规则 "+r.ruleVersion,12,MUTED); source.setPadding(dp(10),dp(8),dp(10),dp(12)); page.addView(source);
        LinearLayout actions=new LinearLayout(this); Button copy=secondary("复制解读"); copy.setOnClickListener(v->copyInterpretation(interpretation)); LinearLayout.LayoutParams copyParams=new LinearLayout.LayoutParams(0,dp(48),1);copyParams.setMargins(0,0,dp(6),0);actions.addView(copy,copyParams); Button back=secondary(r.isProfessional()?"查看排盘":"查看卦象"); back.setOnClickListener(v->showResult(r,r.isProfessional()?"排盘":"卦象")); LinearLayout.LayoutParams backParams=new LinearLayout.LayoutParams(0,dp(48),1);backParams.setMargins(dp(6),0,0,0);actions.addView(back,backParams); page.addView(actions);
        LinearLayout messages=vertical();page.addView(messages);
        LinearLayout follow=card(); EditText ask=new EditText(this); ask.setHint("继续追问这次卦象…"); ask.setSingleLine(); ask.setTypeface(FONT_BODY); ask.setBackgroundColor(Color.TRANSPARENT); follow.setOrientation(LinearLayout.HORIZONTAL); follow.addView(ask,new LinearLayout.LayoutParams(0,dp(56),1)); Button send=primary("➤"); send.setOnClickListener(v->requestFollowup(r,interpretation,ask,send,messages)); follow.addView(send,new LinearLayout.LayoutParams(dp(62),dp(52))); page.addView(follow); setPage(page,-1);
    }

    private void requestFollowup(DivinationEngine.Reading reading,AgentLlmClient.Interpretation interpretation,EditText input,Button send,LinearLayout messages) {
        String question=input.getText().toString().trim();if(question.isEmpty())return;if(!agentConfig.isConfigured()){showApiKeyDialog(null);return;}
        input.setText("");send.setEnabled(false);TextView waiting=body("c-iching 正在回答…");waiting.setPadding(dp(10),dp(12),dp(10),dp(12));messages.addView(waiting);
        String key=agentConfig.getApiKey();ioExecutor.execute(()->{try{String answer=AgentLlmClient.followup(key,reading,classicTexts.get(reading.original.number),interpretation,question);runOnUiThread(()->{messages.removeView(waiting);messages.addView(interpretCard("追问 · "+question,answer,JADE));send.setEnabled(true);});}
        catch(Exception error){runOnUiThread(()->{waiting.setText(String.format(Locale.CHINA,"追问失败：%s",error.getMessage()==null?"网络错误":error.getMessage()));send.setEnabled(true);});}});
    }

    private void showApiKeyDialog(Runnable afterSave) {
        boolean configured=agentConfig.isConfigured();
        LinearLayout content=vertical();
        content.setPadding(dp(20),0,dp(20),0);
        TextView detail=body("API 地址：agentllm.linkyun.co\n默认模型：c-iching\nAPI Key 由 Android Keystore 加密保存。");
        detail.setLineSpacing(dp(4),1);content.addView(detail,lp(-1,-2,0));
        EditText input=new EditText(this);input.setHint(configured?"已配置；留空保持原 Key":"请输入 AgentLLM API Key");input.setSingleLine(true);input.setHorizontallyScrolling(true);input.setTextSize(13);input.setTypeface(FONT_BODY);input.setTextColor(INK);input.setHintTextColor(MUTED);input.setGravity(Gravity.CENTER_VERTICAL);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setPadding(dp(16),0,dp(16),0);input.setBackground(round(Color.WHITE,14,Color.rgb(210,218,213),1));
        content.addView(input,lp(-1,dp(58),16));
        TextView hint=tv("支持完整粘贴长 Key，输入内容会自动横向滚动",12,MUTED);content.addView(hint,lp(-1,dp(32),6));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("配置 AgentLLM").setView(content).setNegativeButton("取消",null).setNeutralButton("注册 API Key",null).setPositiveButton("保存并继续",null).create();
        dialog.setOnShowListener(ignored->{dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://agentllm.linkyun.co")));}catch(Exception e){Toast.makeText(this,"无法打开注册链接",Toast.LENGTH_SHORT).show();}});
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String key=input.getText().toString().trim();if(key.isEmpty()&&configured){dialog.dismiss();if(afterSave!=null)afterSave.run();return;}if(key.isEmpty()){input.setError("请输入 API Key");return;}try{agentConfig.saveApiKey(key);dialog.dismiss();Toast.makeText(this,"API Key 已安全保存",Toast.LENGTH_SHORT).show();if(afterSave!=null)afterSave.run();}catch(Exception error){input.setError("保存失败，请重试");}});
            Window window=dialog.getWindow();if(window!=null)window.setLayout(getResources().getDisplayMetrics().widthPixels-dp(24),WindowManager.LayoutParams.WRAP_CONTENT);
        });dialog.show();
    }

    private void showHistory() {
        screen="history";
        LinearLayout page=page("记录",false); List<DivinationEngine.Reading> items=store.load();
        if(items.isEmpty()) { Space top=new Space(this); page.addView(top,new LinearLayout.LayoutParams(1,dp(90))); page.addView(center("☯",50,Color.rgb(182,194,187))); page.addView(center("还没有问卦记录\n完成一次起卦后会自动保存在这里",16,MUTED),lp(-1,dp(90),10)); }
        for(DivinationEngine.Reading r:items) {
            LinearLayout card=card(); card.setOnClickListener(v->showResult(r,"卦象"));
            LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); TextView meta=tv(DivinationEngine.timeText(r.createdAt),12,JADE); header.addView(meta,new LinearLayout.LayoutParams(0,dp(36),1));
            Button delete=ghost("删除"); styleButtonText(delete,12,FONT_BODY); delete.setTextColor(Color.rgb(166,83,72)); delete.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(32,166,83,72)),round(Color.TRANSPARENT,12,Color.rgb(226,203,198),1),null));
            delete.setOnClickListener(v->{v.setFocusable(true); confirmDeleteReading(r);}); header.addView(delete,new LinearLayout.LayoutParams(dp(62),dp(34))); card.addView(header);
            TextView q=tv(r.question,16,INK); q.setTypeface(FONT_MEDIUM); q.setPadding(0,dp(8),0,dp(8)); card.addView(q); card.addView(body((r.isProfessional()?"专业排盘":"快速解卦")+"　"+r.original.name+"  →  "+r.changed.name+"　　"+DivinationEngine.movingText(r))); page.addView(card);
        }
        setPage(page,1);
    }

    private void confirmDeleteReading(DivinationEngine.Reading reading) {
        new AlertDialog.Builder(this).setTitle("删除这条问卦记录？").setMessage(reading.question+"\n\n删除后无法恢复。")
                .setNegativeButton("取消",null).setPositiveButton("删除",(dialog,which)->{store.delete(reading.id);showHistory();Toast.makeText(this,"记录已删除",Toast.LENGTH_SHORT).show();}).show();
    }

    private void showProfile() {
        screen="profile";
        LinearLayout page=page("我的",false); ImageView mascot=new ImageView(this); mascot.setImageResource(R.drawable.mascot); mascot.setScaleType(ImageView.ScaleType.CENTER_INSIDE); mascot.setContentDescription("问心神算子灵兽"); page.addView(mascot,new LinearLayout.LayoutParams(-1,dp(isCompactWidth()?145:220)));
        LinearLayout account=card(); account.addView(sectionTitle("本地模式")); account.addView(body("排盘与历史可离线使用\nAgentLLM："+(agentConfig.isConfigured()?"已配置 c-iching":"未配置 API Key"))); page.addView(account);
        LinearLayout agentSetting=setting("AgentLLM 配置",agentConfig.isConfigured()?"API Key 已加密保存 · c-iching":"未配置 · 点击输入 API Key");agentSetting.setOnClickListener(v->showApiKeyDialog(()->showProfile()));page.addView(agentSetting);
        LinearLayout intentSetting=setting("问意智能识别",intentAssistEnabled?"已开启 · 仅低置信度时发送问题文字":"已关闭 · 仅使用本地结构化规则");intentSetting.setOnClickListener(v->{intentAssistEnabled=!intentAssistEnabled;getPreferences(MODE_PRIVATE).edit().putBoolean("intentAssistEnabled",intentAssistEnabled).apply();Toast.makeText(this,intentAssistEnabled?"已开启 AgentLLM 问意辅助":"已关闭联网问意识别",Toast.LENGTH_SHORT).show();showProfile();});page.addView(intentSetting);
        page.addView(setting("默认解卦方式",professionalMode?"专业排盘 · 自动推荐用神":"快速解卦 · 不排纳甲盘"));page.addView(setting("默认起卦方式",fingerEntropyMode?"用户指绘熵 · 跳过自动随机源":"QRandom 量子真随机 · StrongBox 硬件备用")); page.addView(setting("时间与地点","真太阳时 · "+locationName)); page.addView(setting("隐私与数据","问题与记录仅存本机")); page.addView(setting("规则与版本",DivinationEngine.RULE_VERSION+" · 经典 "+ClassicTextRepository.VERSION));
        Button clear=secondary("清除全部本地记录"); clear.setTextColor(Color.rgb(160,70,62)); clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("清除记录？").setMessage("此操作无法撤销。你的问卦问题与排盘将从本机删除。")
                .setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{store.clear();Toast.makeText(this,"本地记录已清除",Toast.LENGTH_SHORT).show();}).show()); page.addView(clear,lp(-1,dp(52),14));
        TextView disclaimer=center("问心用于文化研究与自我反思\n不构成医疗、法律或投资建议",12,MUTED); page.addView(disclaimer,lp(-1,dp(64),12)); setPage(page,2);
    }

    private LinearLayout page(String title,boolean back) {
        boolean compact=isCompactWidth();LinearLayout page=vertical(); page.setPadding(dp(compact?12:18),dp(compact?4:10),dp(compact?12:18),dp(24)); LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        if(back) { Button b=ghost("‹"); b.setTextSize(36); b.setOnClickListener(v->showHome()); header.addView(b,new LinearLayout.LayoutParams(dp(52),dp(58))); }
        TextView t=tv(title,24,INK); t.setTypeface(FONT_DISPLAY); t.setLetterSpacing(0.055f); t.setGravity(back?Gravity.CENTER:Gravity.START|Gravity.CENTER_VERTICAL); header.addView(t,new LinearLayout.LayoutParams(0,dp(64),1));
        TextView archive=tv("▤",26,INK); archive.setGravity(Gravity.CENTER); archive.setOnClickListener(v->showHistory()); header.addView(archive,new LinearLayout.LayoutParams(dp(48),dp(58))); page.addView(header); return page;
    }

    private void setPage(LinearLayout page,int activeNav) {
        if(agentMascotAnimator!=null){agentMascotAnimator.cancel();agentMascotAnimator=null;}
        LinearLayout root=vertical(); root.setBackgroundColor(IVORY); ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(page); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(activeNav>=0) {
            LinearLayout nav=new LinearLayout(this); nav.setGravity(Gravity.CENTER); nav.setPadding(dp(12),dp(4),dp(12),dp(6)); nav.setBackgroundColor(Color.argb(245,255,255,255));
            String[] labels={"☯\n问卦","▤\n记录","♙\n我的"}; for(int i=0;i<3;i++){ final int index=i; Button b=ghost(labels[i]); b.setTextSize(12); b.setTypeface(i==activeNav?FONT_MEDIUM:FONT_BODY); b.setTextColor(i==activeNav?JADE:INK); b.setOnClickListener(v->{if(index==0)showHome();else if(index==1)showHistory();else showProfile();}); nav.addView(b,new LinearLayout.LayoutParams(0,dp(70),1)); } root.addView(nav);
        }
        root.setOnApplyWindowInsetsListener((view,insets)->{
            view.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom()); return insets;
        });
        content=root; setContentView(root); root.requestApplyInsets();
    }

    private LinearLayout hexColumn(String title,DivinationEngine.Reading r,boolean changed) {
        LinearLayout column=vertical(); TextView t=center(title,14,INK); t.setTypeface(FONT_LIGHT); column.addView(t,lp(-1,dp(34),0)); HexagramView hex=new HexagramView(this); hex.setLines(r.lines,changed); column.addView(hex,new LinearLayout.LayoutParams(-1,dp(156))); TextView name=center(changed?r.changed.name:r.original.name,17,INK); name.setTypeface(FONT_MEDIUM); column.addView(name,lp(-1,dp(40),0)); return column;
    }
    private LinearLayout interpretCard(String title,String text,int accent) { LinearLayout card=card(); TextView h=tv(title,15,accent); h.setTypeface(FONT_MEDIUM); h.setLetterSpacing(0.025f); card.addView(h); TextView b=body(""); b.setText(MarkdownRenderer.render(this,text,INK,accent,MUTED)); b.setMovementMethod(LinkMovementMethod.getInstance()); b.setLinksClickable(true); b.setHighlightColor(Color.TRANSPARENT); b.setPadding(0,dp(10),0,0); card.addView(b); return card; }
    private LinearLayout setting(String title,String value) { LinearLayout card=card(); card.setOrientation(LinearLayout.HORIZONTAL); LinearLayout text=vertical(); text.addView(tv(title,16,INK)); text.addView(tv(value,13,MUTED)); card.addView(text,new LinearLayout.LayoutParams(0,dp(58),1)); card.addView(center("›",25,Color.rgb(174,164,153)),new LinearLayout.LayoutParams(dp(30),dp(58))); return card; }
    private LinearLayout infoColumn(String title,String value,String foot) { LinearLayout c=vertical(); c.setPadding(dp(10),dp(8),dp(10),dp(8)); c.addView(tv(title,13,MUTED)); TextView v=tv(value,15,INK); v.setPadding(0,dp(10),0,dp(4)); c.addView(v); c.addView(tv(foot,11,MUTED)); return c; }
    private LinearLayout locationColumn() { LinearLayout c=vertical(); c.setPadding(dp(10),dp(8),dp(10),dp(8)); c.addView(tv("⌖  地点",13,MUTED)); locationValueView=tv(locationName,15,INK); locationValueView.setPadding(0,dp(10),0,dp(4)); c.addView(locationValueView); locationFootView=tv(locationDetail,11,MUTED); c.addView(locationFootView); return c; }
    private String randomSourceLabel(String source) { if(source==null)return "来源未知";if(source.contains("QRandom"))return "量子真随机";if(source.contains("StrongBox"))return "硬件真随机";if(source.contains("用户指绘熵"))return "用户指绘熵";if(source.contains("安全随机数"))return "历史安全随机";return "随机源"; }
    private LinearLayout infoCard(String title,String value,String foot) { LinearLayout c=infoColumn(title,value,foot); cardStyle(c,14,Color.WHITE,LINE); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(136),1); p.setMargins(dp(4),0,dp(4),0); c.setLayoutParams(p); return c; }
    private LinearLayout card() { LinearLayout c=vertical(); c.setPadding(dp(16),dp(15),dp(16),dp(15)); cardStyle(c,16,Color.argb(238,255,255,255),LINE); LinearLayout.LayoutParams p=lp(-1,-2,10); c.setLayoutParams(p); return c; }
    private void cardStyle(View view,float radius,int fill,int stroke) { view.setBackground(round(fill,radius,stroke,1)); }
    private GradientDrawable round(int color,float radius,int strokeColor,int strokeWidth) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); if(strokeWidth>0)d.setStroke(dp(strokeWidth),strokeColor); return d; }
    private Button primary(String text) { Button b=new Button(this); styleButtonText(b,16,FONT_MEDIUM); b.setText(text); b.setTextColor(Color.WHITE); b.setGravity(Gravity.CENTER); b.setBackground(round(JADE,16,JADE_DARK,0)); return b; }
    private Button secondary(String text) { Button b=new Button(this); styleButtonText(b,14,FONT_BODY); b.setText(text); b.setTextColor(INK); b.setBackground(round(Color.WHITE,15,LINE,1)); return b; }
    private Button ghost(String text) { Button b=new Button(this); styleButtonText(b,14,FONT_BODY); b.setText(text); b.setTextColor(INK); b.setBackgroundColor(Color.TRANSPARENT); b.setPadding(0,0,0,0); return b; }
    private Button chip(String name,boolean selected) { Button b=new Button(this); styleButtonText(b,13,selected?FONT_MEDIUM:FONT_BODY); b.setText(name); b.setTextColor(selected?Color.WHITE:INK); b.setBackground(round(selected?JADE:Color.TRANSPARENT,22,selected?JADE:LINE,1)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1); p.setMargins(dp(3),0,dp(3),0); b.setLayoutParams(p); b.setOnClickListener(v->{selectedCategory=name; showHomeWithQuestion(name);}); return b; }
    private Button resultTab(String name,boolean selected) {
        Button b=new Button(this); styleButtonText(b,14,selected?FONT_MEDIUM:FONT_BODY); b.setText(name); b.setTextColor(selected?Color.WHITE:Color.rgb(74,71,67));
        GradientDrawable shape;
        if(selected) { shape=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{JADE_DARK,JADE,Color.rgb(102,164,133)}); shape.setCornerRadius(dp(15)); }
        else { shape=round(Color.rgb(255,254,252),15,Color.rgb(224,218,212),1); }
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(selected?Color.argb(48,255,255,255):Color.argb(36,79,141,112)),shape,null));
        b.setElevation(dp(selected?4:1));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1); p.setMargins(dp(4),0,dp(4),0); b.setLayoutParams(p); return b;
    }
    private void showHomeWithQuestion(String category) { String draft=questionInput==null?"":questionInput.getText().toString(); selectedCategory=category; showHome(); questionInput.setText(draft); }
    private void setFingerEntropyMode(boolean enabled) { String draft=questionInput==null?"":questionInput.getText().toString();fingerEntropyMode=enabled;getPreferences(MODE_PRIVATE).edit().putBoolean("fingerEntropyMode",enabled).apply();showHome();questionInput.setText(draft); }
    private void setProfessionalMode(boolean enabled) { String draft=questionInput==null?"":questionInput.getText().toString();professionalMode=enabled;getPreferences(MODE_PRIVATE).edit().putBoolean("professionalMode",enabled).apply();showHome();questionInput.setText(draft); }
    private TextView label(String text) { TextView v=tv(text,13,INK); v.setTypeface(FONT_MEDIUM); v.setLetterSpacing(0.025f); v.setPadding(dp(2),dp(17),0,dp(9)); return v; }
    private TextView sectionTitle(String text) { TextView v=tv(text,16,INK); v.setTypeface(FONT_MEDIUM); v.setLetterSpacing(0.025f); return v; }
    private TextView body(String text) { TextView v=tv(text,14,INK); v.setTypeface(FONT_LIGHT); v.setLineSpacing(dp(5),1); return v; }
    private TextView divider() { TextView v=new TextView(this); v.setBackgroundColor(LINE); v.setHeight(dp(1)); LinearLayout.LayoutParams p=lp(-1,dp(1),12); v.setLayoutParams(p); return v; }
    private TextView center(String text,float size,int color) { TextView v=tv(text,size,color); v.setGravity(Gravity.CENTER); return v; }
    private TextView tv(String text,float size,int color) { TextView v=new TextView(this); v.setText(text); v.setTextSize(size); v.setTextColor(color); v.setTypeface(FONT_BODY); v.setElegantTextHeight(true); v.setIncludeFontPadding(false); return v; }
    private void styleButtonText(Button b,float size,Typeface face) { b.setTextSize(size); b.setTypeface(face); b.setAllCaps(false); b.setIncludeFontPadding(false); b.setLetterSpacing(0.015f); b.setStateListAnimator(null); b.setMinHeight(0); b.setMinWidth(0); }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout.LayoutParams lp(int w,int h,int top) { LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h); p.setMargins(0,dp(top),0,0); return p; }
    private View dividerView() { View v=new View(this); v.setBackgroundColor(LINE); return v; }
    private int dp(float value) { return (int)(value*getResources().getDisplayMetrics().density+0.5f); }
    private boolean isCompactWidth() { int widthDp=getResources().getConfiguration().screenWidthDp;int heightDp=getResources().getConfiguration().screenHeightDp;return widthDp<=300||(widthDp<=400&&heightDp<=600); }
    private void hideKeyboard() { ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(questionInput.getWindowToken(),0); }
    private void copyReading(DivinationEngine.Reading r) { String text=r.question+"\n"+r.original.name+" → "+r.changed.name+"\n"+DivinationEngine.movingText(r)+"\n"+DivinationEngine.coreJudgment(r); ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("问心解卦",text)); Toast.makeText(this,"已复制摘要",Toast.LENGTH_SHORT).show(); }
    private void copyExternalPrompt(DivinationEngine.Reading reading) { ClassicTextRepository.ClassicText original=classicTexts.get(reading.original.number);ClassicTextRepository.ClassicText changed=reading.original.code.equals(reading.changed.code)?null:classicTexts.get(reading.changed.number);String prompt=ExternalInterpretationPrompt.build(reading,original,changed);((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("问心六爻解卦提示词",prompt));Toast.makeText(this,"爻辞与解卦提示词已复制",Toast.LENGTH_SHORT).show(); }
    private void copyInterpretation(AgentLlmClient.Interpretation interpretation){((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("AgentLLM 解卦",interpretation.raw));Toast.makeText(this,"已复制真实解读",Toast.LENGTH_SHORT).show();}

    @Override public void onBackPressed() { showHome(); }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out); out.putString("screen",screen); out.putString("category",selectedCategory);out.putBoolean("fingerEntropyMode",fingerEntropyMode);out.putBoolean("professionalMode",professionalMode);
        out.putString("locationName",locationName); out.putString("locationDetail",locationDetail);out.putDouble("longitude",currentLongitude);out.putDouble("latitude",currentLatitude);
        if(questionInput!=null) out.putString("draft",questionInput.getText().toString());
        if(current!=null) try { out.putString("reading",current.toJson().toString()); } catch(Exception ignored) { }
        if(currentInterpretation!=null)try{out.putString("interpretation",currentInterpretation.toJson().toString());}catch(Exception ignored){}
    }

    @Override protected void onDestroy() { if(agentMascotAnimator!=null)agentMascotAnimator.cancel();handler.removeCallbacksAndMessages(null); try{locationManager.removeUpdates(locationListener);}catch(Exception ignored){} ioExecutor.shutdownNow(); super.onDestroy(); }
}
