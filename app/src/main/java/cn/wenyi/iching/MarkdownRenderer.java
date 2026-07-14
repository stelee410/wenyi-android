package cn.wenyi.iching;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.LeadingMarginSpan;
import android.text.style.QuoteSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lightweight Markdown renderer for AgentLLM responses. */
final class MarkdownRenderer {
    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.+)$");
    private static final Pattern BULLET = Pattern.compile("^\\s*[-+*]\\s+(.+)$");
    private static final Pattern ORDERED = Pattern.compile("^\\s*(\\d+)[.)]\\s+(.+)$");
    private static final Pattern QUOTE = Pattern.compile("^\\s*>\\s?(.*)$");
    private static final Pattern RULE = Pattern.compile("^\\s{0,3}([-*_])(?:\\s*\\1){2,}\\s*$");

    private MarkdownRenderer() { }

    static Spannable render(Context context, String markdown, int textColor, int accentColor, int mutedColor) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        String source = markdown == null ? "" : markdown.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = source.split("\n", -1);
        boolean fencedCode = false;
        int codeStart = -1;

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("```")) {
                if (!fencedCode) {
                    fencedCode = true;
                    codeStart = out.length();
                } else {
                    styleCodeBlock(out, codeStart, out.length(), context, textColor);
                    fencedCode = false;
                    codeStart = -1;
                }
                continue;
            }

            int paragraphStart = out.length();
            if (fencedCode) {
                out.append(line);
            } else {
                Matcher heading = HEADING.matcher(line);
                Matcher bullet = BULLET.matcher(line);
                Matcher ordered = ORDERED.matcher(line);
                Matcher quote = QUOTE.matcher(line);
                if (heading.matches()) {
                    appendInline(out, heading.group(2), textColor, accentColor);
                    int end = out.length();
                    out.setSpan(new StyleSpan(Typeface.BOLD), paragraphStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new RelativeSizeSpan(headingScale(heading.group(1).length())), paragraphStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new ForegroundColorSpan(accentColor), paragraphStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (bullet.matches()) {
                    out.append("•  ");
                    appendInline(out, bullet.group(1), textColor, accentColor);
                    out.setSpan(new LeadingMarginSpan.Standard(dp(context, 4), dp(context, 18)), paragraphStart, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (ordered.matches()) {
                    out.append(ordered.group(1)).append(".  ");
                    appendInline(out, ordered.group(2), textColor, accentColor);
                    out.setSpan(new LeadingMarginSpan.Standard(dp(context, 4), dp(context, 18)), paragraphStart, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (quote.matches()) {
                    appendInline(out, quote.group(1), textColor, accentColor);
                    int end = out.length();
                    out.setSpan(new QuoteSpan(accentColor), paragraphStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new ForegroundColorSpan(mutedColor), paragraphStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (RULE.matcher(line).matches()) {
                    out.append("────────────");
                    out.setSpan(new ForegroundColorSpan(mutedColor), paragraphStart, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else {
                    appendInline(out, line, textColor, accentColor);
                }
            }
            if (out.length() == 0 || out.charAt(out.length() - 1) != '\n') out.append('\n');
        }

        if (fencedCode) styleCodeBlock(out, codeStart, out.length(), context, textColor);
        while (out.length() > 0 && out.charAt(out.length() - 1) == '\n') out.delete(out.length() - 1, out.length());
        return out;
    }

    private static void appendInline(SpannableStringBuilder out, String text, int textColor, int accentColor) {
        int position = 0;
        while (position < text.length()) {
            InlineToken token = nextToken(text, position);
            if (token == null) {
                out.append(text, position, text.length());
                return;
            }
            if (token.start > position) out.append(text, position, token.start);
            int start = out.length();
            out.append(token.label);
            int end = out.length();
            switch (token.kind) {
                case BOLD:
                    out.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                case ITALIC:
                    out.setSpan(new StyleSpan(Typeface.ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                case STRIKE:
                    out.setSpan(new StrikethroughSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                case CODE:
                    out.setSpan(new TypefaceSpan("monospace"), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new BackgroundColorSpan(Color.argb(20, Color.red(textColor), Color.green(textColor), Color.blue(textColor))), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                case LINK:
                    out.setSpan(new URLSpan(token.target), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new ForegroundColorSpan(accentColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
            }
            position = token.end;
        }
    }

    private static InlineToken nextToken(String text, int from) {
        InlineToken best = null;
        best = earlier(best, paired(text, from, "**", "**", Kind.BOLD));
        best = earlier(best, paired(text, from, "__", "__", Kind.BOLD));
        best = earlier(best, paired(text, from, "~~", "~~", Kind.STRIKE));
        best = earlier(best, paired(text, from, "`", "`", Kind.CODE));
        best = earlier(best, link(text, from));
        best = earlier(best, emphasis(text, from, '*'));
        best = earlier(best, emphasis(text, from, '_'));
        return best;
    }

    private static InlineToken paired(String text, int from, String open, String close, Kind kind) {
        int start = text.indexOf(open, from);
        if (start < 0) return null;
        int contentStart = start + open.length();
        int endMarker = text.indexOf(close, contentStart);
        if (endMarker <= contentStart) return null;
        return new InlineToken(start, endMarker + close.length(), text.substring(contentStart, endMarker), null, kind);
    }

    private static InlineToken emphasis(String text, int from, char marker) {
        int start = text.indexOf(marker, from);
        while (start >= 0) {
            boolean doubled = (start + 1 < text.length() && text.charAt(start + 1) == marker) || (start > 0 && text.charAt(start - 1) == marker);
            boolean withinWord = marker == '_' && start > 0 && start + 1 < text.length() && Character.isLetterOrDigit(text.charAt(start - 1)) && Character.isLetterOrDigit(text.charAt(start + 1));
            if (!doubled && !withinWord) {
                int end = text.indexOf(marker, start + 1);
                if (end > start + 1) return new InlineToken(start, end + 1, text.substring(start + 1, end), null, Kind.ITALIC);
            }
            start = text.indexOf(marker, start + 1);
        }
        return null;
    }

    private static InlineToken link(String text, int from) {
        int start = text.indexOf('[', from);
        while (start >= 0) {
            int labelEnd = text.indexOf("](", start + 1);
            int targetEnd = labelEnd < 0 ? -1 : text.indexOf(')', labelEnd + 2);
            if (labelEnd > start + 1 && targetEnd > labelEnd + 2) {
                String target = text.substring(labelEnd + 2, targetEnd).trim();
                if (target.startsWith("https://") || target.startsWith("http://")) {
                    return new InlineToken(start, targetEnd + 1, text.substring(start + 1, labelEnd), target, Kind.LINK);
                }
            }
            start = text.indexOf('[', start + 1);
        }
        return null;
    }

    private static InlineToken earlier(InlineToken current, InlineToken candidate) {
        if (candidate == null) return current;
        return current == null || candidate.start < current.start ? candidate : current;
    }

    private static void styleCodeBlock(SpannableStringBuilder out, int start, int end, Context context, int textColor) {
        if (start < 0 || end <= start) return;
        out.setSpan(new TypefaceSpan("monospace"), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        out.setSpan(new BackgroundColorSpan(Color.argb(18, Color.red(textColor), Color.green(textColor), Color.blue(textColor))), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        out.setSpan(new LeadingMarginSpan.Standard(dp(context, 12)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static float headingScale(int level) {
        if (level == 1) return 1.38f;
        if (level == 2) return 1.25f;
        if (level == 3) return 1.14f;
        return 1.05f;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private enum Kind { BOLD, ITALIC, STRIKE, CODE, LINK }

    private static final class InlineToken {
        final int start;
        final int end;
        final String label;
        final String target;
        final Kind kind;

        InlineToken(int start, int end, String label, String target, Kind kind) {
            this.start = start;
            this.end = end;
            this.label = label;
            this.target = target;
            this.kind = kind;
        }
    }
}
