package com.softwares.bannari.whatstouch.models;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Environment;

import java.io.File;

public class Constants {

    public static final String SLOOP_IMG_DIR;
    public static final int NUMBER_OF_ADS = 2;
    public static final String SLOOP_VID_DIR;
    public static final String APP_NAME = "Whatskit";
    public static final File STATUS_DIR;
    public static final String WHATSUP_PACKAGE = "com.whatsapp";
    public static final String WHATSUP_BUSINESS_PACKAGE = "com.whatsapp.w4b";
    public static final String WHATSUP_GB_PACKAGE = "com.gbwhatsapp";
    public static String ENVIRONMENT_PATH = Environment.getExternalStorageDirectory().getAbsolutePath();
    public static String NORMAL_WHATSUP_PATH = ENVIRONMENT_PATH + "/WhatsApp/Media/.Statuses/";
    public static String BUSINESS_WHATSUP_PATH = ENVIRONMENT_PATH + "/WhatsApp Business/Media/.Statuses/";
    public static String GB_WHATSUP_PATH = ENVIRONMENT_PATH + "/GBWhatsApp/Media/.Statuses/";
    public static String STATUS_SAVING_PATH = ENVIRONMENT_PATH + "/" + APP_NAME + "/";
    public static String CUT_VIDEO_SAVING_PATH = ENVIRONMENT_PATH + "/" + APP_NAME + "/Cut Videos/";
    public static String VIDEO_CUT_FOLDER_NAME = "Cut_";
    public static String VIDEO_CUT_TOAST_MSG = "Saved to ";
    public static String VIEW_PAGER_MODEL = "ViewPagerModel";
    public static final String ADMOB_AD_UNIT_ID = "/6499/example/native";
    //    public static final String ADMOB_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110";
    public static String API_URL = "https://raw.githubusercontent.com/bannari-softwares/whatstouch-api/master/v1/ApplicationAds/";
    public static String VIEW_ALL_URL = "www.viewall.com/";
    public static String APPLICATION_URL = "www.appurl.com";
    private static Constants single_instance = null;
    private static PackageManager pm;
    public static int DEFAULT_VIDEO_CUT_LENGTH = 30;

    public static final int REVIEW_MINIMUM_LAUNCH_TIMES = 5;
    public static final int REVIEW_MINIMUM_DAYS = 7;
    public static final int REVIEW_MINIMUM_LAUNCH_TIMES_TO_SHOW_AGAIN = 5;
    public static final int REVIEW_MINIMUM_DAYS_TO_SHOW_AGAIN = 10;
    public static final String REVIEW_FEEDBACK_EMAIL_ADDRESS = "bannarisoftwares@gmail.com";
    public static final String REVIEW_FEEDBACK_EMAIL_SUBJECT = "Feedback Mail";
    public static final String REVIEW_FEEDBACK_EMAIL_TEXT = "Dear Team, ";
    public static final String REVIEW_FEEDBACK_EMAIL_ERROR = "Something went wrong";

    public static final String MAIN_ACTIVITY_SCREEN_NAME = "ENTRY POINT SCREEN";
    public static final String ANALYTICS_BUTTON_EVENT = "BUTTON_PRESS_EVENT";
    public static final String ANALYTICS_USAGE_PERMISSION = "USAGE_PERMISSION_EVENT";
    public static final String ANALYTICS_VIEW_ACTIVITY = "ANALYTICS_VIEW_ACTIVITY";
    public static final String ANALYTICS_APP_RATING_DIALOG = "ANALYTICS_APP_RATING_DIALOG";
    public static final String ANALYTICS_APP_RATING_VALUE = "ANALYTICS_APP_RATING_VALUE";

    public static final String ANALYTICS_API_ADS_CLICK_EVENT = "API_ADS_CLICK_EVENT";

    static {
        String sb = Environment.getExternalStorageDirectory() +
                File.separator +
                "WhatsApp/Media/.Statuses";
        STATUS_DIR = new File(sb);
        SLOOP_IMG_DIR = Environment.getExternalStorageDirectory() +
                File.separator +
                "Image Status";
        SLOOP_VID_DIR = Environment.getExternalStorageDirectory() +
                File.separator +
                "Video Status ";
    }

    public boolean isNormalWhatsupInstalled = isAppInstalled(WHATSUP_PACKAGE);
    public boolean isWhatsupBusinessInstalled = isAppInstalled(WHATSUP_BUSINESS_PACKAGE);
    public boolean isGBWhatsupInstalled = isAppInstalled(WHATSUP_GB_PACKAGE);

    public static Constants getConstants(Context context) {
        pm = context.getPackageManager();
        if (single_instance == null)
            single_instance = new Constants();
        return single_instance;
    }

    private boolean isAppInstalled(String uri) {

        boolean app_installed;
        try {
            pm.getPackageInfo(uri, PackageManager.GET_ACTIVITIES);
            app_installed = true;
        } catch (PackageManager.NameNotFoundException e) {
            app_installed = false;
        }
        return app_installed;
    }


}
