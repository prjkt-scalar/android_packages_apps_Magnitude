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

/** Shows the accent colors of a theme style as rings of dots. */
public class ThemeStyleDrawable extends Drawable {

    private static final int GRID = 7;
    private static final float[] RING_LIMITS = {1.5f, 2.5f, 3.7f};
    private static final float[] RING_RADIUS = {0.44f, 0.36f, 0.26f};

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] mColors;

    ThemeStyleDrawable(int... colors) {
        mColors = colors;
    }

    @Override
    public void draw(Canvas canvas) {
        final Rect bounds = getBounds();
        final float pitch = Math.min(bounds.width(), bounds.height()) / (float) GRID;
        final int center = GRID / 2;
        for (int i = 0; i < GRID * GRID; i++) {
            final int column = i % GRID;
            final int row = i / GRID;
            final double distance = Math.hypot(column - center, row - center);
            for (int ring = 0; ring < RING_LIMITS.length; ring++) {
                if (distance < RING_LIMITS[ring]) {
                    mPaint.setColor(mColors[ring]);
                    canvas.drawCircle(bounds.left + (column + 0.5f) * pitch,
                            bounds.top + (row + 0.5f) * pitch, RING_RADIUS[ring] * pitch, mPaint);
                    break;
                }
            }
        }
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
