package com.softwares.bannari.whatstouch;

import static com.softwares.bannari.whatstouch.models.WhatsappType.BusinessWhatsapp;
import static com.softwares.bannari.whatstouch.models.WhatsappType.DualWhatsapp;
import static com.softwares.bannari.whatstouch.models.WhatsappType.NormalWhatsapp;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class StatusFolderTest {
    private static final String NEW = "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses";
    private static final String OLD = "primary:WhatsApp/Media/.Statuses";
    private static final String BIZ_NEW = "primary:Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses";
    private static final String BIZ_OLD = "primary:WhatsApp Business/Media/.Statuses";
    private static final List<String> NONE = Collections.emptyList();

    private static List<String> one(String id) {
        return Collections.singletonList(id);
    }

    @Test
    public void statusFolderInEitherLocation() {
        assertEquals(one(NEW), NormalWhatsapp.folderCandidates(NEW));
        assertEquals(one(OLD), NormalWhatsapp.folderCandidates(OLD));
        assertEquals(one(BIZ_NEW), BusinessWhatsapp.folderCandidates(BIZ_NEW));
        assertEquals(one(BIZ_OLD), BusinessWhatsapp.folderCandidates(BIZ_OLD));
    }

    @Test
    public void parentFolderIsSearched() {
        assertEquals(one(NEW), NormalWhatsapp.folderCandidates("primary:Android/media/com.whatsapp"));
        assertEquals(one(NEW), NormalWhatsapp.folderCandidates("primary:Android/media/com.whatsapp/WhatsApp/Media"));
        assertEquals(one(OLD), NormalWhatsapp.folderCandidates("primary:WhatsApp"));
        assertEquals(one(BIZ_OLD), BusinessWhatsapp.folderCandidates("primary:WhatsApp Business/Media"));
    }

    @Test
    public void wrongOrTooBroadFolder() {
        for (String id : Arrays.asList("primary:", "primary:Android", "primary:Android/media", "primary:DCIM",
                "primary:WhatsApp/Media/WhatsApp Images", BIZ_NEW, BIZ_OLD, "downloads", null)) {
            assertEquals(id, NONE, NormalWhatsapp.folderCandidates(id));
        }
        assertEquals(NONE, BusinessWhatsapp.folderCandidates(NEW));
        assertEquals(NONE, BusinessWhatsapp.folderCandidates("primary:WhatsApp"));
    }

    @Test
    public void cloneOnAnotherVolume() {
        String clone = "999:Android/media/com.whatsapp/WhatsApp/Media/.Statuses";
        assertEquals(one(clone), DualWhatsapp.folderCandidates(clone));
        assertEquals(one(clone), DualWhatsapp.folderCandidates("999:Android/media/com.whatsapp/WhatsApp/Media"));
        assertEquals(one("primary:Dual/WhatsApp/Media/.Statuses"), DualWhatsapp.folderCandidates("primary:Dual/WhatsApp"));
    }

    @Test
    public void dualNeverTakesTheMainApps() {
        for (String id : Arrays.asList(NEW, OLD, BIZ_NEW, BIZ_OLD, "primary:WhatsApp", "primary:WhatsApp/Media")) {
            assertEquals(id, NONE, DualWhatsapp.folderCandidates(id));
        }
    }
}
