package tn.horizon.unicompanion.ui;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;

import java.util.List;

import tn.horizon.unicompanion.R;

/**
 * Appends the components of mobile/src/ui.tsx to a vertical container, for screens whose
 * content comes from the server (study results, practice, tutor). Every piece is a layout
 * from res/layout, so these screens share the same styles as the XML ones.
 */
public final class Page {
    private final ViewGroup root;
    private final LayoutInflater inflater;

    public Page(ViewGroup root) {
        this.root = root;
        this.inflater = LayoutInflater.from(root.getContext());
    }

    public ViewGroup root() {
        return root;
    }

    public Context context() {
        return root.getContext();
    }

    public void clear() {
        root.removeAllViews();
    }

    /** Builds inside another container, such as a card. */
    public Page in(ViewGroup group) {
        return new Page(group);
    }

    private TextView text(int layout, CharSequence value) {
        TextView view = (TextView) inflater.inflate(layout, root, false);
        view.setText(value);
        root.addView(view);
        return view;
    }

    public TextView body(CharSequence value) {
        return text(R.layout.view_body_text, value);
    }

    public TextView small(CharSequence value) {
        return text(R.layout.view_small_text, value);
    }

    public TextView label(CharSequence value) {
        return text(R.layout.view_label_text, value);
    }

    public TextView title(CharSequence value) {
        TextView view = text(R.layout.view_title_text, value);
        ViewCompat.setAccessibilityHeading(view, true);
        return view;
    }

    public TextView heading(CharSequence value) {
        return text(R.layout.view_heading_text, value);
    }

    public TextView hero(CharSequence value) {
        TextView view = text(R.layout.view_hero_text, value);
        ViewCompat.setAccessibilityHeading(view, true);
        return view;
    }

    public TextView section(CharSequence value) {
        return Ui.section(root, value);
    }

    /** StudyText in study/presentation.tsx: **bold** spans, 17/28 reading size. */
    public TextView study(String value) {
        TextView view = body(bold(context(), value));
        view.setTextSize(17);
        view.setLineSpacing(0, 1.15f);
        view.setTextIsSelectable(true);
        return view;
    }

    public static CharSequence bold(Context context, String value) {
        Typeface strong = ResourcesCompat.getFont(context, R.font.nunito_extrabold);
        SpannableStringBuilder out = new SpannableStringBuilder();
        String[] parts = value.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            int start = out.length();
            out.append(parts[i]);
            if (i % 2 == 1 && i < parts.length - 1) {
                out.setSpan(new FontSpan(strong), start, out.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (i % 2 == 1) {
                // An unclosed ** stays as written.
                out.insert(start, "**");
            }
        }
        return out;
    }

    private Button button(int layout, CharSequence label, @DrawableRes int icon, View.OnClickListener onClick) {
        Button button = (Button) inflater.inflate(layout, root, false);
        button.setText(label);
        if (icon != 0) {
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, icon, 0);
        }
        button.setOnClickListener(onClick);
        root.addView(button);
        return button;
    }

    public Button primary(CharSequence label, @DrawableRes int icon, View.OnClickListener onClick) {
        return button(R.layout.view_primary_button, label, icon, onClick);
    }

    public Button secondary(CharSequence label, @DrawableRes int icon, View.OnClickListener onClick) {
        return button(R.layout.view_secondary_button, label, icon, onClick);
    }

    public Button quiet(CharSequence label, @DrawableRes int icon, View.OnClickListener onClick) {
        return button(R.layout.view_quiet_button, label, icon, onClick);
    }

    public Button danger(CharSequence label, View.OnClickListener onClick) {
        return button(R.layout.view_danger_button, label, 0, onClick);
    }

    public View notice(CharSequence message, Ui.Tone tone) {
        return Ui.notice(root, message, tone);
    }

    public View row(@DrawableRes int icon, CharSequence title, CharSequence detail, View.OnClickListener onClick) {
        return Ui.row(root, icon, title, detail, onClick);
    }

    public View empty(CharSequence title, CharSequence body, CharSequence action, View.OnClickListener onClick) {
        return Ui.empty(root, title, body, action, onClick);
    }

    /** A tinted rounded panel (layout.card); add its content with {@link #in}. */
    public LinearLayout card(@ColorRes int tint) {
        LinearLayout card = (LinearLayout) inflater.inflate(R.layout.view_card, root, false);
        card.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context(), tint)));
        root.addView(card);
        return card;
    }

    public LinearLayout inline() {
        LinearLayout row = (LinearLayout) inflater.inflate(R.layout.view_inline, root, false);
        root.addView(row);
        return row;
    }

    public void code(String value) {
        View block = inflater.inflate(R.layout.view_code, root, false);
        ((TextView) block.findViewById(R.id.code)).setText(value);
        root.addView(block);
    }

    public ProgressBar progress(float fraction) {
        ProgressBar bar = (ProgressBar) inflater.inflate(R.layout.view_progress_bar, root, false);
        bar.setProgress(Math.round(Math.max(0, Math.min(1, fraction)) * 1000));
        root.addView(bar);
        return bar;
    }

    public FieldView field(CharSequence label, int inputType, int maxLength) {
        FieldView field = (FieldView) inflater.inflate(R.layout.view_field_dynamic, root, false);
        field.configure(label, inputType, maxLength);
        root.addView(field);
        return field;
    }

    /** A row of Chip choices; {@code onSelect} gets the chosen index. */
    public RadioGroup chips(List<? extends CharSequence> labels, int selected, OnSelect onSelect) {
        View scroll = inflater.inflate(R.layout.view_chip_row, root, false);
        RadioGroup group = scroll.findViewById(R.id.chips);
        for (int i = 0; i < labels.size(); i++) {
            RadioButton chip = (RadioButton) inflater.inflate(R.layout.view_chip, group, false);
            chip.setId(View.generateViewId());
            chip.setText(labels.get(i));
            chip.setTag(i);
            chip.setChecked(i == selected);
            group.addView(chip);
        }
        group.setOnCheckedChangeListener((radio, checked) -> {
            View chosen = radio.findViewById(checked);
            if (chosen != null) {
                onSelect.select((Integer) chosen.getTag());
            }
        });
        root.addView(scroll);
        return group;
    }

    /** A chip choice; java.util.function needs API 24. */
    public interface OnSelect {
        void select(int index);
    }

    public View add(View view) {
        root.addView(view);
        return view;
    }

    public <T extends View> T inflate(int layout) {
        @SuppressWarnings("unchecked")
        T view = (T) inflater.inflate(layout, root, false);
        root.addView(view);
        return view;
    }

    /** Nunito ExtraBold for **bold** runs (TypefaceSpan(Typeface) needs API 28). */
    private static final class FontSpan extends MetricAffectingSpan {
        private final Typeface typeface;

        FontSpan(Typeface typeface) {
            this.typeface = typeface;
        }

        @Override
        public void updateDrawState(TextPaint paint) {
            paint.setTypeface(typeface);
        }

        @Override
        public void updateMeasureState(TextPaint paint) {
            paint.setTypeface(typeface);
        }
    }
}
