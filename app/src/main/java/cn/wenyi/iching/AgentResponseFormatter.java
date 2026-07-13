package cn.wenyi.iching;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;

/** Converts schema-valid but nested LLM JSON values into readable Android card text. */
final class AgentResponseFormatter {
    private AgentResponseFormatter() { }

    static String text(Object value) {
        return format(normalize(value), 0).trim();
    }

    private static Object normalize(Object value) {
        if (value == null || value == JSONObject.NULL) return "";
        if (!(value instanceof String)) return value;
        String text = stripFence(((String) value).trim());
        if ((text.startsWith("{") && text.endsWith("}")) ||
                (text.startsWith("[") && text.endsWith("]"))) {
            try {
                return text.startsWith("{") ? new JSONObject(text) : new JSONArray(text);
            } catch (Exception ignored) { }
        }
        return text;
    }

    private static String format(Object value, int depth) {
        value = normalize(value);
        if (value instanceof JSONObject) return formatObject((JSONObject) value, depth);
        if (value instanceof JSONArray) return formatArray((JSONArray) value, depth);
        return String.valueOf(value).trim();
    }

    private static String formatObject(JSONObject object, int depth) {
        StringBuilder out = new StringBuilder();
        Iterator<String> keys = object.keys();
        while (keys.hasNext()) {
            String originalKey = keys.next();
            String key = humanKey(originalKey);
            Object child = normalize(object.opt(originalKey));
            if (child == null || child == JSONObject.NULL) child = "";
            appendObjectEntry(out, key, child, depth);
        }
        return out.toString().trim();
    }

    private static void appendObjectEntry(StringBuilder out, String key, Object child, int depth) {
        if (out.length() > 0) out.append('\n');
        String prefix = depth == 0 ? "" : "• ";
        if (child instanceof JSONObject || child instanceof JSONArray) {
            out.append(prefix).append(key);
            String nested = format(child, depth + 1);
            if (!nested.isEmpty()) out.append('\n').append(indent(nested));
        } else {
            String text = displayValue(child);
            out.append(prefix).append(key);
            if (!text.isEmpty()) out.append("：").append(text);
        }
    }

    private static String formatArray(JSONArray array, int depth) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < array.length(); i++) {
            Object child = normalize(array.opt(i));
            String formatted = format(child, depth + 1);
            if (formatted.isEmpty()) continue;
            if (out.length() > 0) out.append('\n');
            if (child instanceof JSONObject || child instanceof JSONArray) {
                out.append("• ").append(formatted.replace("\n", "\n  "));
            } else {
                out.append("• ").append(formatted);
            }
        }
        return out.toString();
    }

    private static String indent(String text) {
        return "  " + text.replace("\n", "\n  ");
    }

    private static String humanKey(String key) {
        switch (key) {
            case "fact": return "排盘事实";
            case "facts": return "排盘事实";
            case "calendar": return "历法";
            case "year_ganzhi": return "年柱";
            case "month_ganzhi": return "月柱";
            case "day_ganzhi": return "日柱";
            case "time_ganzhi": return "时柱";
            case "month_branch": return "月建";
            case "day_branch": return "日辰";
            case "xun_kong": return "旬空";
            case "use_god": return "用神";
            case "use_god_line": return "用神爻";
            case "shi_line": return "世爻";
            case "ying_line": return "应爻";
            case "notable_line": return "重点爻";
            case "position": return "爻位";
            case "six_relative": return "六亲";
            case "six_spirit": return "六神";
            case "heavenly_stem": return "天干";
            case "earthly_branch": return "地支";
            case "element": return "五行";
            case "moving": return "是否发动";
            case "changed_line": return "变爻";
            case "strength_level": return "旺衰";
            case "strength_score": return "旺衰分";
            case "strength_factors": return "旺衰依据";
            case "interpretation": return "解读";
            case "basis": return "依据";
            case "conclusion": return "结论";
            case "suggestion": return "建议";
            case "line": return "爻位";
            case "evidence": return "对应字段";
            default: return key.replace('_', ' ').trim();
        }
    }

    private static String displayValue(Object value) {
        if (value instanceof Boolean) return (Boolean) value ? "是" : "否";
        return String.valueOf(value).trim();
    }

    private static String stripFence(String text) {
        if (!text.startsWith("```")) return text;
        int firstLine = text.indexOf('\n');
        if (firstLine >= 0) text = text.substring(firstLine + 1);
        if (text.endsWith("```")) text = text.substring(0, text.length() - 3);
        return text.trim();
    }
}
