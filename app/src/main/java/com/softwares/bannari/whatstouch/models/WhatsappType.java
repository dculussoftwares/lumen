package com.softwares.bannari.whatstouch.models;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The status folders Lumen can read. Each one needs its own folder permission. The enum name is
 * what we persist, so never rename a value.
 *
 * <p>WhatsApp has used two locations, both relative to shared storage: the current one under
 * Android/media and the older one at the top level. Which one a phone has depends on the WhatsApp
 * version, so both are always tried.
 */
public enum WhatsappType {
    NormalWhatsapp(Constants.WHATSUP_PACKAGE,
            "Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
            "WhatsApp/Media/.Statuses"),
    BusinessWhatsapp(Constants.WHATSUP_BUSINESS_PACKAGE,
            "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses",
            "WhatsApp Business/Media/.Statuses"),
    /** A dual or clone WhatsApp: the person picks its .Statuses folder themselves. */
    DualWhatsapp(null);

    private static final String STATUSES = ".Statuses";

    private final String packageName;
    private final List<String> standardPaths;

    WhatsappType(String packageName, String... standardPaths) {
        this.packageName = packageName;
        this.standardPaths = Arrays.asList(standardPaths);
    }

    /** Null for the dual / clone source, which has no fixed package. */
    public String getPackageName() {
        return packageName;
    }

    /** Where this app's statuses can be, newest location first. Empty for the dual / clone source. */
    public List<String> getStandardPaths() {
        return standardPaths;
    }

    /**
     * Folder ids that could hold this source's statuses, given the folder the person picked (ids
     * look like primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses). The picked folder may
     * be .Statuses itself or one of the WhatsApp folders above it. Empty means wrong folder; the
     * caller still has to check that a candidate below the picked folder exists.
     */
    public List<String> folderCandidates(String pickedId) {
        List<String> out = new ArrayList<>();
        if (pickedId == null) return out;
        int colon = pickedId.indexOf(':');
        if (colon < 0) return out;
        String volume = pickedId.substring(0, colon + 1);
        String path = pickedId.substring(colon + 1);
        while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        boolean primary = volume.equals("primary:");
        String last = path.substring(path.lastIndexOf('/') + 1);

        if (this == DualWhatsapp) {
            // The main apps' own folders belong to their own rows.
            if (primary && belongsToMainApp(path)) return out;
            if (last.equals(STATUSES)) {
                out.add(pickedId);
            } else if (last.equals("Media")) {
                out.add(volume + path + "/" + STATUSES);
            } else if (last.equals("WhatsApp") || last.equals("WhatsApp Business")) {
                out.add(volume + path + "/Media/" + STATUSES);
            }
            return out;
        }

        if (last.equals(STATUSES)) {
            boolean ownPackage = ("/" + path + "/").contains("/" + packageName + "/");
            if (ownPackage || (primary && standardPaths.contains(path))) out.add(pickedId);
            return out;
        }
        // A parent folder. Android/media and above are too broad to accept.
        if (!primary || path.isEmpty() || path.equals("Android") || path.equals("Android/media")) return out;
        for (String standard : standardPaths) {
            if (standard.startsWith(path + "/")) out.add(volume + standard);
        }
        return out;
    }

    private static boolean belongsToMainApp(String path) {
        for (WhatsappType type : new WhatsappType[]{NormalWhatsapp, BusinessWhatsapp}) {
            for (String standard : type.standardPaths) {
                if (standard.equals(path) || standard.startsWith(path + "/")) return true;
            }
        }
        return false;
    }
}
