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
    public static final String ENVIRONMENT_PATH = Environment.getExternalStorageDirectory().getAbsolutePath();
    public static final String OLD_NORMAL_WHATSUP_PATH = ENVIRONMENT_PATH + "/WhatsApp/Media/.Statuses/";
    public static final String OLD_BUSINESS_WHATSUP_PATH = ENVIRONMENT_PATH + "/WhatsApp Business/Media/.Statuses/";
    public static final String OLD_GB_WHATSUP_PATH = ENVIRONMENT_PATH + "/GBWhatsApp/Media/.Statuses/";
    public static final String NEW_NORMAL_WHATSUP_PATH = "Android%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2F.Statuses";
    public static final String NEW_BUSINESS_WHATSUP_PATH = "Android%2Fmedia%2Fcom.whatsapp.w4b%2FWhatsApp Business%2FMedia%2F.Statuses";
    public static final String NEW_GB_WHATSUP_PATH = "Android%2Fmedia%2Fcom.gbwhatsapp%2FGBWhatsApp%2FMedia%2F.Statuses";
    public static final String NEW_SAVED_STATUS_IMAGES_PATH = ENVIRONMENT_PATH + File.separator + Environment.DIRECTORY_PICTURES + File.separator + APP_NAME + File.separator;
    public static final String NEW_SAVED_STATUS_VIDEO_PATH = ENVIRONMENT_PATH + File.separator + Environment.DIRECTORY_MOVIES + File.separator + APP_NAME + File.separator + "VideoStatus/";
    public static final String OLD_STATUS_SAVING_PATH = ENVIRONMENT_PATH + "/" + APP_NAME + "/";
    public static final String CUT_VIDEO_SAVING_PATH = ENVIRONMENT_PATH + File.separator + Environment.DIRECTORY_MOVIES + File.separator + APP_NAME + File.separator + "SlicedVideos/";
    public static final String VIDEO_CUT_FOLDER_NAME = "Slice_";
    public static final String VIEW_PAGER_MODEL = "ViewPagerModel";
    public static final String API_URL = "https://raw.githubusercontent.com/bannari-softwares/whatstouch-api/master/v1/ApplicationAds/";
    public static final String BACKEND_API_URL =  "http://172.105.55.122:30003/api/v1/";
    public static final String VIEW_ALL_URL = "https://play.google.com/store/apps/developer?id=Natheeshkumar";
    private static Constants single_instance = null;
    private static PackageManager pm;
    public static final int DEFAULT_VIDEO_CUT_LENGTH = 29;
    public static final int ADS_BASE_CONSTANT = 8;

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

    public static final String DOWNLOAD_JOB_ACTION = "DOWNLOAD_JOB";
    public static final String DELETE_JOB_ACTION = "DELETE_JOB_ACTION";
    public static final String DELETE_JOB_ACTION_STATUS = "DELETE_JOB_ACTION_STATUS";
    public static final String DELETE_JOB_PROGRESS_ACTION = "DELETE_JOB_PROGRESS_ACTION";
    public static final String DELETE_JOB_PROGRESS_COUNT = "DELETE_JOB_PROGRESS_COUNT";
    public static final String DELETE_JOB_PROGRESS_TOTAL_COUNT = "DELETE_JOB_PROGRESS_TOTAL_COUNT";

    public static final String CATEGORY_KEY = "CATEGORY_KEY";
    public static final String GROUP_ID_KEY = "GROUP_ID_KEY";
    public static final String CATEGORY_NAME= "CATEGORY_NAME";
    public static final String CATEGORY_GROUP_COUNT = "CATEGORY_GROUP_COUNT";
    public static final String CATEGORY_IMAGE_KEY = "CATEGORY_IMAGE_KEY";

    public static final String WHATSAPP_CONNECTION_TYPE = "WHATSAPP";
    public static final String TELEGRAM_CONNECTION_TYPE = "TELEGRAM";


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

    public final boolean isNormalWhatsupInstalled = isAppInstalled(WHATSUP_PACKAGE);
    public final boolean isWhatsupBusinessInstalled = isAppInstalled(WHATSUP_BUSINESS_PACKAGE);
    public final boolean isGBWhatsupInstalled = isAppInstalled(WHATSUP_GB_PACKAGE);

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
