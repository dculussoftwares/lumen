package com.softwares.bannari.whatstouch.helpers;

import android.app.Activity;
import android.app.Dialog;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

import com.softwares.bannari.whatstouch.R;


public class ActionDialog {

    private TextView alertTitle;
    private TextView tvSubtitle;
    private final String positiveButtonMessage;
    private final String negativeButtonMessage;
    Button yesButton, noButton;
    DialogClickListener dialogClickListener;

    private final Activity activity;
    private Dialog dialog;


    public ActionDialog(String alertTitle, String alertSubject, String positiveButtonMessage,
                        String negativeButtonMessage, Activity activity, DialogClickListener dialogClickListener) {
        this.activity = activity;
        this.dialogClickListener = dialogClickListener;
        this.positiveButtonMessage = positiveButtonMessage;
        this.negativeButtonMessage = negativeButtonMessage;
        setDialog();
        findViews();
        setData(alertTitle, alertSubject);
    }


    public void showDialog() {
        dialog.show();
    }

    public void dismiss() {
        dialog.dismiss();
    }


    private void setDialog() {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.custom_dialog_box);
    }

    private void findViews() {
        alertTitle = dialog.findViewById(R.id.dialog_title);
        tvSubtitle = dialog.findViewById(R.id.dialog_subjects);
        yesButton = dialog.findViewById(R.id.dialog_positive_action);
        noButton = dialog.findViewById(R.id.dialog_negative_action);
    }

    private void setData(String title, String subtitle) {
        alertTitle.setText(title);
        tvSubtitle.setText(subtitle);
        yesButton.setText(positiveButtonMessage);
        yesButton.setOnClickListener(v -> dialogClickListener.positiveClick(this));
        noButton.setText(negativeButtonMessage);
        noButton.setOnClickListener(v -> dialogClickListener.negativeClick(this));
    }


}
