package local.piremote;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.QuoteSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Markdown the models write, as styled text: headings, lists, quotes,
 * rules, code blocks, and inline **bold**, *italic*, ***both***, `code`,
 * ~~struck~~ and [links](url). Anything else stays as written.
 */
final class Markdown {
    private static final int CODE_BACKGROUND = 0x26808080;
    private static final Pattern FENCE = Pattern.compile("^\\s*(```|~~~).*$");
    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*?)\\s*#*\\s*$");
    private static final Pattern BULLET = Pattern.compile("^(\\s*)[-*+]\\s+(.*)$");
    private static final Pattern NUMBERED = Pattern.compile("^(\\s*)(\\d+[.)])\\s+(.*)$");
    private static final Pattern QUOTE = Pattern.compile("^\\s*>\\s?(.*)$");
    private static final Pattern RULE = Pattern.compile("^\\s*([-*_])(\\s*\\1){2,}\\s*$");
    /** Inline marks, the longest first; group numbers are used below. */
    private static final Pattern INLINE = Pattern.compile(
            "(`+)(.+?)\\1"                                   // 1, 2: code
            + "|\\*\\*\\*(\\S(?:.*?\\S)?)\\*\\*\\*"            // 3: bold italic
            + "|\\*\\*(\\S(?:.*?\\S)?)\\*\\*"                  // 4: bold
            + "|(?<![\\w])__(\\S(?:.*?\\S)?)__(?![\\w])"       // 5: bold
            + "|\\*(\\S(?:.*?\\S)?)\\*"                        // 6: italic
            + "|(?<![\\w])_(\\S(?:.*?\\S)?)_(?![\\w])"         // 7: italic
            + "|~~(\\S(?:.*?\\S)?)~~"                          // 8: struck
            + "|\\[([^\\]]+)\\]\\(([^)\\s]+)\\)");             // 9, 10: link

    private Markdown() {
    }

    static CharSequence render(String text) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        String[] lines = text.split("\n", -1);
        boolean inCode = false;
        int codeStart = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (FENCE.matcher(line).matches()) {
                if (inCode) {
                    trimNewline(out);
                    code(out, codeStart);
                } else {
                    codeStart = out.length();
                }
                inCode = !inCode;
                if (!inCode && i < lines.length - 1) {
                    out.append('\n');
                }
                continue;
            }
            if (inCode) {
                out.append(line).append('\n');
                continue;
            }
            line(out, line);
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        if (inCode) {
            // Still streaming: the block so far.
            trimNewline(out);
            code(out, codeStart);
        }
        return out;
    }

    private static void line(SpannableStringBuilder out, String line) {
        Matcher m;
        int start = out.length();
        if ((m = HEADING.matcher(line)).matches()) {
            inline(out, m.group(2));
            float[] sizes = {1.35f, 1.25f, 1.15f, 1.05f, 1f, 1f};
            out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            out.setSpan(new RelativeSizeSpan(sizes[m.group(1).length() - 1]), start, out.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (RULE.matcher(line).matches()) {
            out.append("──────────");
        } else if ((m = BULLET.matcher(line)).matches()) {
            out.append(indent(m.group(1))).append("•  ");
            inline(out, m.group(2));
        } else if ((m = NUMBERED.matcher(line)).matches()) {
            out.append(indent(m.group(1))).append(m.group(2)).append("  ");
            inline(out, m.group(3));
        } else if ((m = QUOTE.matcher(line)).matches()) {
            inline(out, m.group(1));
            out.setSpan(new QuoteSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
            inline(out, line);
        }
    }

    private static String indent(String spaces) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < spaces.length() / 2; i++) {
            out.append("    ");
        }
        return out.toString();
    }

    private static void inline(SpannableStringBuilder out, String text) {
        Matcher m = INLINE.matcher(text);
        int last = 0;
        while (m.find()) {
            out.append(text, last, m.start());
            int start = out.length();
            if (m.group(2) != null) {
                out.append(m.group(2).trim());
                code(out, start);
            } else if (m.group(3) != null) {
                inline(out, m.group(3));
                out.setSpan(new StyleSpan(Typeface.BOLD_ITALIC), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (m.group(4) != null || m.group(5) != null) {
                inline(out, m.group(4) != null ? m.group(4) : m.group(5));
                out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (m.group(6) != null || m.group(7) != null) {
                inline(out, m.group(6) != null ? m.group(6) : m.group(7));
                out.setSpan(new StyleSpan(Typeface.ITALIC), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (m.group(8) != null) {
                inline(out, m.group(8));
                out.setSpan(new StrikethroughSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                inline(out, m.group(9));
                out.setSpan(new URLSpan(m.group(10)), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            last = m.end();
        }
        out.append(text, last, text.length());
    }

    private static void code(SpannableStringBuilder out, int start) {
        if (start >= out.length()) {
            return;
        }
        out.setSpan(new TypefaceSpan("monospace"), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        out.setSpan(new BackgroundColorSpan(CODE_BACKGROUND), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        out.setSpan(new RelativeSizeSpan(0.9f), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static void trimNewline(SpannableStringBuilder out) {
        if (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
            out.delete(out.length() - 1, out.length());
        }
    }
}
