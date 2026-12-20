package com.softwares.bannari.whatstouch.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.storage.StorageManager;
import android.provider.DocumentsContract;
import android.util.Log;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.models.WhatsappType;

/**
 * Opens Android's folder picker on the right place, checks that the person picked a
 * .Statuses folder (and the right app's), and keeps the permission. Create it in onCreate.
 */
public class FolderConnector {
    public interface Callback {
        void onConnected(WhatsappType type);

        /** The picked folder was not that app's .Statuses folder; nothing was kept. */
        void onWrongFolder(WhatsappType type);

        void onPickerError();
    }

    private final Context context;
    private final Callback callback;
    private final ActivityResultLauncher<Intent> launcher;
    private WhatsappType pending;

    public FolderConnector(ActivityResultCaller caller, Context context, Callback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
        this.launcher = caller.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            WhatsappType type = pending;
            pending = null;
            if (type == null || result.getResultCode() != Activity.RESULT_OK
                    || result.getData() == null || result.getData().getData() == null) {
                return;
            }
            handle(type, result.getData().getData());
        });
    }

    public void connect(WhatsappType type) {
        try {
            Intent intent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? ((StorageManager) context.getSystemService(Context.STORAGE_SERVICE)).getPrimaryStorageVolume().createOpenDocumentTreeIntent()
                    : new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            Uri initial = null;
            try {
                initial = Build.VERSION.SDK_INT >= 33
                        ? intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.class)
                        : legacyInitial(intent);
            } catch (Exception ignored) {
            }
            if (initial != null) {
                String path = initial.toString().replace("/root/", "/document/") + "%3A" + type.getNewStatusUriPath();
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(path));
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
            pending = type;
            launcher.launch(intent);
        } catch (Exception e) {
            pending = null;
            Log.e("FolderConnector", "Unable to open document tree picker", e);
            callback.onPickerError();
        }
    }

    private void handle(WhatsappType type, Uri tree) {
        String docId = StatusRepository.treeDocId(tree);
        if (!type.matchesFolderId(docId)) {
            callback.onWrongFolder(type);
            return;
        }
        try {
            context.getContentResolver().takePersistableUriPermission(tree,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (SecurityException | IllegalArgumentException e) {
            Log.w("FolderConnector", "Unable to persist uri permission", e);
            callback.onWrongFolder(type);
            return;
        }
        StatusRepository.saveTree(context, type, tree);
        callback.onConnected(type);
    }

    @SuppressWarnings("deprecation")
    private static Uri legacyInitial(Intent intent) {
        return intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI);
    }
}
