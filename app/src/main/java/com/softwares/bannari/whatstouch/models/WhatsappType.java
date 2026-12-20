package com.softwares.bannari.whatstouch.models;

/**
 * The status folders Lumen can read. Each one needs its own folder permission. The enum name is
 * what we persist, so never rename a value.
 */
public enum WhatsappType {
    NormalWhatsapp(Constants.NEW_NORMAL_WHATSUP_PATH, Constants.OLD_NORMAL_WHATSUP_PATH, Constants.WHATSUP_PACKAGE),
    BusinessWhatsapp(Constants.NEW_BUSINESS_WHATSUP_PATH, Constants.OLD_BUSINESS_WHATSUP_PATH, Constants.WHATSUP_BUSINESS_PACKAGE),
    /** A dual or clone WhatsApp: the person picks its .Statuses folder themselves. */
    DualWhatsapp("Android%2Fmedia", Constants.ENVIRONMENT_PATH + "/", null);

    private final String newStatusUriPath;
    private final String oldStatusUriPath;
    private final String packageName;

    WhatsappType(String newStatusUriPath, String oldStatusUriPath, String packageName) {
        this.newStatusUriPath = newStatusUriPath;
        this.oldStatusUriPath = oldStatusUriPath;
        this.packageName = packageName;
    }

    public String getNewStatusUriPath() {
        return newStatusUriPath;
    }

    public String getOldStatusUriPath() {
        return oldStatusUriPath;
    }

    /** Null for the dual / clone source, which has no fixed package. */
    public String getPackageName() {
        return packageName;
    }

    /** Whether a picked folder id (e.g. primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses) belongs to this source. */
    public boolean matchesFolderId(String docId) {
        if (docId == null || !docId.endsWith(".Statuses")) return false;
        switch (this) {
            case NormalWhatsapp:
                return docId.contains("/com.whatsapp/");
            case BusinessWhatsapp:
                return docId.contains("/com.whatsapp.w4b/");
            default:
                return !docId.contains("/com.whatsapp/") && !docId.contains("/com.whatsapp.w4b/");
        }
    }
}
