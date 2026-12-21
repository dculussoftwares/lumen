package com.softwares.bannari.whatstouch.ui;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Hands files to other apps. Lumen never posts anything itself: WhatsApp opens and the person
 * confirms there. Files that still live in WhatsApp's folder are copied to our cache first, so the
 * other app gets a plain, readable file with no watermark and no changes.
 */
public final class ShareHelper {
    public enum Target {WHATSAPP_STATUS, BUSINESS_STATUS, WHATSAPP_CHAT, OTHER_APPS, ANY}

    private ShareHelper() {
    }

    /** Call on a background thread. Returns one shareable uri per item, or none if any of them fails. */
    public static ArrayList<Uri> prepare(Context context, List<StatusItem> items) {
        ArrayList<Uri> out = new ArrayList<>();
        File dir = new File(context.getCacheDir(), "share");
        if (!dir.exists() && !dir.mkdirs()) return out;
        File[] old = dir.listFiles();
        // Folders belong to Long video, which cleans them itself.
        if (old != null) for (File f : old) if (f.isFile() && System.currentTimeMillis() - f.lastModified() > 60 * 60 * 1000L) f.delete();
        for (StatusItem item : items) {
            Uri uri = prepareOne(context, item, dir);
            // Sending only some of them would leave a gap, so send nothing.
            if (uri == null) return new ArrayList<>();
            out.add(uri);
        }
        return out;
    }

    private static Uri prepareOne(Context context, StatusItem item, File dir) {
        // Long video clips are already plain files in our share folder.
        Uri own = Uri.parse(item.uri);
        if ((context.getPackageName() + ".provider").equals(own.getAuthority())
                && own.getPath() != null && own.getPath().contains("/studio_")) {
            return own;
        }
        File tmp = null;
        try {
            String ext = item.name.contains(".") ? item.name.substring(item.name.lastIndexOf('.')) : (item.isVideo() ? ".mp4" : ".jpg");
            File dest = new File(dir, "status_" + Math.abs(item.uri.hashCode()) + ext);
            if (!dest.exists() || dest.length() == 0) {
                // Copy aside and rename, so a half-copied file is never picked up later.
                tmp = File.createTempFile("status_", ".tmp", dir);
                try (InputStream in = com.softwares.bannari.whatstouch.data.KeepStoreAccess.open(context, item.playableUri());
                     OutputStream out = new FileOutputStream(tmp)) {
                    if (in == null) return null;
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                if (!tmp.renameTo(dest)) return null;
            }
            return FileProvider.getUriForFile(context, context.getPackageName() + ".provider", dest);
        } catch (Exception e) {
            Log.w("ShareHelper", "prepare failed for " + item.name, e);
            return null;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            if (tmp != null) tmp.delete();
        }
    }

    public static void send(Context context, List<Uri> uris, boolean video, Target target) {
        if (uris.isEmpty()) {
            android.widget.Toast.makeText(context, R.string.share_prepare_failed, android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        boolean multiple = uris.size() > 1;
        Intent intent = new Intent(multiple ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND);
        String type = typeOf(context, uris, video);
        intent.setType(type);
        if (multiple) intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<>(uris));
        else intent.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ClipData clip = ClipData.newRawUri("", uris.get(0));
        for (int i = 1; i < uris.size(); i++) clip.addItem(new ClipData.Item(uris.get(i)));
        intent.setClipData(clip);

        try {
            switch (target) {
                case WHATSAPP_STATUS:
                    intent.setPackage(WhatsappType.NormalWhatsapp.getPackageName());
                    context.startActivity(intent);
                    break;
                case BUSINESS_STATUS:
                    intent.setPackage(WhatsappType.BusinessWhatsapp.getPackageName());
                    context.startActivity(intent);
                    break;
                case WHATSAPP_CHAT:
                    if (!StatusRepository.isInstalled(context, WhatsappType.NormalWhatsapp)) {
                        intent.setPackage(WhatsappType.BusinessWhatsapp.getPackageName());
                        context.startActivity(intent);
                        break;
                    }
                    Intent chat = new Intent(intent);
                    chat.setComponent(new ComponentName(WhatsappType.NormalWhatsapp.getPackageName(), "com.whatsapp.ContactPicker"));
                    try {
                        context.startActivity(chat);
                    } catch (ActivityNotFoundException | SecurityException e) {
                        // That screen name is WhatsApp's own and can change.
                        intent.setPackage(WhatsappType.NormalWhatsapp.getPackageName());
                        context.startActivity(intent);
                    }
                    break;
                case OTHER_APPS: {
                    Intent chooser = Intent.createChooser(intent, context.getString(R.string.share_to));
                    chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, new ComponentName[]{
                            new ComponentName(WhatsappType.NormalWhatsapp.getPackageName(), "com.whatsapp.ContactPicker")});
                    context.startActivity(chooser);
                    break;
                }
                default:
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_to)));
            }
        } catch (ActivityNotFoundException e) {
            android.widget.Toast.makeText(context, R.string.share_no_app, android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private static String typeOf(Context context, List<Uri> uris, boolean video) {
        if (video) return "video/*";
        for (Uri uri : uris) {
            String type = context.getContentResolver().getType(uri);
            if (type == null || !type.startsWith("image/")) return "*/*";
        }
        return "image/*";
    }

    public static boolean allVideo(List<StatusItem> items) {
        for (StatusItem i : items) if (i.type != MediaType.VIDEO) return false;
        return !items.isEmpty();
    }
}
