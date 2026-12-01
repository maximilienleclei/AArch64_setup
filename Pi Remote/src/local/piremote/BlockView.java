package local.piremote;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

/**
 * One block of a conversation: what the user typed, the answer, its thinking,
 * a tool call or its result, an error or a note from the hub. Thinking and
 * tools show their first lines only until tapped.
 */
final class BlockView extends TextView {
    final String kind;
    private String title;
    private String text = "";
    private boolean error;
    private boolean expanded;
    private final ColorStateList normalColor;

    BlockView(Context context, JSONObject block) {
        super(context);
        kind = block.optString("kind", "info");
        normalColor = getTextColors();
        int pad = dp(context, 8);
        setPadding(pad, pad / 2, pad, pad / 2);
        setTextIsSelectable(true);
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        switch (kind) {
            case "user":
                setPadding(pad + pad / 2, pad, pad + pad / 2, pad);
                setBackground(rounded(context, 0x403F7FD0));
                break;
            case "queued":
                // Sent, but Pi takes it in only when the current step ends.
                setPadding(pad + pad / 2, pad, pad + pad / 2, pad);
                setBackground(rounded(context, 0x203F7FD0));
                setAlpha(0.6f);
                break;
            case "thinking":
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                setTypeface(null, Typeface.ITALIC);
                setAlpha(0.6f);
                break;
            case "tool_call":
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                setTypeface(Typeface.MONOSPACE);
                setBackground(rounded(context, 0x1A808080));
                break;
            case "tool_result":
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                setTypeface(Typeface.MONOSPACE);
                setBackground(rounded(context, 0x10808080));
                setAlpha(0.75f);
                break;
            case "error":
                setTextColor(red(context));
                break;
            case "info":
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                setAlpha(0.6f);
                setGravity(Gravity.CENTER_HORIZONTAL);
                break;
            default:
                break;
        }
        if (collapsedLines() > 0) {
            setOnClickListener(v -> {
                expanded = !expanded;
                render();
            });
        }
        set(block);
    }

    /** Where it goes in the conversation's column. */
    LinearLayout.LayoutParams params() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        int gap = dp(getContext(), 4);
        params.setMargins(0, gap, 0, gap);
        if ("user".equals(kind) || "queued".equals(kind)) {
            params.gravity = Gravity.END;
            params.leftMargin = dp(getContext(), 48);
        } else if ("info".equals(kind)) {
            params.gravity = Gravity.CENTER_HORIZONTAL;
        } else {
            params.width = LinearLayout.LayoutParams.MATCH_PARENT;
        }
        return params;
    }

    /** The same block, grown (a streaming one) or replaced. */
    void set(JSONObject block) {
        title = block.isNull("title") ? null : block.optString("title", null);
        text = block.optString("text", "");
        error = block.optBoolean("error", false);
        if ("tool_result".equals(kind)) {
            setTextColor(error ? ColorStateList.valueOf(red(getContext())) : normalColor);
        }
        render();
    }

    private int collapsedLines() {
        switch (kind) {
            case "thinking":
                return 2;
            case "tool_call":
            case "tool_result":
                return 3;
            default:
                return 0;
        }
    }

    private void render() {
        int lines = collapsedLines();
        String shown = text;
        boolean cut = false;
        if (lines > 0 && !expanded) {
            int end = -1;
            for (int i = 0; i < lines; i++) {
                end = shown.indexOf('\n', end + 1);
                if (end < 0) {
                    break;
                }
            }
            if (end >= 0) {
                shown = shown.substring(0, end);
                cut = true;
            }
            // A long wrapped line is cut by the line limit below.
            if (shown.length() > 600) {
                shown = shown.substring(0, 600);
                cut = true;
            }
        }
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (title != null && !title.isEmpty()) {
            out.append(title);
            out.setSpan(new StyleSpan(Typeface.BOLD), 0, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (!shown.isEmpty()) {
                out.append('\n');
            }
        }
        // The answers are Markdown: shown styled.
        out.append("assistant".equals(kind) ? Markdown.render(shown) : shown);
        if (cut) {
            out.append(" …");
        }
        int titleLines = title != null && !title.isEmpty() ? 1 : 0;
        setMaxLines(lines > 0 && !expanded ? lines + titleLines : Integer.MAX_VALUE);
        setText(out);
    }

    private static GradientDrawable rounded(Context context, int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, 10));
        return shape;
    }

    static int red(Context context) {
        return night(context) ? 0xFFFF8A80 : 0xFFC62828;
    }

    static boolean night(Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    static int dp(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
