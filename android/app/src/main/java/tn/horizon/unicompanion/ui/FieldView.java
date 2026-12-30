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
import android.content.res.TypedArray;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.util.AttributeSet;
import android.view.Gravity;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import tn.horizon.unicompanion.R;

/** Field in mobile/src/ui.tsx: a label above a bordered input, with an eye toggle for passwords. */
public class FieldView extends LinearLayout {
    private final EditText input;
    private final TextView error;
    private final LinearLayout box;
    private boolean visible;

    public FieldView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.view_field, this, true);
        TextView label = findViewById(R.id.field_label);
        input = findViewById(R.id.field_input);
        error = findViewById(R.id.field_error);
        box = findViewById(R.id.field_box);

        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.FieldView);
        CharSequence text = a.getText(R.styleable.FieldView_label);
        boolean password = a.getBoolean(R.styleable.FieldView_password, false);
        int inputType = a.getInt(R.styleable.FieldView_android_inputType, InputType.TYPE_CLASS_TEXT);
        int maxLength = a.getInt(R.styleable.FieldView_android_maxLength, 0);
        input.setImeOptions(a.getInt(R.styleable.FieldView_android_imeOptions, 0));
        a.recycle();

        label.setText(text);
        input.setContentDescription(text);
        input.setInputType(password
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : inputType);
        if ((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) {
            // Long text gets room to write, as the composer's 150-point message box.
            input.setMinLines(5);
            input.setGravity(Gravity.TOP | Gravity.START);
        }
        if (maxLength > 0) {
            input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxLength)});
        }
        if (password) {
            ImageButton eye = findViewById(R.id.field_eye);
            eye.setVisibility(VISIBLE);
            eye.setOnClickListener(v -> {
                visible = !visible;
                input.setTransformationMethod(visible ? null : PasswordTransformationMethod.getInstance());
                input.setSelection(input.length());
                eye.setImageResource(visible ? R.drawable.ic_eye_off : R.drawable.ic_eye);
                eye.setContentDescription(getContext().getString(
                        visible ? R.string.hide_password : R.string.show_password));
            });
        }
    }

    // Several fields share the inner ids of view_field.xml, so each FieldView saves its own
    // text instead of letting the children restore each other's values after rotation.
    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable("super", super.onSaveInstanceState());
        state.putString("text", rawText());
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        Bundle bundle = (Bundle) state;
        super.onRestoreInstanceState(bundle.getParcelable("super"));
        input.setText(bundle.getString("text"));
    }

    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }

    /** For fields built in code: label, input type (multi-line gets five lines) and limit. */
    public FieldView configure(CharSequence label, int inputType, int maxLength) {
        setLabel(label);
        input.setInputType(inputType);
        if ((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) {
            input.setMinLines(5);
            input.setGravity(Gravity.TOP | Gravity.START);
        }
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxLength)});
        return this;
    }

    public void setLabel(CharSequence text) {
        ((TextView) findViewById(R.id.field_label)).setText(text);
        input.setContentDescription(text);
    }

    public EditText input() {
        return input;
    }

    public String text() {
        return input.getText().toString().trim();
    }

    /** Raw value, for passwords where spaces count. */
    public String rawText() {
        return input.getText().toString();
    }

    public void setText(CharSequence value) {
        input.setText(value);
    }

    public void setError(CharSequence message) {
        boolean show = message != null && message.length() > 0;
        error.setText(message);
        error.setVisibility(show ? VISIBLE : GONE);
        box.setBackgroundResource(show ? R.drawable.bg_input_error : R.drawable.bg_input);
    }
}
