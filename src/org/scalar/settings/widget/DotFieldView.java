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

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;

/** Fills its width with dots that show a drawable and follow the finger. */
public class DotFieldView extends View {

    // Has to stay sorted by attribute id.
    private static final int[] ATTRS = {
            android.R.attr.textColor, android.R.attr.src, android.R.attr.rowCount};

    private static final int SAMPLES = 8;

    private static final float MIN_RADIUS = 0.07f;
    private static final float MAX_RADIUS = 0.43f;
    private static final float MIN_ALPHA = 0.25f;
    private static final float TOUCH_SIZE = 2.4f;

    private static final float RISE_MS = 160f;
    private static final float FADE_MS = 700f;
    private static final float REVEAL_MS = 350f;
    private static final float REVEAL_STAGGER_MS = 25f;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mColor;

    private final float[][] mLevels;
    private int mColumns;
    private int mRows;
    private float mPitch;

    private float mTouchX;
    private float mTouchY;
    private float mTouchLevel;
    private boolean mTouching;
    private long mLastFrame;
    private long mRevealStart;

    public DotFieldView(Context context, AttributeSet attrs) {
        super(context, attrs);
        final TypedArray a = context.obtainStyledAttributes(attrs, ATTRS);
        mColor = a.getColor(0, Color.WHITE);
        mLevels = sample(a.getDrawable(1), a.getInt(2, 1));
        a.recycle();
    }

    private static float[][] sample(Drawable drawable, int rows) {
        final int columns = Math.round(
                (float) rows * drawable.getIntrinsicWidth() / drawable.getIntrinsicHeight());
        final Bitmap bitmap = Bitmap.createBitmap(
                columns * SAMPLES, rows * SAMPLES, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
        drawable.draw(new Canvas(bitmap));
        final float[][] levels = new float[rows][columns];
        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {
                levels[y / SAMPLES][x / SAMPLES] +=
                        Color.alpha(bitmap.getPixel(x, y)) / 255f / (SAMPLES * SAMPLES);
            }
        }
        bitmap.recycle();
        return levels;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        final int columns = mLevels[0].length;
        mRows = mLevels.length + 2;
        mPitch = Math.min((float) w / columns, (float) h / mRows);
        // Keep the drawable centered on the grid.
        mColumns = mPitch > 0f ? (int) (w / mPitch) : 0;
        mColumns -= (mColumns - columns) % 2;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (ValueAnimator.areAnimatorsEnabled()) {
            mRevealStart = AnimationUtils.currentAnimationTimeMillis();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                mTouchX = event.getX();
                mTouchY = event.getY();
                mTouching = true;
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mTouching = false;
                break;
        }
        mLastFrame = AnimationUtils.currentAnimationTimeMillis();
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mPitch <= 0f) {
            return;
        }
        final long now = AnimationUtils.currentAnimationTimeMillis();
        final float elapsed = now - mLastFrame;
        mLastFrame = now;
        mTouchLevel = mTouching
                ? Math.min(1f, mTouchLevel + elapsed / RISE_MS)
                : Math.max(0f, mTouchLevel - elapsed / FADE_MS);

        final float left = (getWidth() - (mColumns - 1) * mPitch) / 2f;
        final float top = (getHeight() - (mRows - 1) * mPitch) / 2f;
        final int firstColumn = (mColumns - mLevels[0].length) / 2;
        final int firstRow = (mRows - mLevels.length) / 2;
        final float touchSize = TOUCH_SIZE * mPitch;
        final float revealTime = mRevealStart == 0L ? Float.MAX_VALUE : now - mRevealStart;

        mPaint.setColor(mColor);
        for (int row = 0; row < mRows; row++) {
            for (int column = 0; column < mColumns; column++) {
                final float x = left + column * mPitch;
                final float y = top + row * mPitch;
                float value = getLevel(row - firstRow, column - firstColumn);
                final float distance = (float) Math.hypot(
                        column - (mColumns - 1) / 2f, row - (mRows - 1) / 2f);
                value *= Math.clamp(
                        (revealTime - REVEAL_STAGGER_MS * distance) / REVEAL_MS, 0f, 1f);
                if (mTouchLevel > 0f) {
                    final float dx = (x - mTouchX) / touchSize;
                    final float dy = (y - mTouchY) / touchSize;
                    value += mTouchLevel * (float) Math.exp(-(dx * dx + dy * dy) / 2f);
                }
                value = Math.min(1f, value);
                mPaint.setAlpha((int) (Color.alpha(mColor)
                        * (MIN_ALPHA + (1f - MIN_ALPHA) * value)));
                canvas.drawCircle(x, y,
                        mPitch * (MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * value), mPaint);
            }
        }

        final boolean revealing =
                revealTime < REVEAL_MS + REVEAL_STAGGER_MS * (mColumns + mRows) / 2f;
        if (!revealing) {
            mRevealStart = 0L;
        }
        if (revealing || (mTouching ? mTouchLevel < 1f : mTouchLevel > 0f)) {
            postInvalidateOnAnimation();
        }
    }

    private float getLevel(int row, int column) {
        if (row < 0 || row >= mLevels.length || column < 0 || column >= mLevels[row].length) {
            return 0f;
        }
        return mLevels[row][column];
    }
}
