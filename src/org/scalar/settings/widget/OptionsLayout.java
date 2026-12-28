/*
 * Copyright (C) 2026 Project Scalar
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.scalar.settings.widget;

import android.content.Context;
import android.content.res.Resources;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import com.android.settings.R;

/** Spreads options over the whole width, in as many even columns as fit. */
public class OptionsLayout extends ViewGroup {

    private static final int MIN_COLUMNS = 4;

    private final int mMaxItemSize;
    private final int mMinItemSize;
    private final int mColumnWidth;
    private final int mRowGap;

    private boolean mFirstWide;
    private int mColumns;
    private int mItemSize;

    public OptionsLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        final Resources res = getResources();
        mMaxItemSize = res.getDimensionPixelSize(R.dimen.magnitude_option_size);
        mMinItemSize = res.getDimensionPixelSize(R.dimen.magnitude_option_min_size);
        mColumnWidth = res.getDimensionPixelSize(R.dimen.magnitude_option_column_width);
        mRowGap = res.getDimensionPixelSize(R.dimen.magnitude_option_row_gap);
    }

    /** Makes the first option as wide as two. */
    void setFirstWide(boolean wide) {
        if (mFirstWide != wide) {
            mFirstWide = wide;
            requestLayout();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int width = MeasureSpec.getSize(widthMeasureSpec);
        final int cells = getCell(getChildCount());
        mColumns = findColumns(width, cells);
        mItemSize = Math.min(mMaxItemSize, width / mColumns);
        final int height = MeasureSpec.makeMeasureSpec(mItemSize, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            final int itemWidth = i == 0 && mFirstWide
                    ? mItemSize + Math.round(getPitch(width)) : mItemSize;
            getChildAt(i).measure(
                    MeasureSpec.makeMeasureSpec(itemWidth, MeasureSpec.EXACTLY), height);
        }
        final int rows = (cells + mColumns - 1) / mColumns;
        setMeasuredDimension(width, Math.max(0, rows * (mItemSize + mRowGap) - mRowGap));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int width = r - l;
        final boolean isRtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < getChildCount(); i++) {
            final View child = getChildAt(i);
            final int cell = getCell(i);
            final int start = Math.round(cell % mColumns * getPitch(width));
            final int left = isRtl ? width - start - child.getMeasuredWidth() : start;
            final int top = cell / mColumns * (mItemSize + mRowGap);
            child.layout(left, top, left + child.getMeasuredWidth(), top + mItemSize);
        }
    }

    private int getCell(int index) {
        return mFirstWide && index > 0 ? index + 1 : index;
    }

    private float getPitch(int width) {
        return mColumns > 1 ? (width - mItemSize) / (mColumns - 1f) : 0f;
    }

    /** One row if everything fits, else the most columns that leave no gap at the end. */
    private int findColumns(int width, int cells) {
        if (cells * mMinItemSize <= width) {
            return Math.max(1, cells);
        }
        final int max = Math.max(1, width / mColumnWidth);
        for (int columns = max; columns >= MIN_COLUMNS; columns--) {
            if (cells % columns == 0) {
                return columns;
            }
        }
        return max;
    }
}
