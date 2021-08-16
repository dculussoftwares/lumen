package com.softwares.bannari.whatstouch.helpers;

public interface DialogClickListener {
    void positiveClick(ActionDialog actionDialog);
    void negativeClick(ActionDialog actionDialog);
    void doNotAskAgain(boolean status);
}
