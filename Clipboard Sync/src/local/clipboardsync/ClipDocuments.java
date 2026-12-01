package local.clipboardsync;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.provider.DocumentsContract.Root;
import android.provider.DocumentsProvider;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * The image or files of the latest clip, as "Clipboard Sync" in the system file
 * picker (Attach, Choose file...), and as the URIs on the clipboard, which a
 * paste opens through here. Read-only.
 */
public class ClipDocuments extends DocumentsProvider {
    static final String AUTHORITY = "local.clipboardsync.documents";
    private static final String ROOT = "root";

    static Uri uri(Context context, File file) {
        return DocumentsContract.buildDocumentUri(AUTHORITY, documentId(context, file));
    }

    static void changed(Context context) {
        context.getContentResolver().notifyChange(
                DocumentsContract.buildChildDocumentsUri(AUTHORITY, ROOT), null);
    }

    private static String documentId(Context context, File file) {
        return Clips.root(context).toURI().relativize(file.toURI()).getPath();
    }

    private File file(String documentId) throws FileNotFoundException {
        try {
            File root = Clips.root(getContext()).getCanonicalFile();
            File file = new File(root, documentId).getCanonicalFile();
            if (!file.getPath().startsWith(root.getPath() + File.separator) || !file.isFile()) {
                throw new FileNotFoundException(documentId);
            }
            return file;
        } catch (IOException e) {
            throw new FileNotFoundException(documentId);
        }
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor queryRoots(String[] projection) {
        MatrixCursor cursor = new MatrixCursor(projection != null ? projection : new String[] {
                Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE,
                Root.COLUMN_FLAGS, Root.COLUMN_ICON});
        cursor.newRow()
                .add(Root.COLUMN_ROOT_ID, "clipboardsync")
                .add(Root.COLUMN_DOCUMENT_ID, ROOT)
                .add(Root.COLUMN_TITLE, "Clipboard Sync")
                .add(Root.COLUMN_SUMMARY, "What you copied last")
                .add(Root.COLUMN_FLAGS, Root.FLAG_LOCAL_ONLY)
                .add(Root.COLUMN_ICON, R.drawable.ic_clip);
        return cursor;
    }

    @Override
    public Cursor queryDocument(String documentId, String[] projection) throws FileNotFoundException {
        MatrixCursor cursor = new MatrixCursor(columns(projection));
        if (ROOT.equals(documentId)) {
            cursor.newRow()
                    .add(Document.COLUMN_DOCUMENT_ID, ROOT)
                    .add(Document.COLUMN_DISPLAY_NAME, "Clipboard Sync")
                    .add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
                    .add(Document.COLUMN_FLAGS, 0);
        } else {
            add(cursor, documentId, file(documentId));
        }
        return cursor;
    }

    @Override
    public Cursor queryChildDocuments(String parentId, String[] projection, String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(columns(projection));
        long id = Config.prefs(getContext()).getLong("files", -1);
        File[] items = new File(Clips.root(getContext()), Long.toString(id)).listFiles();
        if (ROOT.equals(parentId) && items != null) {
            java.util.Arrays.sort(items);
            for (File item : items) {
                File[] files = item.listFiles();
                if (files != null && files.length == 1) {
                    add(cursor, documentId(getContext(), files[0]), files[0]);
                }
            }
        }
        cursor.setNotificationUri(getContext().getContentResolver(),
                DocumentsContract.buildChildDocumentsUri(AUTHORITY, ROOT));
        return cursor;
    }

    @Override
    public ParcelFileDescriptor openDocument(String documentId, String mode, CancellationSignal signal)
            throws FileNotFoundException {
        return ParcelFileDescriptor.open(file(documentId), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    private static String[] columns(String[] projection) {
        return projection != null ? projection : new String[] {
                Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
                Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS};
    }

    private static void add(MatrixCursor cursor, String documentId, File file) {
        cursor.newRow()
                .add(Document.COLUMN_DOCUMENT_ID, documentId)
                .add(Document.COLUMN_DISPLAY_NAME, file.getName())
                .add(Document.COLUMN_MIME_TYPE, type(file.getName()))
                .add(Document.COLUMN_SIZE, file.length())
                .add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
                .add(Document.COLUMN_FLAGS, 0);
    }

    private static String type(String name) {
        int dot = name.lastIndexOf('.');
        String type = dot < 0 ? null : android.webkit.MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(name.substring(dot + 1).toLowerCase());
        return type != null ? type : "application/octet-stream";
    }
}
