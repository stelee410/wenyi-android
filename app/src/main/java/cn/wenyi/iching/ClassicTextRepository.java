package cn.wenyi.iching;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Offline, source-attributed Zhouyi classic corpus. */
final class ClassicTextRepository {
    static final String VERSION="wikisource-zhouyi-2026-cc-by-sa-4.0";
    static final String SOURCE="维基文库《周易》· 经文与象传";
    static final String SOURCE_URL="https://zh.wikisource.org/zh-hans/周易";
    private final Context context;private final Map<Integer,ClassicText> cache=new LinkedHashMap<>();private Map<Integer,String> judgments;

    ClassicTextRepository(Context context){this.context=context.getApplicationContext();}

    ClassicText get(int sequence) {
        if(cache.containsKey(sequence))return cache.get(sequence);
        ClassicText text=new ClassicText();
        try {
            ensureJudgments();text.judgment=judgments.getOrDefault(sequence,"");
            JSONArray lines=new JSONArray(read(yaociFile(sequence)));for(int i=0;i<lines.length();i++){JSONObject row=lines.getJSONObject(i);if(row.getInt("hexagram_seq")==sequence){int position=row.getInt("position");if(position>=1&&position<=6)text.lineTexts[position-1]=row.optString("text");}}
            JSONArray images=new JSONArray(read(xiangFile(sequence)));for(int i=0;i<images.length();i++){JSONObject row=images.getJSONObject(i);if(row.getInt("hexagram_seq")==sequence){text.greatImage=row.optString("daxiang");JSONArray small=row.optJSONArray("xiaoxiang");if(small!=null)for(int j=0;j<small.length();j++){JSONObject item=small.getJSONObject(j);int position=item.optInt("position");if(position>=1&&position<=6)text.smallImages[position-1]=item.optString("text");}}}
        } catch(Exception error){text.loadError=error.getClass().getSimpleName();}
        cache.put(sequence,text);return text;
    }

    private void ensureJudgments() throws Exception {if(judgments!=null)return;judgments=new LinkedHashMap<>();JSONArray data=new JSONArray(read("classics/guaci.json"));for(int i=0;i<data.length();i++){JSONObject row=data.getJSONObject(i);judgments.put(row.getInt("hexagram_seq"),row.optString("text"));}}
    private String yaociFile(int seq){int start=((seq-1)/16)*16+1;return String.format("classics/yaoci_%02d_%02d.json",start,start+15);}
    private String xiangFile(int seq){int start=((seq-1)/8)*8+1;return String.format("classics/xiang_%02d_%02d.json",start,start+7);}
    private String read(String path)throws Exception{try(InputStream input=context.getAssets().open(path);ByteArrayOutputStream output=new ByteArrayOutputStream()){byte[] buffer=new byte[8192];int count;while((count=input.read(buffer))!=-1)output.write(buffer,0,count);return output.toString(StandardCharsets.UTF_8.name());}}

    static final class ClassicText {String judgment="",greatImage="",loadError="";final String[] lineTexts={"","","","","",""};final String[] smallImages={"","","","","",""};}
}
