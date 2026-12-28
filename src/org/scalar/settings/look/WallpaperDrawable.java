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

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** The middle of the wallpaper with round ends. */
class WallpaperDrawable extends Drawable {

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix mMatrix = new Matrix();
    private final BitmapShader mShader;
    private final int mWidth;
    private final int mHeight;

    WallpaperDrawable(Bitmap wallpaper) {
        mShader = new BitmapShader(wallpaper, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        mWidth = wallpaper.getWidth();
        mHeight = wallpaper.getHeight();
        mPaint.setShader(mShader);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        final float scale = Math.max((float) bounds.width() / mWidth,
                (float) bounds.height() / mHeight);
        mMatrix.setScale(scale, scale);
        mMatrix.postTranslate(bounds.exactCenterX() - mWidth * scale / 2f,
                bounds.exactCenterY() - mHeight * scale / 2f);
        mShader.setLocalMatrix(mMatrix);
    }

    @Override
    public void draw(Canvas canvas) {
        final Rect bounds = getBounds();
        final float radius = bounds.height() / 2f;
        canvas.drawRoundRect(bounds.left, bounds.top, bounds.right, bounds.bottom,
                radius, radius, mPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        mPaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        mPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
