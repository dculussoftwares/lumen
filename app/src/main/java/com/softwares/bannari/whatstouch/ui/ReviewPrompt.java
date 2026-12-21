package com.softwares.bannari.whatstouch.ui;

import android.app.Activity;

import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.utils.Bg;

/** Google's review card, asked once the person has actually kept a few things. Google decides if it shows. */
public final class ReviewPrompt {
    private static final int MIN_KEPT = 5;
    private static final int MIN_VISITS = 3;
    private static final long GAP_MS = 60L * 24 * 60 * 60 * 1000;

    private ReviewPrompt() {
    }

    static boolean due(long kept, int visits, long askedAt, long now) {
        return kept >= MIN_KEPT && visits >= MIN_VISITS && now - askedAt >= GAP_MS;
    }

    public static void maybeAsk(Activity activity) {
        final LumenPrefs prefs = new LumenPrefs(activity);
        final android.content.Context app = activity.getApplicationContext();
        Bg.load(() -> due(KeptStore.get(app).stats()[0], prefs.sessions(), prefs.reviewAskedAt(), System.currentTimeMillis()), due -> {
            if (due == null || !due || activity.isFinishing() || activity.isDestroyed()) return;
            prefs.setReviewAskedAt(System.currentTimeMillis());
            ReviewManager manager = ReviewManagerFactory.create(activity);
            manager.requestReviewFlow().addOnSuccessListener(info -> {
                if (!activity.isFinishing() && !activity.isDestroyed()) manager.launchReviewFlow(activity, info);
            });
        });
    }
}
