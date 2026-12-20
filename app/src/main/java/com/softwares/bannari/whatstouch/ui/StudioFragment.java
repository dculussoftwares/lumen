package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.ClipMaker;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;
import com.softwares.bannari.whatstouch.data.VideoClipper;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Long video: pick a video, cut it into clips that fit Status, save them or post them in order. */
public class StudioFragment extends Fragment {
    private static final int[] LENGTHS = {15, 30, 60};
    private static final int STRIP_TILES = 6;
    private static final int[] TONES = {0xFFB59A7A, 0xFFB88278, 0xFFC2B07C, 0xFF7C9A8A, 0xFF8E82A8, 0xFF6F8CA3};

    private enum Then {SAVE, POST}

    private LumenPrefs prefs;
    private Uri source;
    private String sourceName;
    private long durationMs;
    private List<Bitmap> frames = new ArrayList<>();

    private ClipMaker.Handle running;
    private List<File> madeClips;
    private String madeKey;

    private View details, progressBox, actions;
    private ImageView frame;
    private View pick, pickLabel, change;
    private TextView name, count, total, hint, progressText;
    private LinearLayout strip, lengths;
    private LinearProgressIndicator progress;
    private SwitchMaterial numberSwitch;
    private int frameToken;

    private final ActivityResultLauncher<PickVisualMediaRequest> picker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) choose(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_studio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        prefs = new LumenPrefs(requireContext());
        details = v.findViewById(R.id.studio_details);
        frame = v.findViewById(R.id.studio_frame);
        pick = v.findViewById(R.id.studio_pick);
        pickLabel = v.findViewById(R.id.studio_pick_label);
        change = v.findViewById(R.id.studio_change);
        name = v.findViewById(R.id.studio_name);
        strip = v.findViewById(R.id.studio_strip);
        count = v.findViewById(R.id.studio_count);
        total = v.findViewById(R.id.studio_total);
        lengths = v.findViewById(R.id.studio_lengths);
        hint = v.findViewById(R.id.studio_hint);
        actions = v.findViewById(R.id.studio_actions);
        progressBox = v.findViewById(R.id.studio_progress_box);
        progress = v.findViewById(R.id.studio_progress);
        progressText = v.findViewById(R.id.studio_progress_text);

        View numberRow = v.findViewById(R.id.studio_number);
        ((TextView) numberRow.findViewById(R.id.pref_title)).setText(R.string.studio_number);
        ((TextView) numberRow.findViewById(R.id.pref_sub)).setText(R.string.studio_number_sub);
        numberSwitch = numberRow.findViewById(R.id.pref_switch);
        numberSwitch.setChecked(prefs.numberClips());
        numberSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.setNumberClips(on);
            renderHint();
        });

        View.OnClickListener open = x -> picker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE).build());
        v.findViewById(R.id.studio_card).setOnClickListener(x -> {
            if (source == null) open.onClick(x);
        });
        pick.setOnClickListener(open);
        change.setOnClickListener(open);
        v.findViewById(R.id.studio_save).setOnClickListener(x -> run(Then.SAVE));
        v.findViewById(R.id.studio_post).setOnClickListener(x -> run(Then.POST));
        v.findViewById(R.id.studio_cancel).setOnClickListener(x -> cancel());
        renderLengths();
        renderHint();
    }

    @Override
    public void onDestroyView() {
        cancel();
        super.onDestroyView();
    }

    // ------------------------------------------------------------------ choosing

    private void choose(final Uri uri) {
        final Context app = requireContext().getApplicationContext();
        cancel();
        madeClips = null;
        Bg.load(() -> {
            String n = displayName(app, uri);
            long d = VideoClipper.durationOf(app, uri);
            return new Object[]{n, d};
        }, r -> {
            if (!isAdded() || r == null) return;
            long d = (Long) r[1];
            if (d <= 0) {
                snack(getString(R.string.studio_failed));
                return;
            }
            source = uri;
            sourceName = (String) r[0];
            durationMs = d;
            frames = new ArrayList<>();
            render();
            loadFrames();
        });
    }

    private static String displayName(Context c, Uri uri) {
        try (Cursor cur = c.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                String n = cur.getString(0);
                if (n != null) return n;
            }
        } catch (Exception ignored) {
        }
        return "video.mp4";
    }

    private void loadFrames() {
        final int token = ++frameToken;
        final Context app = requireContext().getApplicationContext();
        final Uri uri = source;
        final long dur = durationMs;
        Bg.load(() -> {
            List<Bitmap> out = new ArrayList<>();
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(app, uri);
                for (int i = 0; i < STRIP_TILES; i++) {
                    long at = (long) ((i + 0.5f) / STRIP_TILES * dur) * 1000L;
                    Bitmap b = VideoClipper.frameAt(r, at, 240);
                    out.add(b);
                }
                out.add(VideoClipper.frameAt(r, dur / 2 * 1000L, 960));
            } catch (Exception ignored) {
            } finally {
                try {
                    r.release();
                } catch (Exception ignored) {
                }
            }
            return out;
        }, out -> {
            if (!isAdded() || token != frameToken || out == null) return;
            Bitmap hero = out.size() > STRIP_TILES ? out.remove(out.size() - 1) : null;
            frames = out;
            if (hero != null) {
                frame.setImageBitmap(hero);
            } else {
                for (Bitmap b : out) {
                    if (b != null) {
                        frame.setImageBitmap(b);
                        break;
                    }
                }
            }
            renderStrip();
        });
    }

    // ------------------------------------------------------------------ render

    private void render() {
        boolean has = source != null;
        details.setVisibility(has ? View.VISIBLE : View.GONE);
        pick.setVisibility(has ? View.GONE : View.VISIBLE);
        pickLabel.setVisibility(has ? View.GONE : View.VISIBLE);
        change.setVisibility(has ? View.VISIBLE : View.GONE);
        name.setVisibility(has ? View.VISIBLE : View.GONE);
        if (running == null) {
            if (progressBox != null) progressBox.setVisibility(View.GONE);
            if (actions != null) actions.setVisibility(has ? View.VISIBLE : View.GONE);
        }
        if (has) {
            name.setText(sourceName + " · " + TimeLeft.clock(durationMs));
            frame.setImageDrawable(null);
        }
        renderLengths();
        renderCounts();
        renderStrip();
        renderHint();
    }

    private int clipSeconds() {
        return prefs.clipSeconds();
    }

    private int clips() {
        return ClipMaker.clipCount(durationMs, clipSeconds() * 1000L);
    }

    private void renderCounts() {
        if (source == null) return;
        int n = clips();
        count.setText(n <= 1 ? getString(R.string.studio_clip_one, TimeLeft.clock(durationMs)) : getString(R.string.studio_clips_of, n, clipSeconds()));
        total.setText(TimeLeft.clock(durationMs));
    }

    private void renderStrip() {
        strip.removeAllViews();
        if (source == null) return;
        int n = clips();
        int tiles = Math.min(n, STRIP_TILES);
        Typeface bold = ResourcesCompat.getFont(requireContext(), R.font.jakarta_bold);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < tiles; i++) {
            android.widget.FrameLayout cell = new android.widget.FrameLayout(requireContext());
            ImageView image = new ImageView(requireContext());
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(TONES[i % TONES.length]);
            Bitmap b = i < frames.size() ? frames.get(i) : null;
            if (b != null) image.setImageBitmap(b);
            cell.addView(image, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            TextView label = new TextView(requireContext());
            boolean more = n > STRIP_TILES && i == tiles - 1;
            label.setText(more ? getString(R.string.studio_more, n - tiles + 1) : (i + 1) + "/" + n);
            label.setTypeface(bold);
            label.setTextSize(12);
            label.setTextColor(0xFFFFFFFF);
            label.setBackgroundResource(R.drawable.bg_pill_scrim);
            label.setPadding((int) (6 * d), (int) (1 * d), (int) (6 * d), (int) (1 * d));
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
            lp.setMargins((int) (6 * d), (int) (6 * d), 0, 0);
            cell.addView(label, lp);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) cp.setMarginStart((int) (3 * d));
            strip.addView(cell, cp);
        }
        strip.setContentDescription(getString(R.string.studio_clips_of, n, clipSeconds()));
    }

    private void renderLengths() {
        if (lengths == null) return;
        lengths.removeAllViews();
        Typeface bold = ResourcesCompat.getFont(requireContext(), R.font.jakarta_bold);
        float d = getResources().getDisplayMetrics().density;
        for (final int s : LENGTHS) {
            boolean on = clipSeconds() == s;
            TextView b = new TextView(requireContext());
            b.setText(getString(R.string.studio_seconds, s));
            b.setTypeface(bold);
            b.setTextSize(15);
            b.setGravity(Gravity.CENTER);
            b.setTextColor(ContextCompat.getColor(requireContext(), on ? R.color.lumen_on_ink : R.color.lumen_ink));
            b.setBackgroundResource(on ? R.drawable.bg_tab_selected_pill : R.drawable.bg_chip_ground);
            b.setSelected(on);
            b.setOnClickListener(x -> {
                prefs.setClipSeconds(s);
                madeClips = null;
                renderLengths();
                renderCounts();
                renderStrip();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (46 * d), 1f);
            if (lengths.getChildCount() > 0) lp.setMarginStart((int) (8 * d));
            lengths.addView(b, lp);
        }
    }

    private void renderHint() {
        if (hint == null || numberSwitch == null) return;
        ((TextView) requireView().findViewById(R.id.studio_number).findViewById(R.id.pref_sub))
                .setText(numberSwitch.isChecked() ? R.string.studio_number_sub : R.string.studio_number_sub_lossless);
        hint.setVisibility(numberSwitch.isChecked() ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ making clips

    private void run(final Then then) {
        if (source == null || running != null) return;
        final boolean numbered = prefs.numberClips();
        final long clipMs = clipSeconds() * 1000L;
        final String key = source + "|" + clipMs + "|" + numbered;
        if (madeClips != null && key.equals(madeKey) && allExist(madeClips)) {
            finish(then, madeClips);
            return;
        }
        final int total = clips();
        actions.setVisibility(View.GONE);
        progressBox.setVisibility(View.VISIBLE);
        progress.setProgressCompat(0, false);
        progressText.setText(getString(R.string.studio_cutting, 1, total));
        running = ClipMaker.start(requireContext(), source, durationMs, clipMs, numbered, new ClipMaker.Listener() {
            @Override
            public void onProgress(int i, int n, float fraction) {
                if (!isAdded()) return;
                progressText.setText(getString(R.string.studio_cutting, i + 1, n));
                progress.setProgressCompat((int) (1000 * ((i + Math.max(0f, Math.min(1f, fraction))) / n)), true);
            }

            @Override
            public void onDone(List<File> clips) {
                running = null;
                if (!isAdded()) return;
                madeClips = clips;
                madeKey = key;
                idle();
                finish(then, clips);
            }

            @Override
            public void onError(Exception error) {
                running = null;
                if (!isAdded()) return;
                idle();
                snack(getString(R.string.studio_failed));
            }
        });
    }

    private void cancel() {
        if (running != null) {
            running.cancel();
            running = null;
        }
        if (progressBox != null) idle();
    }

    private void idle() {
        if (progressBox == null) return;
        progressBox.setVisibility(View.GONE);
        actions.setVisibility(source != null ? View.VISIBLE : View.GONE);
    }

    private static boolean allExist(List<File> files) {
        for (File f : files) if (!f.exists() || f.length() == 0) return false;
        return !files.isEmpty();
    }

    private void finish(Then then, final List<File> clips) {
        final Context app = requireContext().getApplicationContext();
        if (then == Then.POST) {
            List<StatusItem> items = new ArrayList<>();
            for (File f : clips) {
                Uri u = FileProvider.getUriForFile(app, app.getPackageName() + ".provider", f);
                StatusItem item = new StatusItem(u.toString(), f.getName(), MediaType.VIDEO, System.currentTimeMillis(), f.length(), null);
                items.add(item);
            }
            RepostSheet.show(requireActivity(), items, null);
        } else {
            final long clipMs = clipSeconds() * 1000L;
            final String base = sourceName + "|" + durationMs + "|" + clipMs + "|" + prefs.numberClips();
            actions.setEnabled(false);
            Bg.load(() -> {
                int saved = 0;
                for (int i = 0; i < clips.size(); i++) {
                    File f = clips.get(i);
                    long len = Math.min(clipMs, durationMs - i * clipMs);
                    long id = KeepManager.keepFile(app, f, "Lumen_" + System.currentTimeMillis() + "_" + (i + 1) + "of" + clips.size() + ".mp4", len, base + "|" + i);
                    if (id > 0) saved++;
                }
                return saved;
            }, saved -> {
                if (!isAdded()) return;
                actions.setEnabled(true);
                if (saved == null || saved == 0) {
                    snack(getString(R.string.keep_failed));
                    return;
                }
                snack(getString(R.string.studio_saved, saved), true);
            });
        }
    }

    private void snack(String msg) {
        snack(msg, false);
    }

    private void snack(String msg, boolean withView) {
        if (getView() == null) return;
        Snackbar bar = Snackbar.make(getView(), msg, Snackbar.LENGTH_LONG);
        View nav = requireActivity().findViewById(R.id.home_navigation);
        if (nav != null) bar.setAnchorView(nav);
        if (withView) bar.setAction(R.string.view, x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openTab(MainActivity.TAB_KEPT);
        });
        bar.show();
    }
}
