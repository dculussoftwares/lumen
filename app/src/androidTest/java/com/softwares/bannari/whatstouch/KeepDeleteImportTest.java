package com.softwares.bannari.whatstouch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;

import androidx.preference.PreferenceManager;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.GrantPermissionRule;

import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LegacyImporter;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.models.MediaType;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

@RunWith(AndroidJUnit4.class)
public class KeepDeleteImportTest {
    /** Android 9 and older need storage access to write to the gallery; newer versions ignore this. */
    @Rule
    public final GrantPermissionRule storage = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
            ? GrantPermissionRule.grant(android.Manifest.permission.READ_EXTERNAL_STORAGE,
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            : GrantPermissionRule.grant();

    private Context context;

    @Before
    public void emptyLibrary() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        for (StatusItem item : KeptStore.get(context).everything()) KeptStore.get(context).delete(item.keptId);
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
    }

    private static File write(File file) throws Exception {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2, 3, 4, (byte) 0xFF, (byte) 0xD9});
        }
        return file;
    }

    private StatusItem status(File file) {
        return new StatusItem(Uri.fromFile(file).toString(), file.getName(), MediaType.PHOTO,
                System.currentTimeMillis(), file.length(), null);
    }

    private void keepThenDelete(boolean inGallery) throws Exception {
        new LumenPrefs(context).setShowInGallery(inGallery);
        File source = write(new File(context.getCacheDir(), "status_" + System.nanoTime() + ".jpg"));
        long id = KeepManager.keepOne(context, status(source), KeptStore.ORIGIN_MANUAL);
        assertTrue("kept", id > 0);

        StatusItem kept = KeptStore.get(context).byId(id);
        assertTrue("copy exists", KeepManager.exists(context, kept.keptUri));
        assertTrue("deleted", KeepManager.remove(context, kept));
        assertFalse("copy gone", KeepManager.exists(context, kept.keptUri));
        // The status itself belongs to WhatsApp: deleting the copy must never touch it.
        assertTrue("source untouched", source.exists());
        assertTrue(source.delete());
    }

    @Test
    public void deletingAGalleryCopyLeavesTheStatus() throws Exception {
        keepThenDelete(true);
    }

    @Test
    public void deletingAnInAppCopyLeavesTheStatus() throws Exception {
        keepThenDelete(false);
    }

    @Test
    public void keepingTwiceMakesOneCopy() throws Exception {
        File source = write(new File(context.getCacheDir(), "twice_" + System.nanoTime() + ".jpg"));
        StatusItem item = status(source);
        long id = KeepManager.keepOne(context, item, KeptStore.ORIGIN_MANUAL);
        assertEquals(-2, KeepManager.keepOne(context, item, KeptStore.ORIGIN_MANUAL));
        assertTrue(KeepManager.remove(context, KeptStore.get(context).byId(id)));
    }

    private static void shell(String command) throws Exception {
        try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command))) {
            //noinspection StatementWithEmptyBody
            while (in.read() >= 0) { }
        }
    }

    /** After an upgrade to Android 11+ an old save is still there, but Lumen may not open or delete it. */
    @Test
    public void aSaveAndroidNoLongerLetsUsTouchIsRecognised() throws Exception {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R);
        File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Lumen/locked_" + System.nanoTime() + ".jpg");
        shell("mkdir -p " + file.getParent());
        shell("cp /system/etc/hosts " + file);
        try {
            String uri = Uri.fromFile(file).toString();
            long id = KeptStore.get(context).insert(status(file), uri, KeptStore.ORIGIN_LEGACY, true, null);
            StatusItem row = KeptStore.get(context).byId(id);
            assertTrue(KeepManager.isLocked(uri));
            assertFalse("must not claim it was deleted", KeepManager.remove(context, row));
            assertTrue("file stays", file.exists());
            KeepManager.forget(context, row);
            assertEquals(0, KeptStore.get(context).everything().size());
        } finally {
            shell("rm -f " + file);
        }
        assertFalse("a missing file is not locked", KeepManager.isLocked(Uri.fromFile(file).toString()));
    }

    @Test
    public void oldSavesAreImportedOnce() throws Exception {
        String name = "old_" + System.nanoTime() + ".jpg";
        Uri added = null;
        File file = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/WhatsTouch");
            added = context.getContentResolver().insert(
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            try (OutputStream out = context.getContentResolver().openOutputStream(added)) {
                out.write(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9});
            }
        } else {
            File dir = new File(Environment.getExternalStorageDirectory(), "WhatsTouch");
            assertTrue(dir.isDirectory() || dir.mkdirs());
            file = write(new File(dir, name));
        }
        try {
            LegacyImporter.importOnce(context);
            assertEquals(1, count(name));
            LegacyImporter.importOnce(context);
            assertEquals(1, count(name));
        } finally {
            if (added != null) context.getContentResolver().delete(added, null, null);
            if (file != null) assertTrue(file.delete());
        }
    }

    private int count(String name) {
        int n = 0;
        for (StatusItem item : KeptStore.get(context).everything()) if (name.equals(item.name)) n++;
        return n;
    }
}
