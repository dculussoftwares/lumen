package com.softwares.bannari.whatstouch.models;

public enum WhatsappType {
    NormalWhatsapp(Constants.NEW_NORMAL_WHATSUP_PATH), BussinesWhatsapp(Constants.NEW_BUSINESS_WHATSUP_PATH), GBWhatsapp(Constants.NEW_GB_WHATSUP_PATH);

    private final String newStatusUriPath;

    WhatsappType(String newStatusUriPath) {
        this.newStatusUriPath = newStatusUriPath;
    }

    public String getNewStatusUriPath() {
        return newStatusUriPath;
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
