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

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.android.settings.R;

/** Release banner with a picture that turns behind it. Three taps switch to the next one. */
public class ReleaseCardView extends FrameLayout {

    private static final String PREFERENCES = "release_card";
    private static final String KEY_BANNER = "banner";

    private static final int BANNER_TAPS = 3;

    private static final long CLEAR_MS = 1800L;
    private static final long HOLD_MS = 700L;
    private static final long REVEAL_MS = 1100L;

    private static final int FALLBACK_COLOR = 0xFFF5340B;
    private static final float RIB_WIDTH_DP = 17.25f;
    private static final float MAX_ROTATION_X = 11f;
    private static final float MAX_ROTATION_Y = 15f;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SharedPreferences mPreferences;
    private final TiltTracker mTilt = new TiltTracker(this);
    private final ValueAnimator mClear = ValueAnimator.ofFloat(0f, 1f, 1f, 0f);
    private final ValueAnimator mReveal = ValueAnimator.ofFloat(0f, 1f);
    private final ValueAnimator mHold = ValueAnimator.ofFloat(0f, 1f);
    private final boolean mNight;
    private final float mDensity;
    private final float mRadius;

    private float mTouchX;
    private float mTouchY;
    private boolean mHeld;
    private int mTaps;
    private long mLastTap;
    private int mBanner;
    private int mInk;
    private ImageView mWordmark;
    private TextView mName;
    private RuntimeShader mShader;
    private RuntimeShader mNextShader;

    public ReleaseCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setRequestedFrameRate(REQUESTED_FRAME_RATE_CATEGORY_NORMAL);

        final Resources res = getResources();
        mNight = res.getConfiguration().isNightModeActive();
        mDensity = res.getDisplayMetrics().density;
        mPreferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        mBanner = mPreferences.getInt(KEY_BANNER, 0) % ReleaseArtwork.COUNT;
        mShader = ReleaseArtwork.createShader(res, mBanner);

        mClear.setDuration(CLEAR_MS);
        mClear.setInterpolator(null);
        mClear.addUpdateListener(animation -> invalidate());
        mReveal.setDuration(REVEAL_MS);
        mReveal.addUpdateListener(animation -> {
            setInk(ColorUtils.blendARGB(mInk, ReleaseArtwork.getInk(mBanner, mNight),
                    animation.getAnimatedFraction()));
            invalidate();
        });
        mReveal.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mShader = mNextShader;
                mNextShader = null;
                mInk = ReleaseArtwork.getInk(mBanner, mNight);
                invalidate();
            }
        });

        mHold.setDuration(HOLD_MS);
        mHold.addUpdateListener(animation -> invalidate());

        mRadius = res.getDimension(R.dimen.magnitude_release_card_radius);

        setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
            onTap();
        });
        setOnLongClickListener(v -> {
            // TalkBack long clicks without a press, so there would be no release
            if (!isPressed()) {
                return false;
            }
            mHeld = true;
            getParent().requestDisallowInterceptTouchEvent(true);
            if (mHold.isRunning()) {
                mHold.reverse();
            } else {
                mHold.start();
            }
            return true;
        });
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mWordmark = findViewById(R.id.release_wordmark);
        mName = findViewById(R.id.release_name);
        mInk = ReleaseArtwork.getInk(mBanner, mNight);
        setInk(mInk);
    }

    private void setInk(int color) {
        mWordmark.setColorFilter(color);
        mName.setTextColor(color);
    }

    private void onTap() {
        final long now = SystemClock.uptimeMillis();
        mTaps = now - mLastTap < ViewConfiguration.getDoubleTapTimeout() ? mTaps + 1 : 1;
        mLastTap = now;
        if (mTaps == BANNER_TAPS) {
            showNextBanner();
        } else if (!mClear.isRunning() && !mReveal.isRunning()) {
            mClear.start();
        }
    }

    private void showNextBanner() {
        if (mReveal.isRunning()) {
            return;
        }
        if (mClear.isRunning()) {
            // Jump to where the ribs come back
            final long played = mClear.getCurrentPlayTime();
            mClear.setCurrentPlayTime(Math.max(played, CLEAR_MS - played));
        }
        mBanner = (mBanner + 1) % ReleaseArtwork.COUNT;
        mPreferences.edit().putInt(KEY_BANNER, mBanner).apply();
        mNextShader = ReleaseArtwork.createShader(getResources(), mBanner);
        mReveal.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mHeld || (event.getActionMasked() == MotionEvent.ACTION_DOWN
                && !mClear.isRunning() && !mHold.isRunning())) {
            mTouchX = event.getX();
            mTouchY = event.getY();
            invalidate();
        }
        return super.onTouchEvent(event);
    }

    @Override
    public void setPressed(boolean pressed) {
        super.setPressed(pressed);
        if (mHeld && !pressed) {
            mHeld = false;
            mHold.reverse();
        }
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        mTilt.setEnabled(isVisible);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // RecyclerView can drop a row without a visibility change
        mTilt.setEnabled(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // RuntimeShader throws on a software canvas
        if (!canvas.isHardwareAccelerated()) {
            mPaint.setShader(null);
            mPaint.setColor(FALLBACK_COLOR);
            canvas.drawRoundRect(0, 0, getWidth(), getHeight(), mRadius, mRadius, mPaint);
            return;
        }
        drawBanner(canvas, mShader, 1f);
        if (mNextShader != null) {
            drawBanner(canvas, mNextShader, (float) mReveal.getAnimatedValue());
        }
    }

    private void drawBanner(Canvas canvas, RuntimeShader shader, float reveal) {
        final float rib = RIB_WIDTH_DP * mDensity;
        final float clear = mClear.isRunning() ? (float) mClear.getAnimatedValue() : 0f;
        shader.setFloatUniform("size", getWidth(), getHeight());
        shader.setFloatUniform("ribs", Math.max(1, Math.round(getWidth() / rib)));
        shader.setFloatUniform("tilt", mTilt.getX(), mTilt.getY());
        shader.setFloatUniform("sway", mTilt.getSway());
        shader.setFloatUniform("touch", mTouchX, mTouchY);
        shader.setFloatUniform("clear", clear * clear * (3f - 2f * clear));
        shader.setFloatUniform("night", mNight ? 1f : 0f);
        shader.setFloatUniform("hold", (float) mHold.getAnimatedValue());
        shader.setFloatUniform("reveal", reveal);
        shader.setLocalMatrix(mTilt.getLean(MAX_ROTATION_X, MAX_ROTATION_Y));
        mPaint.setShader(shader);
        canvas.drawRoundRect(0, 0, getWidth(), getHeight(), mRadius, mRadius, mPaint);
    }
}
