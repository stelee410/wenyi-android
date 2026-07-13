package cn.wenyi.iching;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

final class QuantumRandomClient {
    private static final String ENDPOINT="https://qrandom.io/api/random/ints?min=0&max=255&n=18";
    static final class CastResult {
        final DivinationEngine.Reading reading; final boolean fallback; final String error;
        CastResult(DivinationEngine.Reading reading,boolean fallback,String error){this.reading=reading;this.fallback=fallback;this.error=error;}
    }

    static CastResult cast(Context context,String question,String interpretationMode) {
        HttpsURLConnection connection=null;
        try {
            connection=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
            connection.setRequestMethod("GET"); connection.setConnectTimeout(6000); connection.setReadTimeout(6000);
            connection.setRequestProperty("Accept","application/json"); connection.setRequestProperty("User-Agent","WenXin-Android/0.3");
            if(connection.getResponseCode()!=200) throw new IllegalStateException("HTTP "+connection.getResponseCode());
            StringBuilder body=new StringBuilder();
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                String line; while((line=reader.readLine())!=null) body.append(line);
            }
            JSONObject json=new JSONObject(body.toString()); JSONArray numbers=json.getJSONArray("numbers");
            if(numbers.length()!=18||json.optString("signature").isEmpty()||json.optString("id").isEmpty()) throw new IllegalStateException("量子源响应校验失败");
            int[] bytes=new int[18]; for(int i=0;i<18;i++){bytes[i]=numbers.getInt(i);if(bytes[i]<0||bytes[i]>255)throw new IllegalStateException("随机字节越界");}
            DivinationEngine.Reading reading=DivinationEngine.createFromRandomBytes(question,"综合",bytes,"量子真随机 · QRandom（18 字节，签名响应已校验）",interpretationMode);
            return new CastResult(reading,false,null);
        } catch(Exception quantumError) {
            try {
                HardwareRandomSource.Result hardware=HardwareRandomSource.read(context,18);
                DivinationEngine.Reading reading=DivinationEngine.createFromRandomBytes(question,"综合",hardware.bytes,hardware.source+"（QRandom 不可用）",interpretationMode);
                return new CastResult(reading,true,"QRandom："+quantumError.getClass().getSimpleName());
            } catch(Exception hardwareError) {
                return new CastResult(null,true,"QRandom："+quantumError.getClass().getSimpleName()+"；StrongBox："+hardwareError.getClass().getSimpleName());
            }
        } finally { if(connection!=null) connection.disconnect(); }
    }
}
