package cn.wenyi.iching;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

final class ReadingStore {
    private static final String FILE = "wenyi_readings";
    private static final String KEY = "items";
    private final SharedPreferences preferences;
    ReadingStore(Context context) { preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    List<DivinationEngine.Reading> load() {
        List<DivinationEngine.Reading> items = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(preferences.getString(KEY, "[]"));
            for (int i=0;i<array.length();i++) items.add(DivinationEngine.Reading.fromJson(array.getJSONObject(i)));
        } catch (Exception ignored) { }
        return items;
    }

    void save(DivinationEngine.Reading reading) {
        List<DivinationEngine.Reading> current = load(); current.removeIf(item -> item.id.equals(reading.id)); current.add(0, reading);
        JSONArray array = new JSONArray();
        for (DivinationEngine.Reading item : current) try { array.put(item.toJson()); } catch (Exception ignored) { }
        preferences.edit().putString(KEY, array.toString()).apply();
    }

    void delete(String readingId) {
        List<DivinationEngine.Reading> current=load(); current.removeIf(item->item.id.equals(readingId));
        JSONArray array=new JSONArray();
        for(DivinationEngine.Reading item:current) try{array.put(item.toJson());}catch(Exception ignored){}
        preferences.edit().putString(KEY,array.toString()).apply();
    }

    void clear() { preferences.edit().clear().apply(); }
}
