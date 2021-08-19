package com.softwares.bannari.whatstouch.helpers;

import android.app.Activity;
import android.app.Dialog;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import com.softwares.bannari.whatstouch.R;

import antonkozyriatskyi.circularprogressindicator.CircularProgressIndicator;

public class DeleteActionDialog {
    private TextView alertTitle;
    private TextView alertSubtitle;
    private ImageView helperImage;
    private int maxCount;


    private final Activity activity;
    private Dialog dialog;
    CircularProgressIndicator deleteProgressBar;


    public DeleteActionDialog(String alertTitle, String alertSubject, int maxCount, Activity activity) {
        this.maxCount = maxCount;
        this.activity = activity;

        setDialog();
        findViews();
        setData(alertTitle, alertSubject, maxCount);
    }


    public void showDialog() {
        dialog.show();
    }

    public void dismiss() {
        dialog.dismiss();
    }

    public void setProgressValue(int count) {
        deleteProgressBar.setCurrentProgress(Double.valueOf(count));
    }


    private void setDialog() {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.delete_dialog_box);
    }

    private void findViews() {
        alertTitle = dialog.findViewById(R.id.delete_dialog_title);
        alertSubtitle = dialog.findViewById(R.id.delete_dialog_subjects);
        deleteProgressBar = dialog.findViewById(R.id.deletedItem_progress_bar);

    }

    private void setData(String title, String subtitle, int maxCount) {
        alertTitle.setText(title);
        alertSubtitle.setText(subtitle);
        deleteProgressBar.setMaxProgress(Double.valueOf(maxCount));

    }
}
