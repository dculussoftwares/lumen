package com.softwares.bannari.whatstouch.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;
import com.softwares.bannari.whatstouch.data.VideoClipper;
import com.softwares.bannari.whatstouch.helpers.DarkScreen;
import com.softwares.bannari.whatstouch.helpers.HandlesInsets;
import com.softwares.bannari.whatstouch.view.ClipRangeView;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Photo and video viewer. Dark, no ads. Swipe between statuses; keep, repost or share the one on
 * screen; for videos, choose a window and keep just that clip.
 */
public class ViewerActivity extends LocalizationActivity implements HandlesInsets, DarkScreen {
    private static final String EXTRA_INDEX = "index";
    private static final int FRAMES = 8;

    public static void open(Activity from, List<StatusItem> items, int index) {
        ViewerSession.items = new ArrayList<>(items);
        from.startActivity(new Intent(from, ViewerActivity.class).putExtra(EXTRA_INDEX, Math.max(0, index)));
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private List<StatusItem> items;
    private ViewPager2 pager;
    private PagerAdapter adapter;
    private ExoPlayer player;
    private int current = -1;

    private TextView title, sub, clock, timeVideo, timePhoto, state, range;
    private ImageButton favourite, delete;
    private SeekBar seek;
    private View videoBlock, photoBlock;
    private ClipRangeView clip;
    private MaterialButton keep, repost, share;
    private long durationMs;
    private boolean userSeeking;
    private boolean kept; // the current item is (now) in the library
    private final AtomicBoolean cutting = new AtomicBoolean(false);
    private final AtomicBoolean cancelCut = new AtomicBoolean(false);
    private int frameToken;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            main.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        items = ViewerSession.items;
        if (items == null || items.isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_viewer);
        View root = findViewById(R.id.viewer_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, w) -> {
            Insets bars = w.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        title = findViewById(R.id.viewer_title);
        sub = findViewById(R.id.viewer_sub);
        clock = findViewById(R.id.viewer_clock);
        timeVideo = findViewById(R.id.viewer_time_video);
        timePhoto = findViewById(R.id.viewer_time_photo);
        state = findViewById(R.id.viewer_state);
        range = findViewById(R.id.viewer_range);
        favourite = findViewById(R.id.viewer_favourite);
        delete = findViewById(R.id.viewer_delete);
        seek = findViewById(R.id.viewer_seek);
        videoBlock = findViewById(R.id.viewer_video_block);
        photoBlock = findViewById(R.id.viewer_photo_block);
        clip = findViewById(R.id.viewer_clip);
        keep = findViewById(R.id.viewer_keep);
        repost = findViewById(R.id.viewer_repost);
        share = findViewById(R.id.viewer_share);

        player = new ExoPlayer.Builder(this).build();
        player.setRepeatMode(Player.REPEAT_MODE_OFF);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int s) {
                if (s == Player.STATE_READY && player.getDuration() > 0 && durationMs <= 0) {
                    durationMs = player.getDuration();
                    onDurationKnown();
                }
                if (s == Player.STATE_ENDED) {
                    player.seekTo(clipStartMs());
                    player.pause();
                }
                refreshPlayButton();
            }

            @Override
            public void onIsPlayingChanged(boolean playing) {
                refreshPlayButton();
            }

            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                Snackbar.make(findViewById(R.id.viewer_root), R.string.video_error, Snackbar.LENGTH_LONG).show();
            }
        });

        pager = findViewById(R.id.viewer_pager);
        adapter = new PagerAdapter();
        pager.setAdapter(adapter);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                show(position);
            }
        });
        int start = Math.min(getIntent().getIntExtra(EXTRA_INDEX, 0), items.size() - 1);
        pager.setCurrentItem(Math.max(0, start), false);
        if (start == 0) show(0);

        findViewById(R.id.viewer_back).setOnClickListener(v -> finish());
        favourite.setOnClickListener(v -> toggleFavourite());
        delete.setOnClickListener(v -> confirmDelete());
        keep.setOnClickListener(v -> keepCurrent(false));
        findViewById(R.id.viewer_whole).setOnClickListener(v -> keepCurrent(true));
        repost.setOnClickListener(v -> repost());
        share.setOnClickListener(v -> shareCurrent());

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int p, boolean fromUser) {
                if (fromUser && durationMs > 0) player.seekTo(durationMs * p / 1000);
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                userSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                userSeeking = false;
            }
        });
        clip.setListener((s, e, fromUser) -> {
            updateRangeText();
            if (fromUser && durationMs > 0) player.seekTo((long) (s * durationMs));
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        main.post(tick);
    }

    @Override
    protected void onStop() {
        main.removeCallbacks(tick);
        if (player != null) player.pause();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        cancelCut.set(true);
        main.removeCallbacksAndMessages(null);
        if (player != null) player.release();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ paging

    private StatusItem item() {
        return current >= 0 && current < items.size() ? items.get(current) : null;
    }

    private void show(int position) {
        if (position == current || position < 0 || position >= items.size()) return;
        current = position;
        StatusItem item = items.get(position);
        Context c = this;
        kept = item.kept;
        durationMs = Math.max(0, item.durationMs);

        title.setText(UiBits.title(c, item).replaceAll(" · .*$", ""));
        String when = item.isFromLibrary()
                ? getString(R.string.kept_on, DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(item.keptAtMs)))
                : getString(R.string.viewed_today, DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(item.modifiedMs)));
        sub.setText(getString(R.string.viewer_position, position + 1, items.size(), when));

        boolean video = item.isVideo();
        videoBlock.setVisibility(video ? View.VISIBLE : View.GONE);
        photoBlock.setVisibility(video ? View.GONE : View.VISIBLE);
        clip.setRange(0f, 1f);
        clip.setFrames(Collections.emptyList());
        player.stop();
        player.clearMediaItems();
        player.setPlayWhenReady(false);
        attachPlayer();
        if (video) {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(item.playableUri())));
            player.prepare();
            loadFrames(item);
            onDurationKnown();
        }
        renderState();
    }

    /** Hooks the single player to the PlayerView of the page on screen (and detaches it elsewhere). */
    private void attachPlayer() {
        RecyclerView rv = (RecyclerView) pager.getChildAt(0);
        for (int i = 0; i < rv.getChildCount(); i++) {
            RecyclerView.ViewHolder h = rv.getChildViewHolder(rv.getChildAt(i));
            if (h instanceof PageHolder) ((PageHolder) h).bindPlayer(h.getBindingAdapterPosition() == current ? player : null);
        }
        if (rv.getChildCount() == 0) rv.post(this::attachPlayer);
    }

    private void renderState() {
        StatusItem item = item();
        if (item == null) return;
        Context c = this;
        long now = System.currentTimeMillis();
        boolean library = item.isFromLibrary();
        TextView pill = item.isVideo() ? timeVideo : timePhoto;
        timeVideo.setVisibility(View.GONE);
        timePhoto.setVisibility(View.GONE);
        if (!library && !kept) {
            pill.setVisibility(View.VISIBLE);
            boolean urgent = item.isUrgent(now);
            pill.setText(TimeLeft.label(c, item.timeLeftMs(now)));
            pill.setBackgroundResource(urgent ? R.drawable.bg_pill_alert : R.drawable.bg_pill_soft);
            pill.setTextColor(ContextCompat.getColor(c, urgent ? R.color.lumen_alert : R.color.lumen_action));
        }
        state.setText(kept ? getString(R.string.kept_size, UiBits.size(c, item.sizeBytes))
                : getString(R.string.not_kept_yet, UiBits.size(c, item.sizeBytes)));
        favourite.setVisibility(View.VISIBLE);
        favourite.setImageResource(item.favourite ? R.drawable.ic_star_filled : R.drawable.ic_star);
        favourite.setContentDescription(getString(item.favourite ? R.string.remove_favourite : R.string.add_favourite));
        delete.setVisibility(library ? View.VISIBLE : View.GONE);

        boolean video = item.isVideo();
        keep.setText(kept ? R.string.kept_pill : (video ? R.string.keep_clip : R.string.keep));
        keep.setIconResource(kept ? R.drawable.ic_check : R.drawable.ic_bookmark);
        keep.setEnabled(!kept);
        findViewById(R.id.viewer_whole).setVisibility(video && !kept ? View.VISIBLE : View.GONE);
        clip.setVisibility(video && !kept ? View.VISIBLE : View.GONE);
        range.setVisibility(video && !kept ? View.VISIBLE : View.GONE);
        updateRangeText();
        if (video) {
            long left = item.timeLeftMs(now);
            timeVideo.setVisibility(!library && !kept ? View.VISIBLE : View.GONE);
            if (!library && !kept) {
                boolean urgent = item.isUrgent(now);
                timeVideo.setText(TimeLeft.label(c, left));
                timeVideo.setBackgroundResource(urgent ? R.drawable.bg_pill_alert : R.drawable.bg_pill_soft);
                timeVideo.setTextColor(ContextCompat.getColor(c, urgent ? R.color.lumen_alert : R.color.lumen_action));
            }
        }
    }

    // ------------------------------------------------------------------ video

    private void onDurationKnown() {
        if (durationMs <= 0) return;
        clip.setMinFraction(Math.min(0.5f, 1000f / durationMs));
        updateRangeText();
        updateProgress();
    }

    private long clipStartMs() {
        return (long) (clip.start() * Math.max(durationMs, 0));
    }

    private long clipEndMs() {
        return clip.end() >= 0.999f ? durationMs : (long) (clip.end() * durationMs);
    }

    private boolean isWhole() {
        return clip.start() <= 0.001f && clip.end() >= 0.999f;
    }

    private void updateRangeText() {
        if (durationMs <= 0) {
            range.setText("");
            return;
        }
        long s = clipStartMs(), e = clipEndMs();
        range.setText(isWhole() ? getString(R.string.clip_range_whole, TimeLeft.clock(durationMs))
                : getString(R.string.clip_range, TimeLeft.clock(s), TimeLeft.clock(e), Math.round((e - s) / 1000f)));
    }

    private void updateProgress() {
        StatusItem item = item();
        if (item == null || !item.isVideo() || durationMs <= 0) return;
        long pos = player.getCurrentPosition();
        if (player.isPlaying() && !isWhole() && pos >= clipEndMs()) {
            player.seekTo(clipStartMs());
            pos = clipStartMs();
        }
        if (!userSeeking) seek.setProgress((int) (1000L * pos / durationMs));
        clip.setPlayhead(pos / (float) durationMs);
        clock.setText(getString(R.string.clock_pair, TimeLeft.clock(pos), TimeLeft.clock(durationMs)));
    }

    private void refreshPlayButton() {
        RecyclerView rv = (RecyclerView) pager.getChildAt(0);
        for (int i = 0; i < rv.getChildCount(); i++) {
            RecyclerView.ViewHolder h = rv.getChildViewHolder(rv.getChildAt(i));
            if (h instanceof PageHolder && h.getBindingAdapterPosition() == current) {
                ((PageHolder) h).showPlayButton(item() != null && item().isVideo() && !player.isPlaying());
            }
        }
    }

    private void togglePlay() {
        if (player.isPlaying()) {
            player.pause();
        } else {
            if (!isWhole() && (player.getCurrentPosition() < clipStartMs() || player.getCurrentPosition() >= clipEndMs())) player.seekTo(clipStartMs());
            player.play();
        }
    }

    private void loadFrames(final StatusItem item) {
        final int token = ++frameToken;
        final Context app = getApplicationContext();
        Bg.load(() -> {
            List<Bitmap> out = new ArrayList<>();
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(app, Uri.parse(item.playableUri()));
                String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                long dur = d == null ? 0 : Long.parseLong(d);
                for (int i = 0; i < FRAMES && dur > 0; i++) {
                    long at = (long) ((i + 0.5f) / FRAMES * dur) * 1000L;
                    Bitmap b = VideoClipper.frameAt(r, at, 120);
                    if (b != null) out.add(b);
                }
                if (dur > 0) item.durationMs = dur;
            } catch (Exception ignored) {
            } finally {
                try {
                    r.release();
                } catch (Exception ignored) {
                }
            }
            return out;
        }, frames -> {
            if (isFinishing() || token != frameToken || frames == null) return;
            clip.setFrames(frames);
            if (durationMs <= 0 && item.durationMs > 0) {
                durationMs = item.durationMs;
                onDurationKnown();
            }
        });
    }

    // ------------------------------------------------------------------ actions

    private void keepCurrent(boolean whole) {
        final StatusItem item = item();
        if (item == null || kept || cutting.get()) return;
        final Context app = getApplicationContext();
        final boolean cut = item.isVideo() && !whole && !isWhole();
        final long s = clipStartMs(), e = clipEndMs();
        cutting.set(true);
        cancelCut.set(false);
        keep.setEnabled(false);
        keep.setText(R.string.preparing);
        Bg.load(() -> cut ? KeepManager.keepClip(app, item, s, e, cancelCut) : KeepManager.keepOne(app, item, KeptStore.ORIGIN_MANUAL), id -> {
            cutting.set(false);
            if (isFinishing()) return;
            View root = findViewById(R.id.viewer_root);
            if (id == null || id == -1) {
                Snackbar.make(root, cut ? R.string.clip_failed : R.string.keep_failed, Snackbar.LENGTH_LONG).show();
                renderState();
                return;
            }
            if (!cut) {
                kept = true;
                item.kept = true;
            }
            Snackbar.make(root, cut ? getString(R.string.clip_saved, TimeLeft.clock(e - s)) : getString(R.string.kept_snack_one, UiBits.size(app, item.sizeBytes)), Snackbar.LENGTH_SHORT).show();
            renderState();
        });
    }

    private void toggleFavourite() {
        final StatusItem item = item();
        if (item == null) return;
        final Context app = getApplicationContext();
        final boolean next = !item.favourite;
        Bg.load(() -> {
            long id = item.keptId;
            if (id < 0) {
                id = KeepManager.keepOne(app, item, KeptStore.ORIGIN_MANUAL);
                if (id == -2) id = KeptStore.get(app).idForKey(item.key());
                if (id < 0) return false;
                item.keptId = id;
                item.kept = true;
            }
            KeptStore.get(app).setFavourite(id, next);
            return true;
        }, ok -> {
            if (isFinishing()) return;
            if (ok != null && ok) {
                item.favourite = next;
                kept = true;
            } else {
                Snackbar.make(findViewById(R.id.viewer_root), R.string.keep_failed, Snackbar.LENGTH_SHORT).show();
            }
            renderState();
        });
    }

    private void confirmDelete() {
        final StatusItem item = item();
        if (item == null) return;
        new AlertDialog.Builder(this, R.style.Lumen_Dialog)
                .setMessage(R.string.delete_kept_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_kept, (d, w) -> {
                    final Context app = getApplicationContext();
                    Bg.run(() -> KeepManager.remove(app, item));
                    int at = current;
                    items.remove(at);
                    if (items.isEmpty()) {
                        finish();
                        return;
                    }
                    current = -1;
                    adapter.notifyDataSetChanged();
                    pager.setCurrentItem(Math.min(at, items.size() - 1), false);
                    show(Math.min(at, items.size() - 1));
                })
                .show();
    }

    private void repost() {
        StatusItem item = item();
        if (item != null) {
            player.pause();
            RepostSheet.show(this, Collections.singletonList(item), null);
        }
    }

    private void shareCurrent() {
        final StatusItem item = item();
        if (item == null) return;
        final Context app = getApplicationContext();
        Bg.load(() -> ShareHelper.prepare(app, Collections.singletonList(item)), uris -> {
            if (!isFinishing() && uris != null) ShareHelper.send(this, uris, item.isVideo(), ShareHelper.Target.ANY);
        });
    }

    // ------------------------------------------------------------------ adapter

    private final class PagerAdapter extends RecyclerView.Adapter<PageHolder> {
        @NonNull
        @Override
        public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new PageHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.page_viewer, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull PageHolder h, int position) {
            StatusItem item = items.get(position);
            UiBits.thumb(h.image, item);
            h.video = item.isVideo();
            h.showPlayButton(false);
            h.bindPlayer(position == current ? player : null);
            h.play.setOnClickListener(v -> togglePlay());
            h.player.setOnClickListener(v -> togglePlay());
            h.image.setContentDescription(null);
        }

        @Override
        public void onViewAttachedToWindow(@NonNull PageHolder h) {
            if (h.getBindingAdapterPosition() == current) {
                h.bindPlayer(player);
                h.showPlayButton(h.video && !player.isPlaying());
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static final class PageHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final PlayerView player;
        final ImageButton play;
        boolean video;

        PageHolder(@NonNull View v) {
            super(v);
            image = v.findViewById(R.id.page_image);
            player = v.findViewById(R.id.page_player);
            play = v.findViewById(R.id.page_play);
        }

        void bindPlayer(ExoPlayer p) {
            player.setPlayer(p);
            player.setVisibility(p != null && video ? View.VISIBLE : View.GONE);
        }

        void showPlayButton(boolean show) {
            play.setVisibility(show ? View.VISIBLE : View.GONE);
            if (video) play.setContentDescription(play.getContext().getString(R.string.play));
        }
    }
}
