package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.FragmentActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.util.List;

/**
 * "Repost this status". Lumen only hands the file over; WhatsApp opens and the person confirms
 * there. Rows for apps that are not installed are left out.
 */
public final class RepostSheet {
    public interface Done {
        void onSent();
    }

    private RepostSheet() {
    }

    public static void show(final FragmentActivity activity, final List<StatusItem> items, final Done done) {
        if (items.isEmpty()) return;
        final BottomSheetDialog dialog = new BottomSheetDialog(activity, R.style.Lumen_BottomSheetDialog);
        View v = LayoutInflater.from(activity).inflate(R.layout.sheet_repost, null);
        dialog.setContentView(v);
        if (fromStudio(items)) {
            // The person's own video: no need to ask anyone.
            ((TextView) v.findViewById(R.id.repost_title)).setText(R.string.repost_studio_title);
            ((TextView) v.findViewById(R.id.repost_note)).setText(R.string.repost_studio_note);
        }

        boolean whatsapp = StatusRepository.isInstalled(activity, WhatsappType.NormalWhatsapp);
        boolean business = StatusRepository.isInstalled(activity, WhatsappType.BusinessWhatsapp);
        row(v, R.id.repost_whatsapp, whatsapp, R.drawable.ic_repost, R.string.repost_whatsapp, R.string.repost_whatsapp_sub,
                () -> send(activity, items, ShareHelper.Target.WHATSAPP_STATUS, dialog, done));
        row(v, R.id.repost_business, business, R.drawable.ic_repost, R.string.repost_business, R.string.repost_business_sub,
                () -> send(activity, items, ShareHelper.Target.BUSINESS_STATUS, dialog, done));
        row(v, R.id.repost_chat, whatsapp || business, R.drawable.ic_chat, R.string.repost_chat, R.string.repost_chat_sub,
                () -> send(activity, items, ShareHelper.Target.WHATSAPP_CHAT, dialog, done));
        row(v, R.id.repost_other, true, R.drawable.ic_share, R.string.repost_other, R.string.repost_other_sub,
                () -> send(activity, items, ShareHelper.Target.OTHER_APPS, dialog, done));
        dialog.show();
    }

    private static void row(View root, int id, boolean visible, int icon, int title, int sub, final Runnable onClick) {
        View row = root.findViewById(id);
        row.setVisibility(visible ? View.VISIBLE : View.GONE);
        ((ImageView) row.findViewById(R.id.sheet_row_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.sheet_row_title)).setText(title);
        ((TextView) row.findViewById(R.id.sheet_row_sub)).setText(sub);
        row.setOnClickListener(x -> onClick.run());
    }

    private static boolean fromStudio(List<StatusItem> items) {
        for (StatusItem item : items) if (!item.uri.contains("/share/studio_")) return false;
        return true;
    }

    private static void send(final FragmentActivity activity, final List<StatusItem> items, final ShareHelper.Target target,
                             final BottomSheetDialog dialog, final Done done) {
        final Context app = activity.getApplicationContext();
        setPreparing(dialog, true);
        Bg.load(() -> ShareHelper.prepare(app, items), uris -> {
            // Closing the sheet while it prepares cancels the send.
            if (activity.isFinishing() || activity.isDestroyed() || !dialog.isShowing()) return;
            if (uris == null || uris.isEmpty()) {
                setPreparing(dialog, false);
                Toast.makeText(activity, R.string.share_prepare_failed, Toast.LENGTH_LONG).show();
                return;
            }
            dialog.dismiss();
            ShareHelper.send(activity, uris, ShareHelper.allVideo(items), target);
            if (done != null) done.onSent();
        });
    }

    /** Blocks a second tap while the files are being copied. */
    private static void setPreparing(BottomSheetDialog dialog, boolean preparing) {
        for (int id : new int[]{R.id.repost_whatsapp, R.id.repost_business, R.id.repost_chat, R.id.repost_other}) {
            View row = dialog.findViewById(id);
            if (row == null) continue;
            row.setEnabled(!preparing);
            row.setAlpha(preparing ? 0.5f : 1f);
        }
        View label = dialog.findViewById(R.id.repost_preparing);
        if (label != null) label.setVisibility(preparing ? View.VISIBLE : View.GONE);
    }
}
