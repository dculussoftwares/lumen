package com.softwares.bannari.whatstouch.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.R;

/** The four-tab bottom bar: a 56 x 30 pill behind the icon of the current tab. */
public class NavBar extends LinearLayout {
    public interface Listener {
        void onTab(int index, boolean reselected);
    }

    private static final int[] ICONS = {R.drawable.ic_clock, R.drawable.ic_bookmark, R.drawable.ic_cut, R.drawable.ic_person};
    private static final int[] LABELS = {R.string.nav_today, R.string.nav_kept, R.string.nav_long_video, R.string.nav_you};

    private final View[] items = new View[ICONS.length];
    private int selected = -1;
    private Listener listener;

    public NavBar(Context context) {
        this(context, null);
    }

    public NavBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setBackgroundResource(R.drawable.bg_card_top);
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i < ICONS.length; i++) {
            View item = inflater.inflate(R.layout.item_nav, this, false);
            bind(item, ICONS[i], LABELS[i]);
            final int index = i;
            item.setOnClickListener(v -> {
                boolean same = index == selected;
                select(index);
                if (listener != null) listener.onTab(index, same);
            });
            addView(item, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
            items[i] = item;
        }
    }

    private void bind(View item, @DrawableRes int icon, @StringRes int label) {
        ((ImageView) item.findViewById(R.id.nav_icon)).setImageResource(icon);
        ((TextView) item.findViewById(R.id.nav_label)).setText(label);
        item.setContentDescription(getContext().getString(label));
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public void select(int index) {
        selected = index;
        for (int i = 0; i < items.length; i++) {
            boolean on = i == index;
            View item = items[i];
            item.setSelected(on);
            item.findViewById(R.id.nav_pill).setBackgroundResource(on ? R.drawable.bg_nav_pill : 0);
            int color = ContextCompat.getColor(getContext(), on ? R.color.lumen_action : R.color.lumen_muted);
            ((ImageView) item.findViewById(R.id.nav_icon)).setColorFilter(color);
            ((TextView) item.findViewById(R.id.nav_label)).setTextColor(color);
        }
    }

    public int selected() {
        return selected;
    }
}
