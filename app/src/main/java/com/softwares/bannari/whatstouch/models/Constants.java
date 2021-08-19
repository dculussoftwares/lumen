package com.softwares.bannari.whatstouch.models;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Environment;

import java.io.File;

public class Constants {

    public static final String SLOOP_IMG_DIR;
    public static final String SLOOP_VID_DIR;
    public static final String APP_NAME = "WhatsTouch";
    public static final File STATUS_DIR;
    public static final String WHATSUP_PACKAGE = "com.whatsapp";
    public static final String WHATSUP_BUSINESS_PACKAGE = "com.whatsapp.w4b";
    public static final String WHATSUP_GB_PACKAGE = "com.gbwhatsapp";
    public static String ENVIRONMENT_PATH = Environment.getExternalStorageDirectory().getAbsolutePath();
    public static String OLD_NORMAL_WHATSUP_PATH = ENVIRONMENT_PATH + "/WhatsApp/Media/.Statuses/";
    public static String OLD_BUSINESS_WHATSUP_PATH = ENVIRONMENT_PATH + "/WhatsApp Business/Media/.Statuses/";
    public static String OLD_GB_WHATSUP_PATH = ENVIRONMENT_PATH + "/GBWhatsApp/Media/.Statuses/";
    public static String NEW_NORMAL_WHATSUP_PATH = "Android%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2F.Statuses";
    public static String NEW_BUSINESS_WHATSUP_PATH = "Android%2Fmedia%2Fcom.whatsapp.w4b%2FWhatsApp Business%2FMedia%2F.Statuses";
    public static String NEW_GB_WHATSUP_PATH = "Android%2Fmedia%2Fcom.gbwhatsapp%2FGBWhatsApp%2FMedia%2F.Statuses";

    public static String NORMAL_WHATSUP_PATHs = new File(Constants.OLD_NORMAL_WHATSUP_PATH).exists() ? Constants.OLD_NORMAL_WHATSUP_PATH : Constants.NEW_NORMAL_WHATSUP_PATH;
    public static String BUSINESS_WHATSUP_PATHs = new File(Constants.OLD_BUSINESS_WHATSUP_PATH).exists() ? Constants.OLD_BUSINESS_WHATSUP_PATH : Constants.NEW_BUSINESS_WHATSUP_PATH;
    public static String GB_WHATSUP_PATHs = new File(Constants.OLD_GB_WHATSUP_PATH).exists() ? Constants.OLD_GB_WHATSUP_PATH : Constants.NEW_GB_WHATSUP_PATH;

    public static String NEW_SAVED_STATUS_IMAGES_PATH = ENVIRONMENT_PATH + File.separator + Environment.DIRECTORY_PICTURES + File.separator + APP_NAME + File.separator;
    public static String NEW_SAVED_STATUS_VIDEO_PATH = ENVIRONMENT_PATH + File.separator + Environment.DIRECTORY_MOVIES + File.separator + APP_NAME + File.separator + "VideoStatus/";

    //Environment.DIRECTORY_MOVIES, context.getString(R.string.app_name) + File.separator + "VideoStatus"

    public static String OLD_STATUS_SAVING_PATH = ENVIRONMENT_PATH + "/" + APP_NAME + "/";
    public static String STATUS_SAVING_PATH2 = ENVIRONMENT_PATH + "/" + APP_NAME;
    //    public static String CUT_VIDEO_SAVING_PATH = ENVIRONMENT_PATH + "/" + APP_NAME + "/Sliced Videos/";
    public static String CUT_VIDEO_SAVING_PATH = ENVIRONMENT_PATH + File.separator + Environment.DIRECTORY_MOVIES + File.separator + APP_NAME + File.separator + "SlicedVideos/";
    ;
    public static String VIDEO_CUT_FOLDER_NAME = "Slice_";
    public static String VIDEO_CUT_TOAST_MSG = "Saved to ";
    public static String VIEW_PAGER_MODEL = "ViewPagerModel";
    //    public static final String ADMOB_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110";
    public static String API_URL = "https://raw.githubusercontent.com/bannari-softwares/whatstouch-api/master/v1/ApplicationAds/";
    public static String VIEW_ALL_URL = "https://play.google.com/store/apps/developer?id=Natheeshkumar";
    private static Constants single_instance = null;
    private static PackageManager pm;
    public static int DEFAULT_VIDEO_CUT_LENGTH = 29;
    public static int ADS_BASE_CONSTANT = 8;

    public static final int REVIEW_MINIMUM_LAUNCH_TIMES = 5;
    public static final int REVIEW_MINIMUM_DAYS = 7;
    public static final int REVIEW_MINIMUM_LAUNCH_TIMES_TO_SHOW_AGAIN = 5;
    public static final int REVIEW_MINIMUM_DAYS_TO_SHOW_AGAIN = 10;
    public static final String REVIEW_FEEDBACK_EMAIL_ADDRESS = "bannarisoftwares@gmail.com";
    public static final String REVIEW_FEEDBACK_EMAIL_SUBJECT = "Feedback Mail";
    public static final String REVIEW_FEEDBACK_EMAIL_TEXT = "Dear Team, ";
    public static final String REVIEW_FEEDBACK_EMAIL_ERROR = "Something went wrong";


    public static final String ANALYTICS_BUTTON_EVENT = "BUTTON_PRESS_EVENT";
    public static final String ANALYTICS_API_ADS_CLICK_EVENT = "API_ADS_CLICK_EVENT";
    public static final String WHATSAPP_URIS = "WhatsAppUris";
    public static final String NORMAL_WHATSAPP_URIS = "NormalWhatsAppUris";
    public static final String BUSINESS_WHATSAPP_URIS = "BusinessWhatsAppUris";
    public static final String GB_WHATSAPP_URIS = "GBWhatsAppUris";

    public static final String DOWNLOAD_JOB_ACTION = "DOWNLOAD_JOB";
    public static final String DELETE_JOB_ACTION = "DELETE_JOB_ACTION";
    public static final String DELETE_JOB_ACTION_STATUS = "DELETE_JOB_ACTION_STATUS";
    public static final String DELETE_JOB_ACTION_END = "DELETE_JOB_ACTION_END";
    public static final String DELETE_JOB_PROGRESS_ACTION = "DELETE_JOB_PROGRESS_ACTION";
    public static final String DELETE_JOB_PROGRESS_COUNT = "DELETE_JOB_PROGRESS_COUNT";
    public static final String DELETE_JOB_PROGRESS_TOTAL_COUNT = "DELETE_JOB_PROGRESS_TOTAL_COUNT";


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
