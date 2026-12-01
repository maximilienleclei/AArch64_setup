package local.piremote;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.format.DateUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The sessions running on the desktop (tap one to open it) and a form to start
 * a new one: any folder of the desktop (browsed, or a recent one) and a
 * model preset offered by the hub.
 */
public class MainActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView message;
    private LinearLayout sessions;
    /** The folder picked (Browse… or Recent…); not typed. */
    private TextView folder;
    private Spinner presets;
    private Button start;
    /** Recent folders (the hub's shortcuts): their paths and names. */
    private final List<String> folderPaths = new ArrayList<>();
    private final List<String> folderNames = new ArrayList<>();
    /** Where browsing starts when the field is empty. */
    private String home = "/home/max";
    private final List<String> presetNames = new ArrayList<>();
    private int loads;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int pad = BlockView.dp(this, 16);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(pad, pad / 2, pad, pad);

        message = new TextView(this);
        message.setTextColor(BlockView.red(this));
        message.setVisibility(View.GONE);
        column.addView(message);

        column.addView(heading("Running sessions"));
        sessions = new LinearLayout(this);
        sessions.setOrientation(LinearLayout.VERTICAL);
        column.addView(sessions);

        column.addView(heading("New session"));
        column.addView(label("Project folder"));
        // The folder picked, in a row that opens the desktop's folders when
        // tapped (📁 … ›); Recent… beside it offers the recent ones.
        LinearLayout folderRow = new LinearLayout(this);
        folderRow.setGravity(Gravity.CENTER_VERTICAL);
        TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        LinearLayout pick = new LinearLayout(this);
        pick.setGravity(Gravity.CENTER_VERTICAL);
        pick.setBackgroundResource(ripple.resourceId);
        int step = BlockView.dp(this, 8);
        pick.setPadding(0, step, step, step);
        TextView icon = new TextView(this);
        icon.setText("📁");
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        icon.setPadding(0, 0, step, 0);
        pick.addView(icon);
        folder = new TextView(this);
        folder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        folder.setHint("Choose a folder");
        folder.setText(Config.prefs(this).getString("folder", ""));
        pick.addView(folder, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        arrow.setAlpha(0.6f);
        arrow.setPadding(step, 0, 0, 0);
        pick.addView(arrow);
        pick.setOnClickListener(v -> new FolderPicker(this, folder::setText).show(startPath()));
        folderRow.addView(pick, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button recent = new Button(this);
        recent.setText("Recent…");
        recent.setOnClickListener(v -> pickRecent());
        folderRow.addView(recent);
        column.addView(folderRow);
        column.addView(label("Model"));
        presets = new Spinner(this);
        column.addView(presets);
        start = new Button(this);
        start.setText("Start");
        start.setEnabled(false);
        start.setOnClickListener(v -> startSession());
        // Resume…: a saved conversation (the phone's or a terminal's), with the model chosen above.
        Button resume = new Button(this);
        resume.setText("Resume…");
        resume.setOnClickListener(v -> pickSaved());
        LinearLayout buttons = new LinearLayout(this);
        buttons.addView(start);
        buttons.addView(resume);
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        startParams.topMargin = pad;
        column.addView(buttons, startParams);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Refresh");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            refresh();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Asks the hub for its folders, presets and sessions; a newer refresh wins. */
    private void refresh() {
        int load = ++loads;
        new Thread(() -> {
            try {
                JSONObject setup = Hub.get(this, "/setup");
                JSONObject list = Hub.get(this, "/sessions");
                main.post(() -> {
                    if (load == loads && !isDestroyed()) {
                        showError(null);
                        showSetup(setup);
                        showSessions(list);
                    }
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (load == loads && !isDestroyed()) {
                        showError(Hub.describe(e));
                    }
                });
            }
        }, "piremote-refresh").start();
    }

    private void showSetup(JSONObject setup) {
        SharedPreferences prefs = Config.prefs(this);
        home = setup.optString("home", home);
        folderPaths.clear();
        folderNames.clear();
        JSONArray recent = setup.optJSONArray("folders");
        for (int i = 0; recent != null && i < recent.length(); i++) {
            JSONObject item = recent.optJSONObject(i);
            if (item != null) {
                folderPaths.add(item.optString("path"));
                folderNames.add(item.optString("name"));
            }
        }
        if (folder.getText().toString().trim().isEmpty() && !folderPaths.isEmpty()) {
            folder.setText(folderPaths.get(0));
        }
        fill(presets, setup.optJSONArray("presets"), "name", "label", presetNames,
                prefs.getString("preset", null));
        start.setEnabled(!presetNames.isEmpty());
    }

    /** Shows each item's LABEL, keeps its KEY; selects LAST, the previous choice, if offered. */
    private void fill(Spinner spinner, JSONArray items, String key, String label,
            List<String> keys, String last) {
        String selected = spinner.getSelectedItemPosition() >= 0 && spinner.getSelectedItemPosition() < keys.size()
                ? keys.get(spinner.getSelectedItemPosition()) : last;
        keys.clear();
        List<String> labels = new ArrayList<>();
        for (int i = 0; items != null && i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item != null) {
                keys.add(item.optString(key));
                labels.add(item.optString(label, item.optString(key)));
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int index = keys.indexOf(selected);
        if (index >= 0) {
            spinner.setSelection(index);
        }
    }

    private void showSessions(JSONObject list) {
        sessions.removeAllViews();
        JSONArray items = list.optJSONArray("sessions");
        if (items == null || items.length() == 0) {
            TextView none = new TextView(this);
            none.setText("None");
            none.setAlpha(0.6f);
            sessions.addView(none);
            return;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject session = items.optJSONObject(i);
            if (session != null) {
                sessions.addView(sessionRow(session));
            }
        }
    }

    private View sessionRow(JSONObject session) {
        String id = session.optString("id");
        String name = session.optString("name", session.optString("folder"));
        String state = session.optBoolean("ended") ? "ended"
                : session.optBoolean("busy") ? "working" : "waiting";
        long started = session.optLong("started") * 1000;
        TextView row = new TextView(this);
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        int pad = BlockView.dp(this, 10);
        row.setPadding(0, pad, 0, pad);
        boolean desktop = "desktop".equals(session.optString("origin"));
        StringBuilder text = new StringBuilder(name).append(" · ").append(state);
        if (desktop) {
            text.append(" · desktop");
        }
        String title = session.optString("title", "");
        if (!title.isEmpty() && !session.isNull("title")) {
            text.append('\n').append(title);
        }
        text.append('\n').append(session.optString("preset"));
        if (started > 0) {
            text.append(" · ").append(DateUtils.getRelativeTimeSpanString(started));
        }
        row.setText(text);
        TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        row.setOnClickListener(v -> openChat(id, name, desktop));
        return row;
    }

    private void startSession() {
        int preset = presets.getSelectedItemPosition();
        String path = folder.getText().toString().trim();
        if (path.isEmpty()) {
            showError("Pick a folder first.");
            return;
        }
        if (preset < 0 || preset >= presetNames.size()) {
            return;
        }
        String model = presetNames.get(preset);
        String trimmed = path.replaceAll("/+$", "");
        String name = trimmed.isEmpty() ? "/" : trimmed.substring(trimmed.lastIndexOf('/') + 1);
        Config.prefs(this).edit().putString("folder", path).putString("preset", model).apply();
        try {
            launch(new JSONObject().put("folder", path).put("preset", model), name);
        } catch (org.json.JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Asks the hub for a session (BODY) and opens it under NAME. */
    private void launch(JSONObject body, String name) {
        start.setEnabled(false);
        new Thread(() -> {
            try {
                JSONObject answer = Hub.call(this, "POST", "/sessions", body, 60_000);
                String id = answer == null ? "" : answer.optString("id");
                main.post(() -> {
                    start.setEnabled(true);
                    if (id.isEmpty()) {
                        showError("The hub gave no session id.");
                    } else {
                        openChat(id, name);
                    }
                });
            } catch (Exception e) {
                main.post(() -> {
                    start.setEnabled(true);
                    showError(Hub.describe(e));
                });
            }
        }, "piremote-start").start();
    }

    /** Lists the saved conversations; the one picked is resumed with the model selected. */
    private void pickSaved() {
        int preset = presets.getSelectedItemPosition();
        if (preset < 0 || preset >= presetNames.size()) {
            showError("Pick a model first.");
            return;
        }
        String model = presetNames.get(preset);
        new Thread(() -> {
            try {
                JSONArray saved = Hub.get(this, "/saved").optJSONArray("saved");
                main.post(() -> showSaved(saved == null ? new JSONArray() : saved, model));
            } catch (Exception e) {
                main.post(() -> showError(Hub.describe(e)));
            }
        }, "piremote-saved").start();
    }

    private void showSaved(JSONArray saved, String model) {
        if (saved.length() == 0) {
            showError("No saved conversations yet.");
            return;
        }
        TypedValue accent = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
        CharSequence[] labels = new CharSequence[saved.length()];
        for (int i = 0; i < labels.length; i++) {
            JSONObject item = saved.optJSONObject(i);
            String title = item.optString("title");
            if (title.isEmpty()) {
                title = "(no message)";
            }
            String details = item.optString("name") + " · "
                    + DateUtils.getRelativeTimeSpanString(item.optLong("updated") * 1000)
                    + " · " + item.optString("model", "?") + " · " + item.optInt("messages") + " messages";
            SpannableString label = new SpannableString(title + "\n" + details);
            label.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new ForegroundColorSpan(accent.data), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new ForegroundColorSpan(0xFF8A8A8A), title.length() + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new RelativeSizeSpan(0.85f), title.length() + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            labels[i] = label;
        }
        new AlertDialog.Builder(this)
                .setTitle("Resume with " + model)
                .setItems(labels, (d, which) -> {
                    JSONObject item = saved.optJSONObject(which);
                    try {
                        launch(new JSONObject().put("resume", item.optString("id")).put("preset", model),
                                item.optString("name"));
                    } catch (org.json.JSONException e) {
                        throw new IllegalStateException(e);
                    }
                })
                .show();
    }

    /** The field's folder, or the hub's home when it's empty. */
    private String startPath() {
        String path = folder.getText().toString().trim();
        return path.startsWith("/") ? path : home;
    }

    private void pickRecent() {
        if (folderPaths.isEmpty()) {
            showError("No recent folders yet.");
            return;
        }
        // The name stands out (bold, the accent colour); the path under it is grey.
        TypedValue accent = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
        CharSequence[] labels = new CharSequence[folderPaths.size()];
        for (int i = 0; i < labels.length; i++) {
            String name = folderNames.get(i);
            SpannableString label = new SpannableString(name + "\n" + folderPaths.get(i));
            label.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new ForegroundColorSpan(accent.data), 0, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new ForegroundColorSpan(0xFF8A8A8A), name.length() + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new RelativeSizeSpan(0.85f), name.length() + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            labels[i] = label;
        }
        new AlertDialog.Builder(this)
                .setTitle("Recent folders")
                .setItems(labels, (d, which) -> folder.setText(folderPaths.get(which)))
                .show();
    }

    private void openChat(String id, String name) {
        openChat(id, name, false);
    }

    private void openChat(String id, String name, boolean desktop) {
        startActivity(new Intent(this, ChatActivity.class)
                .putExtra(ChatActivity.EXTRA_ID, id)
                .putExtra(ChatActivity.EXTRA_NAME, name)
                .putExtra(ChatActivity.EXTRA_DESKTOP, desktop));
    }

    private void showError(String text) {
        message.setText(text);
        message.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    private TextView heading(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        view.setTypeface(null, Typeface.BOLD);
        view.setPadding(0, BlockView.dp(this, 16), 0, BlockView.dp(this, 4));
        return view;
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setAlpha(0.7f);
        view.setPadding(0, BlockView.dp(this, 8), 0, 0);
        return view;
    }
}
