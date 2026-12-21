package com.softwares.bannari.whatstouch.data;

import static org.junit.Assert.assertEquals;

import com.softwares.bannari.whatstouch.models.MediaType;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FreeUpTest {
    private final Map<Long, String> sums = new HashMap<>();
    private final Set<Long> filed = new HashSet<>();

    private StatusItem item(long id, long keptAt, String sum) {
        StatusItem item = new StatusItem("u" + id, "f" + id + ".jpg", MediaType.PHOTO, keptAt, 100, null);
        item.keptId = id;
        item.keptUri = "u" + id;
        item.keptAtMs = keptAt;
        sums.put(id, sum);
        return item;
    }

    private List<Long> removed(List<StatusItem> oldAutos, StatusItem... all) {
        KeptMaintenance.Plan plan = KeptMaintenance.select(oldAutos, Arrays.asList(all), filed, i -> sums.get(i.keptId));
        List<Long> ids = new ArrayList<>();
        for (StatusItem i : plan.items) ids.add(i.keptId);
        Collections.sort(ids);
        return ids;
    }

    @Test
    public void oldAutoSaveAndNewerCopyNeverBothGo() {
        StatusItem old = item(1, 10, "a");
        StatusItem manual = item(2, 20, "a");
        assertEquals(Arrays.asList(1L), removed(Arrays.asList(old), old, manual));
    }

    @Test
    public void laterDuplicateGoesAndOriginalStays() {
        assertEquals(Arrays.asList(2L, 3L), removed(new ArrayList<>(), item(1, 10, "a"), item(2, 20, "a"), item(3, 30, "a")));
    }

    @Test
    public void favouriteAndAlbumCopiesStay() {
        StatusItem plain = item(1, 10, "a");
        StatusItem fav = item(2, 20, "a");
        fav.favourite = true;
        StatusItem inAlbum = item(3, 30, "a");
        filed.add(3L);
        assertEquals(Arrays.asList(1L), removed(new ArrayList<>(), plain, fav, inAlbum));
    }

    @Test
    public void unreadableCopyIsNotCountedAsTheOneThatStays() {
        assertEquals(new ArrayList<Long>(), removed(new ArrayList<>(), item(1, 10, null), item(2, 20, "a")));
    }

    @Test
    public void sameSizeButDifferentBytesStay() {
        assertEquals(new ArrayList<Long>(), removed(new ArrayList<>(), item(1, 10, "a"), item(2, 20, "b")));
    }

    @Test
    public void twoEntriesForOneFileAreNotDuplicates() {
        StatusItem first = item(1, 10, "a");
        StatusItem second = item(2, 20, "a");
        second.keptUri = first.keptUri;
        assertEquals(new ArrayList<Long>(), removed(new ArrayList<>(), first, second));
    }
}
