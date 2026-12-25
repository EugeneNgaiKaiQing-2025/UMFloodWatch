package com.um.floodwatch.ui.shared;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import com.um.floodwatch.R;

public final class CenteredContentLayout extends LinearLayout {
    public CenteredContentLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int maxWidth = getResources().getDimensionPixelSize(R.dimen.page_max_width);
        int mode = MeasureSpec.getMode(widthMeasureSpec);
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (mode == MeasureSpec.UNSPECIFIED || width > maxWidth) {
            widthMeasureSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.EXACTLY);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}