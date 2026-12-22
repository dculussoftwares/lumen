package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeptBackup;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/** The one backup or restore that can run at a time. Outlives the screen that started it. */
public final class BackupJob {
    private static final String TAG = "BackupJob";

    public static final class State {
        public final boolean restoring;
        public final int done, total;
        /** Null while running. */
        @Nullable public final Outcome outcome;

        State(boolean restoring, int done, int total, @Nullable Outcome outcome) {
            this.restoring = restoring;
            this.done = done;
            this.total = total;
            this.outcome = outcome;
        }
    }

    public enum End {DONE, CANCELLED, NOT_A_BACKUP, FAILED}

    public static final class Outcome {
        public final End end;
        /** Only for {@link End#DONE}. */
        public final KeptBackup.Result result;

        Outcome(End end, KeptBackup.Result result) {
            this.end = end;
            this.result = result;
        }
    }

    private static final MutableLiveData<State> STATE = new MutableLiveData<>();
    private static AtomicBoolean cancel;

    private BackupJob() {
    }

    /** Null when nothing ran, or when the last outcome has been shown. */
    public static LiveData<State> state() {
        return STATE;
    }

    public static boolean isRunning() {
        State s = STATE.getValue();
        return s != null && s.outcome == null;
    }

    public static void cancel() {
        if (cancel != null) cancel.set(true);
    }

    /** The outcome was shown: do not show it again on the next screen. */
    public static void clearOutcome() {
        if (!isRunning()) STATE.setValue(null);
    }

    /** Call on the main thread. */
    public static void start(Context context, Uri file, boolean restoring) {
        if (isRunning()) return;
        final Context app = context.getApplicationContext();
        final AtomicBoolean stop = new AtomicBoolean();
        cancel = stop;
        STATE.setValue(new State(restoring, 0, 0, null));
        CutService.begin(app, restoring ? R.string.working_restoring : R.string.working_backing_up);
        Bg.loadLong(() -> run(app, file, restoring, stop), outcome -> {
            CutService.end(app);
            STATE.setValue(new State(restoring, 0, 0, outcome != null ? outcome : new Outcome(End.FAILED, null)));
        });
    }

    private static Outcome run(Context app, Uri file, boolean restoring, AtomicBoolean stop) {
        KeptBackup.Progress progress = (done, total) -> STATE.postValue(new State(restoring, done, total, null));
        try {
            KeptBackup.Result result;
            if (restoring) {
                try (InputStream in = app.getContentResolver().openInputStream(file)) {
                    if (in == null) throw new FileNotFoundException();
                    result = KeptBackup.restore(app, in, stop, progress);
                }
            } else {
                // "wt": an existing file the person chose to replace must not keep its old tail.
                try (OutputStream out = app.getContentResolver().openOutputStream(file, "wt")) {
                    if (out == null) throw new FileNotFoundException();
                    result = KeptBackup.write(app, out, stop, progress);
                }
            }
            return new Outcome(End.DONE, result);
        } catch (IOException | RuntimeException e) {
            if (!restoring) deletePartial(app, file);
            if (e instanceof KeptBackup.CancelledException) return new Outcome(End.CANCELLED, null);
            Log.w(TAG, "failed", e);
            return new Outcome(e instanceof KeptBackup.NotABackupException ? End.NOT_A_BACKUP : End.FAILED, null);
        }
    }

    /** Half a backup looks like a whole one in a file manager. */
    private static void deletePartial(Context app, Uri file) {
        try {
            DocumentsContract.deleteDocument(app.getContentResolver(), file);
        } catch (Exception e) {
            Log.w(TAG, "partial backup left behind", e);
        }
    }
}
