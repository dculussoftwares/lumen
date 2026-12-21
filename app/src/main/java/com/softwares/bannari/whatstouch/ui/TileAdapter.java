package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdView;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Square tiles used by "Later today", Select and Kept. One adapter, a few switches:
 * time-left chip, kept tick, favourite star, selection mode.
 */
public class TileAdapter extends RecyclerView.Adapter<TileAdapter.Holder> {
    public interface Listener {
        void onOpen(StatusItem item, int position);

        void onLongPress(StatusItem item, int position);

        void onSelectionChanged(int count);
    }

    private final List<StatusItem> items = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private final Listener listener;
    /** 0 = fill the cell (grids); otherwise a fixed size in px (the strip). */
    private final int fixedSizePx;

    private static final int TYPE_TILE = 0, TYPE_AD = 1;
    /** Any payload makes RecyclerView rebind in place: no flicker and TalkBack keeps its focus. */
    private static final Object REBIND = new Object();
    /** One native ad after every this many tiles (0 = never). Slots with no ad loaded simply do not appear. */
    private int adEvery = 0;
    private final List<NativeAd> ads = new ArrayList<>();

    public boolean showTimeLeft = true;
    public boolean showKept = true;
    public boolean showFavourite = false;
    public boolean selecting = false;
    private int cornerDp = 16;

    public TileAdapter(int fixedSizePx, Listener listener) {
        this.fixedSizePx = fixedSizePx;
        this.listener = listener;
    }

    public void setAdEvery(int n) {
        this.adEvery = n;
        notifyDataSetChanged();
    }

    public void setAds(List<NativeAd> loaded) {
        ads.clear();
        ads.addAll(loaded);
        notifyDataSetChanged();
    }

    private boolean adsOn() {
        return adEvery > 0 && !ads.isEmpty();
    }

    public boolean isAd(int position) {
        return adsOn() && position > 0 && (position + 1) % (adEvery + 1) == 0;
    }

    private int dataIndex(int position) {
        return adsOn() ? position - (position + 1) / (adEvery + 1) : position;
    }

    @Override
    public int getItemViewType(int position) {
        return isAd(position) ? TYPE_AD : TYPE_TILE;
    }

    public void setCornerDp(int dp) {
        this.cornerDp = dp;
    }

    public void setItems(List<StatusItem> next) {
        items.clear();
        items.addAll(next);
        selected.retainAll(keys());
        notifyDataSetChanged();
    }

    private Set<String> keys() {
        Set<String> k = new HashSet<>();
        for (StatusItem i : items) k.add(i.uri);
        return k;
    }

    public List<StatusItem> items() {
        return items;
    }

    public void setSelecting(boolean on) {
        selecting = on;
        if (!on) selected.clear();
        notifyDataSetChanged();
        listener.onSelectionChanged(selected.size());
    }

    public void toggle(StatusItem item) {
        if (!selected.remove(item.uri)) selected.add(item.uri);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).uri.equals(item.uri)) notifyItemChanged(adsOn() ? i + i / adEvery : i, REBIND);
        }
        listener.onSelectionChanged(selected.size());
    }

    public void selectAll(boolean all) {
        selected.clear();
        if (all) selected.addAll(keys());
        refresh();
        listener.onSelectionChanged(selected.size());
    }

    /** Redraws the tiles without replacing them. */
    public void refresh() {
        notifyItemRangeChanged(0, getItemCount(), REBIND);
    }

    /** For saved instance state; restore before or after the items arrive. */
    public ArrayList<String> selectedKeys() {
        return new ArrayList<>(selected);
    }

    public void restoreSelected(List<String> keys) {
        selected.addAll(keys);
        refresh();
        listener.onSelectionChanged(selected.size());
    }

    public List<StatusItem> selectedItems() {
        List<StatusItem> out = new ArrayList<>();
        for (StatusItem i : items) if (selected.contains(i.uri)) out.add(i);
        return out;
    }

    public int selectedCount() {
        return selected.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_AD) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.tile_ad, parent, false));
        }
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.tile_status, parent, false);
        if (fixedSizePx > 0) {
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp == null) lp = new ViewGroup.MarginLayoutParams(fixedSizePx, fixedSizePx);
            lp.width = fixedSizePx;
            lp.height = fixedSizePx;
            v.setLayoutParams(lp);
        }
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        if (isAd(position)) {
            bindAd(h, ads.get((position / (adEvery + 1)) % ads.size()));
            return;
        }
        final StatusItem item = items.get(dataIndex(position));
        Context c = h.itemView.getContext();
        UiBits.thumb(h.image, item);

        long now = System.currentTimeMillis();
        boolean urgent = item.isUrgent(now);
        h.time.setVisibility(showTimeLeft && !item.kept ? View.VISIBLE : View.GONE);
        if (showTimeLeft && !item.kept) {
            h.time.setText(TimeLeft.compact(c, item.timeLeftMs(now)));
            h.time.setBackgroundResource(urgent ? R.drawable.bg_pill_alert_solid : R.drawable.bg_pill_scrim);
        }
        boolean video = item.isVideo();
        h.length.setVisibility(video ? View.VISIBLE : View.GONE);
        if (video) {
            h.length.setText(item.durationMs > 0 ? TimeLeft.clock(item.durationMs) : "");
            h.length.setCompoundDrawablePadding(item.durationMs > 0 ? (int) (3 * c.getResources().getDisplayMetrics().density) : 0);
        }
        h.keptBadge.setVisibility(showKept && item.kept && !selecting ? View.VISIBLE : View.GONE);
        h.star.setVisibility(showFavourite && item.favourite && !selecting ? View.VISIBLE : View.GONE);

        boolean isSel = selected.contains(item.uri);
        h.check.setVisibility(selecting ? View.VISIBLE : View.GONE);
        h.check.setImageResource(isSel ? R.drawable.bg_select_on : R.drawable.bg_select_off);
        h.ring.setVisibility(selecting && isSel ? View.VISIBLE : View.GONE);
        h.itemView.setSelected(isSel);
        h.itemView.setContentDescription(describe(c, item, isSel));

        h.itemView.setOnClickListener(v -> {
            int p = h.getBindingAdapterPosition();
            if (p == RecyclerView.NO_POSITION || isAd(p)) return;
            int i = dataIndex(p);
            if (selecting) toggle(items.get(i)); else listener.onOpen(items.get(i), i);
        });
        h.itemView.setOnLongClickListener(v -> {
            int p = h.getBindingAdapterPosition();
            if (p == RecyclerView.NO_POSITION || isAd(p)) return false;
            int i = dataIndex(p);
            listener.onLongPress(items.get(i), i);
            return true;
        });
    }

    private String describe(Context c, StatusItem item, boolean isSel) {
        StringBuilder sb = new StringBuilder(UiBits.title(c, item));
        if (item.kept) sb.append(", ").append(c.getString(R.string.kept_state));
        else if (showTimeLeft) sb.append(", ").append(TimeLeft.label(c, item.timeLeftMs(System.currentTimeMillis())));
        if (selecting) sb.append(", ").append(c.getString(isSel ? R.string.selected_state : R.string.not_selected_state));
        return sb.toString();
    }

    private void bindAd(Holder h, NativeAd ad) {
        NativeAdView view = (NativeAdView) h.itemView;
        TextView headline = view.findViewById(R.id.ad_headline);
        TextView cta = view.findViewById(R.id.ad_cta);
        ImageView icon = view.findViewById(R.id.ad_icon);
        headline.setText(ad.getHeadline());
        view.setHeadlineView(headline);
        if (ad.getCallToAction() != null) {
            cta.setText(ad.getCallToAction());
            cta.setVisibility(View.VISIBLE);
            view.setCallToActionView(cta);
        } else {
            cta.setVisibility(View.GONE);
        }
        if (ad.getIcon() != null) {
            icon.setImageDrawable(ad.getIcon().getDrawable());
            icon.setVisibility(View.VISIBLE);
            view.setIconView(icon);
        } else {
            icon.setVisibility(View.GONE);
        }
        com.google.android.gms.ads.nativead.MediaView media = view.findViewById(R.id.ad_media);
        view.setMediaView(media);
        if (ad.getMediaContent() != null) media.setMediaContent(ad.getMediaContent());
        view.setNativeAd(ad);
    }

    @Override
    public int getItemCount() {
        int n = items.size();
        return adsOn() ? n + n / adEvery : n;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView image, keptBadge, star, check;
        final View ring;
        final TextView time, length;

        Holder(@NonNull View v) {
            super(v);
            if (v instanceof NativeAdView) {
                image = keptBadge = star = check = null;
                ring = null;
                time = length = null;
                return;
            }
            image = v.findViewById(R.id.tile_image);
            time = v.findViewById(R.id.tile_time);
            length = v.findViewById(R.id.tile_length);
            keptBadge = v.findViewById(R.id.tile_kept);
            star = v.findViewById(R.id.tile_star);
            check = v.findViewById(R.id.tile_check);
            ring = v.findViewById(R.id.tile_ring);
        }
    }
}
