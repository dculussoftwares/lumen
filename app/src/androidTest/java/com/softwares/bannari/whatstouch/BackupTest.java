package com.softwares.bannari.whatstouch;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptBackup;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.models.MediaType;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Works with the gallery switch off, so it leaves nothing in the gallery and needs no permission. */
@RunWith(AndroidJUnit4.class)
public class BackupTest {
    private Context context;
    private KeptStore store;

    @Before
    public void emptyLibrary() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        store = KeptStore.get(context);
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
        new LumenPrefs(context).setShowInGallery(false);
        clear();
    }

    @After
    public void clear() {
        for (StatusItem item : store.everything()) {
            KeepManager.remove(context, item);
            store.delete(item.keptId);
        }
        for (KeptStore.Album album : store.albums()) store.deleteAlbum(album.id);
    }

    private long keep(int seed) throws IOException {
        File f = new File(context.getCacheDir(), "backup_src_" + seed + ".jpg");
        byte[] bytes = new byte[1000 + seed];
        Arrays.fill(bytes, (byte) seed);
        try (OutputStream out = new FileOutputStream(f)) {
            out.write(bytes);
        }
        long id = KeepManager.keepOne(context, new StatusItem(Uri.fromFile(f).toString(), f.getName(), MediaType.PHOTO,
                System.currentTimeMillis(), f.length(), null), KeptStore.ORIGIN_MANUAL);
        assertTrue(f.delete());
        assertTrue(id > 0);
        return id;
    }

    private byte[] backup() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        KeptBackup.write(context, out, new AtomicBoolean(), (d, t) -> { });
        return out.toByteArray();
    }

    private KeptBackup.Result restore(byte[] zip) throws IOException {
        return KeptBackup.restore(context, new ByteArrayInputStream(zip), new AtomicBoolean(), (d, t) -> { });
    }

    private byte[] read(StatusItem item) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = context.getContentResolver().openInputStream(Uri.parse(item.keptUri))) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    @Test
    public void bringsBackFilesFavouritesAlbumsAndDates() throws Exception {
        long a = keep(1), b = keep(2);
        store.setFavourite(a, true);
        store.setAlbum(b, store.createAlbum("Family"));
        long keptAt = store.byId(a).keptAtMs;
        byte[] original = read(store.byId(a));
        byte[] zip = backup();
        clear();
        assertEquals(0, store.everything().size());

        assertEquals(2, restore(zip).done);
        List<StatusItem> favourites = store.library(KeptStore.FILTER_FAVOURITES, -1);
        assertEquals(1, favourites.size());
        assertEquals(keptAt, favourites.get(0).keptAtMs);
        assertArrayEquals(original, read(favourites.get(0)));
        assertEquals(1, store.albums().size());
        assertEquals("Family", store.albums().get(0).name);
        assertEquals(1, store.albums().get(0).count);
    }

    @Test
    public void restoringTwiceAddsNothingAndKeepsNewerChoices() throws Exception {
        long a = keep(3);
        byte[] zip = backup();
        store.setFavourite(a, true);
        KeptBackup.Result r = restore(zip);
        assertEquals(0, r.done);
        assertEquals(1, r.already);
        assertEquals(1, store.everything().size());
        assertTrue("favourite set after the backup stays", store.byId(a).favourite);
    }

    @Test
    public void otherFilesAreRefused() throws Exception {
        for (byte[] bad : new byte[][]{{}, "not a zip at all".getBytes()}) {
            try {
                restore(bad);
                fail("accepted");
            } catch (KeptBackup.NotABackupException expected) {
                assertEquals(0, store.everything().size());
            }
        }
    }

    @Test
    public void aCutOffBackupReportsAnErrorAndAddsNoBrokenFile() throws Exception {
        keep(4);
        byte[] zip = backup();
        clear();
        try {
            // Ends inside the photo.
            restore(Arrays.copyOf(zip, zip.length / 2 + 200));
            fail("accepted");
        } catch (IOException expected) {
            assertEquals(0, store.everything().size());
        }
    }

    @Test
    public void cancelStopsTheBackup() throws Exception {
        keep(5);
        try {
            KeptBackup.write(context, new ByteArrayOutputStream(), new AtomicBoolean(true), (d, t) -> { });
            fail("not cancelled");
        } catch (KeptBackup.CancelledException expected) {
            assertEquals(1, store.everything().size());
        }
    }

    @Test
    public void manyKeptAtOnceNeverShareAFile() throws Exception {
        Set<String> files = new HashSet<>();
        for (int i = 10; i < 210; i++) assertTrue(files.add(store.byId(keep(i)).keptUri));
        assertNotEquals(0, files.size());
    }
}
