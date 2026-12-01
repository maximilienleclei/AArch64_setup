package local.piremote;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.util.TypedValue;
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
 * a new one: a project folder and a model preset, both offered by the hub.
 */
public class MainActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView message;
    private LinearLayout sessions;
    private Spinner folders;
    private Spinner presets;
    private Button start;
    /** Sent to the hub, in the order of the spinners' labels. */
    private final List<String> folderPaths = new ArrayList<>();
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
        folders = new Spinner(this);
        column.addView(folders);
        column.addView(label("Model"));
        presets = new Spinner(this);
        column.addView(presets);
        start = new Button(this);
        start.setText("Start");
        start.setEnabled(false);
        start.setOnClickListener(v -> startSession());
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        startParams.topMargin = pad;
        column.addView(start, startParams);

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
        fill(folders, setup.optJSONArray("folders"), "path", "name", folderPaths,
                prefs.getString("folder", null));
        fill(presets, setup.optJSONArray("presets"), "name", "label", presetNames,
                prefs.getString("preset", null));
        start.setEnabled(!folderPaths.isEmpty() && !presetNames.isEmpty());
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
        StringBuilder text = new StringBuilder(name).append(" · ").append(state);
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
        row.setOnClickListener(v -> openChat(id, name));
        return row;
    }

    private void startSession() {
        int folder = folders.getSelectedItemPosition();
        int preset = presets.getSelectedItemPosition();
        if (folder < 0 || folder >= folderPaths.size() || preset < 0 || preset >= presetNames.size()) {
            return;
        }
        String path = folderPaths.get(folder);
        String model = presetNames.get(preset);
        String name = folders.getSelectedItem().toString();
        Config.prefs(this).edit().putString("folder", path).putString("preset", model).apply();
        start.setEnabled(false);
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject().put("folder", path).put("preset", model);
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

    private void openChat(String id, String name) {
        startActivity(new Intent(this, ChatActivity.class)
                .putExtra(ChatActivity.EXTRA_ID, id)
                .putExtra(ChatActivity.EXTRA_NAME, name));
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
