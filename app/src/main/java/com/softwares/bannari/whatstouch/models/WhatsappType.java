package com.softwares.bannari.whatstouch.models;

public enum WhatsappType {
    NormalWhatsapp(Constants.NEW_NORMAL_WHATSUP_PATH, Constants.OLD_NORMAL_WHATSUP_PATH), BusinessWhatsapp(Constants.NEW_BUSINESS_WHATSUP_PATH, Constants.OLD_BUSINESS_WHATSUP_PATH), GBWhatsapp(Constants.NEW_GB_WHATSUP_PATH, Constants.OLD_GB_WHATSUP_PATH);

    private final String newStatusUriPath;
    private final String oldStatusUriPath;

    WhatsappType(String newStatusUriPath, String oldStatusUriPath) {
        this.newStatusUriPath = newStatusUriPath;
        this.oldStatusUriPath = oldStatusUriPath;
    }

    public String getNewStatusUriPath() {
        return newStatusUriPath;
    }

    public String getOldStatusUriPath() {
        return oldStatusUriPath;
    }

    public static WhatsappType toWhatsappType(String myEnumString) {
        try {
            return valueOf(myEnumString);
        } catch (Exception ex) {
            // For error cases
            return NormalWhatsapp;
        }
    }
}
