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

package org.scalar.settings.privacy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.android.settingslib.Utils;

/** Draws one dot per app, the busiest in the middle, sized by how often it used a sensor. */
public class AccessMapView extends View {

    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
    private static final int MAX_DOTS = 60;
    private static final float MIN_DOT = 0.12f;
    private static final float MAX_DOT = 0.75f;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long[] mCounts = new long[0];

    public AccessMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mPaint.setColor(Utils.getColorAttrDefaultColor(context, android.R.attr.textColorPrimary));
    }

    /** Counts must be sorted from high to low. */
    void setCounts(long[] counts) {
        mCounts = counts;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int dots = Math.min(mCounts.length, MAX_DOTS);
        if (dots == 0) {
            return;
        }
        final float centerX = getWidth() / 2f;
        final float centerY = getHeight() / 2f;
        final float step = Math.min(centerX, centerY) / (float) (Math.sqrt(dots) + 1);
        final double max = Math.log1p(mCounts[0]);
        for (int i = 0; i < dots; i++) {
            final double distance = step * Math.sqrt(i + 0.5);
            final double angle = i * GOLDEN_ANGLE;
            final float level = (float) (Math.log1p(mCounts[i]) / max);
            canvas.drawCircle(
                    centerX + (float) (distance * Math.cos(angle)),
                    centerY + (float) (distance * Math.sin(angle)),
                    step * (MIN_DOT + (MAX_DOT - MIN_DOT) * level * level), mPaint);
        }
    }
}
