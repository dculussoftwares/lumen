package com.softwares.bannari.whatstouch.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.provider.DocumentsContract;
import android.util.Log;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.savedstate.SavedStateRegistry;
import androidx.savedstate.SavedStateRegistryOwner;

import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import java.io.File;
import java.util.List;

/**
 * Connects one source. Android 9 and older first tries reading the folder directly; otherwise (and on
 * newer versions) it opens Android's folder picker, finds .Statuses in what was picked and keeps the
 * permission. Create it in onCreate, after super.
 */
public class FolderConnector {
    public interface Callback {
        void onConnected(WhatsappType type);

        /** The picked folder was not that app's .Statuses folder; nothing was kept. */
        void onWrongFolder(WhatsappType type);

        void onPickerError();
    }

    private static final String STATE_KEY = "folder_connector";
    private static final String STATE_PENDING = "pending";

    private final Context context;
    private final Callback callback;
    private final ActivityResultLauncher<Intent> launcher;
    private final ActivityResultLauncher<String[]> permissionLauncher;
    private WhatsappType pending;

    public <T extends ActivityResultCaller & SavedStateRegistryOwner> FolderConnector(T caller, Context context, Callback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
        restorePending(caller.getSavedStateRegistry());
        this.launcher = caller.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            WhatsappType type = pending;
            pending = null;
            Intent data = result.getData();
            if (type == null || result.getResultCode() != Activity.RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            handle(type, data.getData(), data.getFlags());
        });
        this.permissionLauncher = caller.registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            WhatsappType type = pending;
            pending = null;
            if (type == null) return;
            // Denied, or no status folder in a known place: let the person pick it.
            if (StatusRepository.isConnected(this.context, type)) callback.onConnected(type);
            else openPicker(type);
        });
    }

    /** Android may rebuild the screen while the picker is open; remember which source was being connected. */
    private void restorePending(SavedStateRegistry registry) {
        Bundle saved = registry.consumeRestoredStateForKey(STATE_KEY);
        String name = saved == null ? null : saved.getString(STATE_PENDING);
        if (name != null) pending = WhatsappType.valueOf(name);
        registry.registerSavedStateProvider(STATE_KEY, () -> {
            Bundle out = new Bundle();
            if (pending != null) out.putString(STATE_PENDING, pending.name());
            return out;
        });
    }

    public void connect(WhatsappType type) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && type != WhatsappType.DualWhatsapp) {
            if (StatusRepository.isConnected(context, type) && !StatusRepository.isFolderMissing(context, type)) {
                callback.onConnected(type);
                return;
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                pending = type;
                permissionLauncher.launch(new String[]{
                        Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE});
                return;
            }
        }
        openPicker(type);
    }

    private void openPicker(WhatsappType type) {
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
                List<String> paths = type.getStandardPaths();
                String start = paths.isEmpty() ? "Android/media" : paths.get(0);
                // Android 10 can still see which location this phone uses; newer versions cannot.
                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                    for (String p : paths) {
                        if (new File(Environment.getExternalStorageDirectory(), p).isDirectory()) {
                            start = p;
                            break;
                        }
                    }
                }
                String path = initial.toString().replace("/root/", "/document/") + "%3A" + Uri.encode(start);
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(path));
            }
            // Lumen only reads statuses, so it does not ask to write.
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
            pending = type;
            launcher.launch(intent);
        } catch (Exception e) {
            pending = null;
            Log.e("FolderConnector", "Unable to open document tree picker", e);
            callback.onPickerError();
        }
    }

    private void handle(WhatsappType type, Uri tree, int grantedFlags) {
        String folderId = findStatusFolder(type, tree);
        if (folderId == null) {
            callback.onWrongFolder(type);
            return;
        }
        // Lumen only reads, so a picker that grants no write access is still fine.
        int flags = grantedFlags & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            context.getContentResolver().takePersistableUriPermission(tree,
                    flags | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException | IllegalArgumentException e) {
            Log.w("FolderConnector", "Unable to persist uri permission", e);
            callback.onPickerError();
            return;
        }
        StatusRepository.saveTree(context, type, tree, folderId);
        callback.onConnected(type);
    }

    /** The .Statuses folder in or at the picked folder, or null if there is none for this source. */
    private String findStatusFolder(WhatsappType type, Uri tree) {
        String pickedId = StatusRepository.treeDocId(tree);
        for (String id : type.folderCandidates(pickedId)) {
            if (id.equals(pickedId) || exists(tree, id)) return id;
        }
        return null;
    }

    private boolean exists(Uri tree, String documentId) {
        try (Cursor c = context.getContentResolver().query(DocumentsContract.buildDocumentUriUsingTree(tree, documentId),
                new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID}, null, null, null)) {
            return c != null && c.moveToFirst();
        } catch (Exception e) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static Uri legacyInitial(Intent intent) {
        return intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI);
    }
}
