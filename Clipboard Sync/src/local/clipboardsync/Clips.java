package local.clipboardsync;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Clips between the hub and this profile's clipboard. Kinds: text, html
 * (formatted, then plain), image, files. Images and files live in
 * cache/clips/<id>/<n>/<name>, served by {@link ClipDocuments}: the clipboard
 * holds their URIs, and the file picker shows them as "Clipboard Sync".
 */
final class Clips {
    /** The label of every clip Clipboard Sync writes: never sent back. */
    static final String LABEL = "Clipboard Sync";
    private static final int KEEP = 3;
    /** What the hub sends once a clip's time is up. */
    private static final String CLEARED = " ";

    private Clips() {
    }

    static File root(Context context) {
        return new File(context.getCacheDir(), "clips");
    }

    // --- from the hub -------------------------------------------------------

    /** Downloads a clip and makes it this profile's clipboard. */
    static void apply(Context context, JSONObject meta) throws Exception {
        long id = meta.getLong("id");
        String kind = meta.getString("kind");
        JSONArray items = meta.getJSONArray("items");
        File dir = new File(root(context), Long.toString(id));
        List<File> files = new ArrayList<>();
        List<String> types = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            File folder = new File(dir, Integer.toString(i));
            folder.mkdirs();
            File file = new File(folder, safeName(item.optString("name")));
            Hub.download(context, id, i, file);
            files.add(file);
            types.add(item.optString("type", "application/octet-stream"));
        }
        ClipData clip;
        boolean cleared = false;
        if (kind.equals("text") || kind.equals("html")) {
            String text = kind.equals("text") ? read(files.get(0)) : null;
            cleared = CLEARED.equals(text);
            clip = kind.equals("text")
                    ? ClipData.newPlainText(LABEL, text)
                    : ClipData.newHtmlText(LABEL, read(files.get(1)), read(files.get(0)));
            // The file picker shows the clip only while it is an image or files.
            Config.prefs(context).edit().putLong("files", -1).apply();
            ClipDocuments.changed(context);
        } else {
            clip = new ClipData(LABEL, types.toArray(new String[0]),
                    new ClipData.Item(ClipDocuments.uri(context, files.get(0))));
            for (int i = 1; i < files.size(); i++) {
                clip.addItem(new ClipData.Item(ClipDocuments.uri(context, files.get(i))));
            }
            Config.prefs(context).edit().putLong("files", id).apply();
            ClipDocuments.changed(context);
        }
        context.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
        Config.setLastId(context, id);
        // Once cleared, nothing older is kept: only the clear remains.
        prune(context, cleared ? 1 : KEEP);
    }

    // --- to the hub ---------------------------------------------------------

    /** What this profile copied (ReadActivity); null for Clipboard Sync's own. */
    static Runnable fromClipboard(Context context, ClipData clip) {
        ClipDescription description = clip.getDescription();
        if (description != null && LABEL.contentEquals(String.valueOf(description.getLabel()))) {
            return null;
        }
        ClipData.Item first = clip.getItemAt(0);
        if (first.getUri() != null) {
            List<Uri> uris = new ArrayList<>();
            for (int i = 0; i < clip.getItemCount(); i++) {
                if (clip.getItemAt(i).getUri() != null) {
                    uris.add(clip.getItemAt(i).getUri());
                }
            }
            return () -> sendUris(context, uris);
        }
        String html = first.getHtmlText();
        String text = String.valueOf(first.coerceToText(context));
        if (text.isEmpty()) {
            return null;
        }
        return () -> {
            try {
                sendText(context, text, html);
            } catch (Exception e) {
                Log.w(ClipService.TAG, "send: " + e);
            }
        };
    }

    static void sendText(Context context, String text, String html) throws Exception {
        File dir = scratch(context);
        try {
            List<Hub.Part> parts = new ArrayList<>();
            if (html != null) {
                parts.add(new Hub.Part("clip.html", "text/html", write(new File(dir, "html"), html)));
            }
            parts.add(new Hub.Part("clip.txt", "text/plain", write(new File(dir, "text"), text)));
            Config.setLastId(context, Hub.upload(context, html != null ? "html" : "text", parts));
        } finally {
            delete(dir);
        }
    }

    /** Copies the files first (their permission can end), then sends them. */
    static List<Hub.Part> copyUris(Context context, List<Uri> uris) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        File dir = scratch(context);
        List<Hub.Part> parts = new ArrayList<>();
        for (int i = 0; i < uris.size(); i++) {
            Uri uri = uris.get(i);
            String type = resolver.getType(uri);
            File file = new File(dir, Integer.toString(i));
            try (InputStream in = resolver.openInputStream(uri);
                    OutputStream out = new FileOutputStream(file)) {
                if (in == null) {
                    throw new IOException("can't open " + uri);
                }
                Hub.copy(in, out);
            }
            parts.add(new Hub.Part(displayName(resolver, uri), type == null ? "application/octet-stream" : type, file));
        }
        return parts;
    }

    static void sendParts(Context context, List<Hub.Part> parts) throws Exception {
        boolean image = parts.size() == 1 && parts.get(0).type.startsWith("image/");
        try {
            Config.setLastId(context, Hub.upload(context, image ? "image" : "files", parts));
        } finally {
            if (!parts.isEmpty()) {
                delete(parts.get(0).file.getParentFile());
            }
        }
    }

    private static void sendUris(Context context, List<Uri> uris) {
        try {
            sendParts(context, copyUris(context, uris));
        } catch (Exception e) {
            Log.w(ClipService.TAG, "send: " + e);
        }
    }

    // --- files --------------------------------------------------------------

    private static String displayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return safeName(cursor.getString(0));
            }
        } catch (RuntimeException ignored) {
            // no name: the last path segment
        }
        return safeName(uri.getLastPathSegment());
    }

    static String safeName(String name) {
        if (name == null) {
            return "file";
        }
        name = name.replaceAll("[\\x00-\\x1f/\\\\]", "_").replaceAll("^[.\\s]+", "").trim();
        if (name.length() > 200) {
            name = name.substring(name.length() - 200);
        }
        return name.isEmpty() ? "file" : name;
    }

    private static File scratch(Context context) {
        File dir = new File(context.getCacheDir(), "out/" + System.nanoTime());
        dir.mkdirs();
        return dir;
    }

    private static File write(File file, String text) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }

    private static String read(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return new String(Hub.readAll(in), StandardCharsets.UTF_8);
        }
    }

    /** Keeps the newest clips only (a paste may still read the last one) and
     * the one the file picker shows. */
    private static void prune(Context context, int keep) {
        File[] dirs = root(context).listFiles();
        if (dirs == null || dirs.length <= keep) {
            return;
        }
        Arrays.sort(dirs, (a, b) -> Long.compare(parse(a.getName()), parse(b.getName())));
        long files = Config.prefs(context).getLong("files", -1);
        for (int i = 0; i < dirs.length - keep; i++) {
            if (parse(dirs[i].getName()) != files) {
                delete(dirs[i]);
            }
        }
    }

    private static long parse(String name) {
        try {
            return Long.parseLong(name);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                delete(child);
            }
        }
        file.delete();
    }
}
