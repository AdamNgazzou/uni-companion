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
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatButton;

/**
 * Button in mobile/src/ui.tsx centres its label and icon together. A plain Button pins an
 * end drawable to the edge, so this one moves the side padding in until both sit centred.
 */
public class CompanionButton extends AppCompatButton {
    private final int basePaddingStart;
    private final int basePaddingEnd;

    public CompanionButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        basePaddingStart = getPaddingStart();
        basePaddingEnd = getPaddingEnd();
    }

    @Override
    protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter);
        // A full-width button keeps its size when the label changes, so ask for a new layout
        // to re-centre the icon.
        requestLayout();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        Drawable end = getCompoundDrawablesRelative()[2];
        int start = basePaddingStart;
        int finish = basePaddingEnd;
        if (end != null) {
            float content = getPaint().measureText(getText().toString())
                    + getCompoundDrawablePadding() + end.getIntrinsicWidth();
            // A few pixels of slack so rounding never pushes the label onto a second line.
            int slack = Math.round(4 * getResources().getDisplayMetrics().density);
            int side = (int) Math.floor((getWidth() - content) / 2f) - slack;
            if (side > basePaddingStart) {
                start = side;
                finish = side;
            }
        }
        if (start != getPaddingStart() || finish != getPaddingEnd()) {
            setPaddingRelative(start, getPaddingTop(), finish, getPaddingBottom());
        }
        super.onLayout(changed, left, top, right, bottom);
    }
}
