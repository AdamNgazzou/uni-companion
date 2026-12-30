package tn.horizon.unicompanion.ui;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.app.Activity;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import tn.horizon.unicompanion.R;

/**
 * Builders for the shared components of mobile/src/ui.tsx (Header, Row, Notice, Empty).
 * Each inflates one layout from res/layout/view_*.xml and fills it.
 */
public final class Ui {
    public enum Tone { INFO, SUCCESS, ERROR }

    private Ui() {
    }

    /** Binds an included view_header: title, and a back arrow that closes the screen. */
    public static void header(Activity activity, CharSequence title) {
        header(activity.findViewById(R.id.header), title, v -> activity.finish());
    }

    /** A header without onBack is a tab's top-level header. */
    public static void header(View header, CharSequence title, View.OnClickListener onBack) {
        TextView text = header.findViewById(R.id.header_title);
        text.setText(title);
        View backButton = header.findViewById(R.id.header_back);
        backButton.setVisibility(onBack != null ? View.VISIBLE : View.GONE);
        backButton.setOnClickListener(onBack);
        // The header sits 10dp left so the arrow's glyph lines up with the gutter;
        // without an arrow the title moves back onto the gutter.
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) text.getLayoutParams();
        params.setMarginStart(onBack != null ? 0 : dp(text, 10));
        text.setLayoutParams(params);
        ViewCompat.setAccessibilityHeading(text, true);
    }

    /** Hero in mobile/src/ui.tsx. */
    public static void hero(View hero, CharSequence title, CharSequence subtitle, boolean mascot) {
        ((TextView) hero.findViewById(R.id.hero_title)).setText(title);
        TextView sub = hero.findViewById(R.id.hero_subtitle);
        sub.setText(subtitle);
        sub.setVisibility(subtitle == null || subtitle.length() == 0 ? View.GONE : View.VISIBLE);
        hero.findViewById(R.id.hero_mascot).setVisibility(mascot ? View.VISIBLE : View.GONE);
    }

    /** Logo in mobile/src/ui.tsx: "Uni" in blue, "Companion", an orange full stop. */
    public static void logo(TextView view) {
        SpannableStringBuilder text = new SpannableStringBuilder("Uni Companion.");
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(view.getContext(), R.color.blue)),
                0, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(view.getContext(), R.color.orange)),
                13, 14, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(text);
    }

    /** First letter of a name for the round avatar. */
    public static String initial(String name) {
        String trimmed = name == null ? "" : name.trim();
        return trimmed.isEmpty() ? "?" : trimmed.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

    public static View row(ViewGroup parent, @DrawableRes int icon, CharSequence title,
                           CharSequence detail, View.OnClickListener onClick) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_row, parent, false);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.row_title)).setText(title);
        TextView detailView = row.findViewById(R.id.row_detail);
        detailView.setText(detail);
        detailView.setVisibility(detail == null || detail.length() == 0 ? View.GONE : View.VISIBLE);
        row.findViewById(R.id.row_chevron).setVisibility(onClick == null ? View.GONE : View.VISIBLE);
        if (onClick != null) {
            row.setOnClickListener(onClick);
        }
        parent.addView(row);
        return row;
    }

    public static void rowDetail(View row, CharSequence detail) {
        TextView view = row.findViewById(R.id.row_detail);
        view.setText(detail);
        view.setVisibility(View.VISIBLE);
    }

    public static View notice(ViewGroup parent, CharSequence message, Tone tone) {
        View notice = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_notice, parent, false);
        bindNotice(notice, message, tone);
        parent.addView(notice);
        return notice;
    }

    /** Fills a view_notice in place; an empty message hides it. */
    public static void bindNotice(View notice, CharSequence message, Tone tone) {
        int color = tone == Tone.SUCCESS ? R.color.green : tone == Tone.ERROR ? R.color.red : R.color.blue;
        int background = tone == Tone.SUCCESS ? R.drawable.bg_notice_success
                : tone == Tone.ERROR ? R.drawable.bg_notice_error : R.drawable.bg_notice_info;
        int ink = ContextCompat.getColor(notice.getContext(), color);
        notice.setBackgroundResource(background);
        ImageView icon = notice.findViewById(R.id.notice_icon);
        icon.setImageResource(tone == Tone.ERROR ? R.drawable.ic_alert_circle : R.drawable.ic_check_circle2);
        icon.setColorFilter(ink);
        TextView text = notice.findViewById(R.id.notice_text);
        text.setText(message);
        text.setTextColor(ink);
        notice.setVisibility(message == null || message.length() == 0 ? View.GONE : View.VISIBLE);
        if (tone == Tone.ERROR) {
            notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        }
    }

    public static View empty(ViewGroup parent, CharSequence title, CharSequence body,
                             CharSequence action, View.OnClickListener onClick) {
        View empty = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_empty, parent, false);
        ((TextView) empty.findViewById(R.id.empty_title)).setText(title);
        ((TextView) empty.findViewById(R.id.empty_body)).setText(body);
        Button button = empty.findViewById(R.id.empty_action);
        if (action != null && onClick != null) {
            button.setText(action);
            button.setOnClickListener(onClick);
            button.setVisibility(View.VISIBLE);
        }
        parent.addView(empty);
        return empty;
    }

    /** Section in mobile/src/ui.tsx: a title between groups of content. */
    public static TextView section(ViewGroup parent, CharSequence title) {
        TextView text = (TextView) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.view_section, parent, false);
        text.setText(title);
        ViewCompat.setAccessibilityHeading(text, true);
        parent.addView(text);
        return text;
    }

    /** An included view_state: spinner while loading. */
    public static void loading(View state) {
        state.setVisibility(View.VISIBLE);
        state.findViewById(R.id.state_progress).setVisibility(View.VISIBLE);
        state.findViewById(R.id.state_notice).setVisibility(View.GONE);
        state.findViewById(R.id.state_retry).setVisibility(View.GONE);
    }

    /** Loaded: nothing, or a note that this is the copy saved on the phone. */
    public static void loaded(View state, boolean offline) {
        state.findViewById(R.id.state_progress).setVisibility(View.GONE);
        state.findViewById(R.id.state_retry).setVisibility(View.GONE);
        bindNotice(state.findViewById(R.id.state_notice),
                offline ? state.getContext().getString(R.string.offline_copy) : null, Tone.INFO);
    }

    public static void failed(View state, CharSequence message, View.OnClickListener retry) {
        state.setVisibility(View.VISIBLE);
        state.findViewById(R.id.state_progress).setVisibility(View.GONE);
        bindNotice(state.findViewById(R.id.state_notice), message, Tone.ERROR);
        View button = state.findViewById(R.id.state_retry);
        button.setVisibility(retry == null ? View.GONE : View.VISIBLE);
        button.setOnClickListener(retry);
    }

    public static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
