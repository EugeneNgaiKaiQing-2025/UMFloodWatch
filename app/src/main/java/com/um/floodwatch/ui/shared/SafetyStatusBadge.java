package com.um.floodwatch.ui.shared;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.google.android.material.textview.MaterialTextView;
import com.um.floodwatch.R;

/** Text and colour indicator. Callers must validate source freshness before selecting a status. */
public final class SafetyStatusBadge extends MaterialTextView {
    public enum Status { SAFE, CAUTION, UNSAFE, UNKNOWN }

    public SafetyStatusBadge(Context context) {
        this(context, null);
    }

    public SafetyStatusBadge(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelMedium);
        int horizontal = dp(10);
        int vertical = dp(4);
        setPadding(horizontal, vertical, horizontal, vertical);
        setStatus(Status.UNKNOWN);
    }

    public void setStatus(Status status) {
        int label;
        int background;
        int foreground;
        int accent;
        if (status == null) status = Status.UNKNOWN;
        switch (status) {
            case SAFE:
                label = R.string.status_safe; background = R.color.status_safe_bg; foreground = R.color.status_safe_text; accent = R.color.ui_safe; break;
            case CAUTION:
                label = R.string.status_caution; background = R.color.status_caution_bg; foreground = R.color.status_caution_text; accent = R.color.ui_caution; break;
            case UNSAFE:
                label = R.string.status_unsafe; background = R.color.status_unsafe_bg; foreground = R.color.status_unsafe_text; accent = R.color.ui_unsafe; break;
            default:
                label = R.string.status_unknown; background = R.color.status_unknown_bg; foreground = R.color.status_unknown_text; accent = R.color.ui_unknown;
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(ContextCompat.getColor(getContext(), background));
        shape.setCornerRadius(dp(20));
        shape.setStroke(dp(1), ContextCompat.getColor(getContext(), accent));
        setBackground(shape);
        setTextColor(ContextCompat.getColor(getContext(), foreground));
        setText(label);
        setPadding(dp(10), dp(4), dp(10), dp(4));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}