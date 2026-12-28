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

package org.scalar.settings.look;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Shows the main color of a theme above its two others. */
public class ThemeStyleDrawable extends Drawable {

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mPrimary;
    private final int mSecondary;
    private final int mTertiary;

    ThemeStyleDrawable(int primary, int secondary, int tertiary) {
        mPrimary = primary;
        mSecondary = secondary;
        mTertiary = tertiary;
    }

    @Override
    public void draw(Canvas canvas) {
        drawPart(canvas, mPrimary, 0f, 360f);
        drawPart(canvas, mSecondary, 90f, 90f);
        drawPart(canvas, mTertiary, 0f, 90f);
    }

    private void drawPart(Canvas canvas, int color, float start, float sweep) {
        final Rect bounds = getBounds();
        mPaint.setColor(color);
        canvas.drawArc(bounds.left, bounds.top, bounds.right, bounds.bottom, start, sweep, true,
                mPaint);
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        mPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
