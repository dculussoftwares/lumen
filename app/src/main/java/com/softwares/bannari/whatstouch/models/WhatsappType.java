package com.softwares.bannari.whatstouch.models;

public enum WhatsappType {
    NormalWhatsapp, BussinesWhatsapp, GBWhatsapp;
    public static WhatsappType toWhatsappType (String myEnumString) {
        try {
            return valueOf(myEnumString);
        } catch (Exception ex) {
            // For error cases
            return NormalWhatsapp;
        }
    }
}
