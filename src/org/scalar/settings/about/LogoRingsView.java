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

package org.scalar.settings.about;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.graphics.PathParser;

import com.android.settings.R;

/**
 * The Scalar logo with an image in the rings that spread out from it. The logo is only outlined on
 * unofficial builds.
 */
public class LogoRingsView extends View {

    private static final float PATH_SIZE = 280f;
    private static final int RING_COUNT = 7;
    private static final float FIRST_RING_WIDTH = 0.62f;
    private static final float RING_WIDTH_STEP = 0.085f;
    private static final int TINT = 0x1AFFFFFF;

    private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint mLogoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Path mLogo;
    private Bitmap mRings;
    private Bitmap mImage;

    public LogoRingsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mPaint.setBlendMode(BlendMode.SRC_IN);
        mLogoPaint.setColor(Color.WHITE);
        mLogoPaint.setStrokeJoin(Paint.Join.ROUND);
        mLogoPaint.setStrokeWidth(
                getResources().getDimension(R.dimen.magnitude_about_logo_stroke));
    }

    /** Draws the mask of the rings, so call it in the background. */
    static Bitmap createRings(Context context) {
        final Resources res = context.getResources();
        final boolean rtl = res.getConfiguration().getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        final int width = res.getDimensionPixelSize(R.dimen.magnitude_about_rings_width);
        final int height = res.getDimensionPixelSize(R.dimen.magnitude_about_header_height);
        final float fade = res.getDimension(R.dimen.magnitude_about_rings_fade);
        final float start = res.getDimension(R.dimen.magnitude_about_ring_start);
        final float step = res.getDimension(R.dimen.magnitude_about_ring_step);
        final Path logo = createLogo(res, width, height, rtl);

        final Bitmap rings = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8);
        final Canvas canvas = new Canvas(rings);
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        for (int i = RING_COUNT - 1; i >= 0; i--) {
            final float inner = start + i * step;
            final float outer = inner + step * (FIRST_RING_WIDTH - i * RING_WIDTH_STEP);
            paint.setBlendMode(BlendMode.SRC_OVER);
            paint.setStrokeWidth(2f * outer);
            canvas.drawPath(logo, paint);
            paint.setBlendMode(BlendMode.CLEAR);
            paint.setStrokeWidth(2f * inner);
            canvas.drawPath(logo, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setBlendMode(BlendMode.DST_IN);
        paint.setShader(new LinearGradient(rtl ? width : 0f, 0f, rtl ? width - fade : fade, 0f,
                Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, width, height, paint);
        return rings;
    }

    private static Path createLogo(Resources res, int width, int height, boolean rtl) {
        final float center = res.getDimension(R.dimen.magnitude_about_logo_center);
        final float scale = res.getDimension(R.dimen.magnitude_about_logo_size) / PATH_SIZE;
        final Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate((rtl ? center : width - center) - PATH_SIZE * scale / 2f,
                (height - PATH_SIZE * scale) / 2f);
        final Path logo = PathParser.createPathFromPathData(
                res.getString(R.string.magnitude_logo_path));
        logo.transform(matrix);
        return logo;
    }

    void setOfficial(boolean official) {
        mLogoPaint.setStyle(official ? Paint.Style.FILL : Paint.Style.STROKE);
        invalidate();
    }

    void setImage(Bitmap rings, Bitmap image, ColorFilter filter) {
        mPaint.setColorFilter(filter);
        mRings = rings;
        mImage = image;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        mLogo = createLogo(getResources(), width, height,
                getLayoutDirection() == LAYOUT_DIRECTION_RTL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mImage != null) {
            canvas.saveLayer(0f, 0f, getWidth(), getHeight(), null);
            final boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            canvas.drawBitmap(mRings, rtl ? 0f : getWidth() - mRings.getWidth(), 0f, null);
            canvas.drawBitmap(mImage, (getWidth() - mImage.getWidth()) / 2f, 0f, mPaint);
            canvas.drawColor(TINT, BlendMode.SRC_ATOP);
            canvas.restore();
        }
        canvas.drawPath(mLogo, mLogoPaint);
    }
}
