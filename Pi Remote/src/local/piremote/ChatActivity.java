package local.piremote;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * One session: its conversation, kept up to date by a long poll while on
 * screen, a field to prompt it (queued by the hub while it works), Stop.
 *
 * <p>The column holds the finished blocks first, then those of the answer
 * still streaming ("partial"), which every update replaces.
 *
 * <p>With "Show work" off, only the conversation shows: the messages, the
 * answers that end a turn, errors and notes; thinking, tool calls, their
 * output and the words between them are hidden (the status line still says
 * what Pi is doing).
 */
public class ChatActivity extends Activity {
    static final String EXTRA_ID = "id";
    static final String EXTRA_NAME = "name";
    /** A session running in a terminal on the desktop: followed, not closed, from here. */
    static final String EXTRA_DESKTOP = "desktop";

    private final Handler main = new Handler(Looper.getMainLooper());
    private String id;
    private ScrollView scroll;
    private LinearLayout column;
    private TextView status;
    /** A question from the desktop (a web search, a page fetch) and its two buttons. */
    private LinearLayout approval;
    private TextView approvalText;
    private Button approve;
    private String approvalId;
    private EditText input;
    private Button send;
    private Button stop;
    /** Finished blocks shown: the first views of the column. */
    private int finished;
    private final List<BlockView> partial = new ArrayList<>();
    private long version;
    private boolean busy;
    private boolean ended;
    /** What the hub says the session is doing ("loading the model…"), or null. */
    private String hubStatus;
    /** Thinking, tool calls and their output shown (a saved choice). */
    private boolean showWork;
    /** Bumped to stop the poller: a poller works only for its own generation. */
    private volatile int generation;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getStringExtra(EXTRA_ID);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        setTitle(name == null ? "Pi" : name);
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
        int pad = BlockView.dp(this, 8);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        status = new TextView(this);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        status.setPadding(2 * pad, pad / 2, 2 * pad, pad / 2);
        status.setAlpha(0.8f);
        root.addView(status);

        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(pad + pad / 2, pad, pad + pad / 2, pad);
        scroll = new ScrollView(this);
        scroll.addView(column);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        approval = new LinearLayout(this);
        approval.setOrientation(LinearLayout.VERTICAL);
        approval.setPadding(2 * pad, pad, 2 * pad, pad / 2);
        approval.setBackgroundColor(0x263F7FD0);
        approval.setVisibility(View.GONE);
        approvalText = new TextView(this);
        approvalText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        approval.addView(approvalText);
        LinearLayout choices = new LinearLayout(this);
        choices.setGravity(Gravity.END);
        Button block = new Button(this);
        block.setText("Block");
        block.setOnClickListener(v -> answer(false));
        choices.addView(block);
        approve = new Button(this);
        approve.setOnClickListener(v -> answer(true));
        choices.addView(approve);
        approval.addView(choices);
        root.addView(approval);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.BOTTOM);
        bar.setPadding(pad, 0, pad, pad / 2);
        input = new EditText(this);
        input.setHint("Prompt");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMaxLines(6);
        bar.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        stop = new Button(this);
        stop.setText("Stop");
        stop.setOnClickListener(v -> command("POST", "/abort", null, null));
        bar.addView(stop);
        send = new Button(this);
        send.setText("Send");
        send.setOnClickListener(v -> sendPrompt());
        bar.addView(send);
        root.addView(bar);

        setContentView(root);
        showWork = Config.prefs(this).getBoolean("showWork", true);
        showState(null);
    }

    @Override
    protected void onStart() {
        super.onStart();
        poll();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // The poll under way ends with its answer; nothing more is asked.
        generation++;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 2, 0, "Show work").setCheckable(true).setChecked(showWork);
        if (!getIntent().getBooleanExtra(EXTRA_DESKTOP, false)) {
            menu.add(0, 1, 0, "Close session");
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        if (item.getItemId() == 2) {
            showWork = !showWork;
            item.setChecked(showWork);
            Config.prefs(this).edit().putBoolean("showWork", showWork).apply();
            showOrHideWork();
            return true;
        }
        if (item.getItemId() == 1) {
            new AlertDialog.Builder(this)
                    .setMessage("Close this session? Pi stops and the conversation ends.")
                    .setPositiveButton("Close", (dialog, which) -> command("DELETE", "", null, this::finish))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Long polls the hub until onStop, for this activity's blocks and state. */
    private void poll() {
        int mine = ++generation;
        int startHave = finished;
        long startVersion = version;
        new Thread(() -> {
            int have = startHave;
            long known = startVersion;
            while (mine == generation) {
                try {
                    JSONObject update = Hub.call(this, "GET",
                            "/sessions/" + id + "?have=" + have + "&version=" + known, null, 70_000);
                    if (update == null) {
                        // Nothing new, but the hub answered: no error to show.
                        onMain(mine, () -> showState(null));
                        continue;
                    }
                    if (have > update.optInt("total")) {
                        // The hub has fewer blocks than shown (restarted?): start again.
                        have = 0;
                        known = 0;
                        onMain(mine, this::clear);
                        continue;
                    }
                    JSONArray blocks = update.optJSONArray("blocks");
                    have += blocks == null ? 0 : blocks.length();
                    known = update.optLong("version");
                    onMain(mine, () -> apply(update));
                } catch (Hub.Refused e) {
                    if (e.code == 404) {
                        onMain(mine, () -> {
                            ended = true;
                            showState("Session not found: it has ended.");
                        });
                        return;
                    }
                    failed(mine, e);
                } catch (Exception e) {
                    failed(mine, e);
                }
            }
        }, "piremote-poll").start();
    }

    /** Shows the problem and waits a little before the next try. */
    private void failed(int mine, Exception e) {
        onMain(mine, () -> showState(Hub.describe(e)));
        try {
            Thread.sleep(3000);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private void onMain(int mine, Runnable action) {
        main.post(() -> {
            if (mine == generation && !isDestroyed()) {
                action.run();
            }
        });
    }

    private void clear() {
        column.removeAllViews();
        partial.clear();
        finished = 0;
        version = 0;
    }

    private void apply(JSONObject update) {
        boolean atBottom = column.getHeight() == 0
                || scroll.getScrollY() + scroll.getHeight() >= column.getHeight() - BlockView.dp(this, 48);
        JSONArray blocks = update.optJSONArray("blocks");
        for (int i = 0; blocks != null && i < blocks.length(); i++) {
            BlockView view = new BlockView(this, blocks.optJSONObject(i));
            column.addView(view, finished++, view.params());
        }
        // Grows the streaming blocks in place while they keep their kind
        // (an expanded one stays expanded), replaces the others.
        JSONArray streaming = update.optJSONArray("partial");
        int count = streaming == null ? 0 : streaming.length();
        for (int i = 0; i < count; i++) {
            JSONObject block = streaming.optJSONObject(i);
            if (i < partial.size() && partial.get(i).kind.equals(block.optString("kind"))) {
                partial.get(i).set(block);
            } else {
                while (partial.size() > i) {
                    column.removeView(partial.remove(partial.size() - 1));
                }
                BlockView view = new BlockView(this, block);
                partial.add(view);
                column.addView(view, view.params());
            }
        }
        while (partial.size() > count) {
            column.removeView(partial.remove(partial.size() - 1));
        }
        showOrHideWork();
        JSONArray questions = update.optJSONArray("approvals");
        showApproval(questions == null || questions.length() == 0 ? null : questions.optJSONObject(0));
        version = update.optLong("version");
        busy = update.optBoolean("busy");
        ended = update.optBoolean("ended");
        hubStatus = update.isNull("status") ? null : update.optString("status", null);
        showState(null);
        if (atBottom) {
            scroll.post(() -> scroll.scrollTo(0, column.getHeight()));
        }
    }

    /** The desktop's first open question, or none. */
    private void showApproval(JSONObject question) {
        if (question == null) {
            approvalId = null;
            approval.setVisibility(View.GONE);
            return;
        }
        approvalId = question.optString("id");
        String title = question.optString("title");
        android.text.SpannableStringBuilder text = new android.text.SpannableStringBuilder(title);
        text.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, title.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.append("\n").append(question.optString("text"));
        String note = question.optString("note");
        if (!note.isEmpty()) {
            text.append("\n\n").append(note);
        }
        approvalText.setText(text);
        approve.setText(question.optString("ok", "Allow"));
        approval.setVisibility(View.VISIBLE);
    }

    private void answer(boolean allow) {
        if (approvalId == null) {
            return;
        }
        try {
            JSONObject body = new JSONObject().put("id", approvalId).put("allow", allow);
            approval.setVisibility(View.GONE);
            approvalId = null;
            command("POST", "/approval", body, null);
        } catch (org.json.JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Applies "Show work" to every block of the column. */
    private void showOrHideWork() {
        int count = column.getChildCount();
        for (int i = 0; i < count; i++) {
            BlockView view = (BlockView) column.getChildAt(i);
            view.setVisibility(showWork || !isWork(i) ? View.VISIBLE : View.GONE);
        }
    }

    /** The block at INDEX is work: thinking, a tool call or its output, or
     * words followed by a tool call (narration, not the turn's answer). */
    private boolean isWork(int index) {
        String kind = ((BlockView) column.getChildAt(index)).kind;
        if (kind.equals("thinking") || kind.equals("tool_call") || kind.equals("tool_result")) {
            return true;
        }
        if (!kind.equals("assistant")) {
            return false;
        }
        for (int i = index + 1; i < column.getChildCount(); i++) {
            String next = ((BlockView) column.getChildAt(i)).kind;
            if (!next.equals("thinking")) {
                return next.equals("tool_call");
            }
        }
        return false;
    }

    /** The status line (PROBLEM, or what the session is doing) and the buttons. */
    private void showState(String problem) {
        String text = problem;
        if (text == null) {
            text = ended ? "ended" : hubStatus != null && !hubStatus.isEmpty() ? hubStatus
                    : busy ? "working…" : "";
        }
        status.setText(text);
        status.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
        stop.setVisibility(busy && !ended ? View.VISIBLE : View.GONE);
        send.setEnabled(!ended);
        input.setEnabled(!ended);
    }

    private void sendPrompt() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        input.setText("");
        try {
            command("POST", "/prompt", new JSONObject().put("text", text), null);
        } catch (org.json.JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** One request about this session, in the background; DONE runs on success. */
    private void command(String method, String path, JSONObject body, Runnable done) {
        new Thread(() -> {
            try {
                Hub.call(this, method, "/sessions/" + id + path, body, 15_000);
                if (done != null) {
                    main.post(done);
                }
            } catch (Exception e) {
                main.post(() -> {
                    if (body != null && input.getText().length() == 0) {
                        // The prompt didn't get there: give it back.
                        input.setText(body.optString("text"));
                    }
                    Toast.makeText(this, Hub.describe(e), Toast.LENGTH_LONG).show();
                });
            }
        }, "piremote-command").start();
    }
}
