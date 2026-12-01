package local.piremote;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Walks the desktop's folders (the hub's GET /browse), starting at a path;
 * "Use this folder" hands the folder shown to the caller.
 */
class FolderPicker {
    interface Chosen {
        void folder(String path);
    }

    private final Activity activity;
    private final Chosen chosen;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ArrayAdapter<String> adapter;
    /** What each row opens, in the adapter's order. */
    private final List<String> targets = new ArrayList<>();
    private final AlertDialog dialog;
    private String shown;
    private int loads;

    FolderPicker(Activity activity, Chosen chosen) {
        this.activity = activity;
        this.chosen = chosen;
        adapter = new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1, new ArrayList<>());
        ListView list = new ListView(activity);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position < targets.size()) {
                open(targets.get(position));
            }
        });
        dialog = new AlertDialog.Builder(activity)
                .setTitle("Loading…")
                .setView(list)
                .setPositiveButton("Use this folder", (d, which) -> {
                    if (shown != null) {
                        chosen.folder(shown);
                    }
                })
                .setNegativeButton("Cancel", null)
                .create();
    }

    void show(String start) {
        dialog.show();
        open(start);
    }

    private void open(String path) {
        int load = ++loads;
        dialog.setTitle("Loading…");
        new Thread(() -> {
            try {
                JSONObject listing = Hub.get(activity,
                        "/browse?path=" + URLEncoder.encode(path, "UTF-8"));
                main.post(() -> {
                    if (load == loads && dialog.isShowing()) {
                        showListing(listing);
                    }
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (load == loads && dialog.isShowing()) {
                        dialog.setTitle(Hub.describe(e));
                    }
                });
            }
        }, "piremote-browse").start();
    }

    private void showListing(JSONObject listing) {
        shown = listing.optString("path");
        dialog.setTitle(shown);
        targets.clear();
        adapter.clear();
        if (!listing.isNull("parent")) {
            targets.add(listing.optString("parent"));
            adapter.add("⬆  ..");
        }
        JSONArray folders = listing.optJSONArray("folders");
        for (int i = 0; folders != null && i < folders.length(); i++) {
            JSONObject folder = folders.optJSONObject(i);
            if (folder != null) {
                targets.add(folder.optString("path"));
                adapter.add("📁  " + folder.optString("name"));
            }
        }
    }
}
