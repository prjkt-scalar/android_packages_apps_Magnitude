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
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.MathUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.android.settings.R;

/** Release banner that follows the tilt of the device. Three taps switch to the next one. */
public class ReleaseCardView extends FrameLayout implements SensorEventListener {

    private static final String PREFERENCES = "release_card";
    private static final String KEY_BANNER = "banner";

    private static final int BANNER_TAPS = 3;

    private static final long CLEAR_MS = 1800L;
    private static final long HOLD_MS = 700L;
    private static final long REVEAL_MS = 1100L;

    private static final int FALLBACK_COLOR = 0xFFF5340B;
    private static final float RIB_WIDTH_DP = 17.25f;
    private static final float MAX_ROTATION_X = 7f;
    private static final float MAX_ROTATION_Y = 10f;
    private static final float MAX_FLOAT_DP = 9f;

    // In m/s²
    private static final float MAX_LEAN = 2.6f;
    private static final float MAX_FORCE = 2f;

    private static final float MIN_MOVE = 0.008f;
    private static final float SETTLED = 0.001f;
    private static final float REST_MS = 4000f;
    // Virtual gyroscopes are noisy, so small moves need more smoothing than large ones
    private static final float FOLLOW_SLOW_MS = 260f;
    private static final float FOLLOW_FAST_MS = 55f;
    private static final float FAST_DISTANCE = 0.33f;
    // Per ms. Without a limit the colors flash when the device is shaken.
    private static final float MAX_SPEED = 0.005f;

    private static final float SWAY_STIFFNESS = 0.0002f;
    private static final float SWAY_DAMPING = 0.0155f;
    private static final float SWAY_GAIN = 4f;
    private static final float MAX_SWAY = 1.4f;

    private final Paint mPaint = new Paint();
    private final SharedPreferences mPreferences;
    private final SensorManager mSensorManager;
    private final Sensor mSensor;
    private final ValueAnimator mClear = ValueAnimator.ofFloat(0f, 1f, 1f, 0f);
    private final ValueAnimator mReveal = ValueAnimator.ofFloat(0f, 1f);
    private final ValueAnimator mHold = ValueAnimator.ofFloat(0f, 1f);
    private final boolean mNight;
    private final float mDensity;
    private final Runnable mFollow = this::follow;

    private boolean mListening;
    private boolean mHasRest;
    private long mLastEvent;
    private long mLastFrame;
    private float mRestX;
    private float mRestY;
    private float mTargetX;
    private float mTargetY;
    private float mTiltX;
    private float mTiltY;
    private float mEndX;
    private float mEndSpeed;
    private float mSway;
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
        mSensorManager = context.getSystemService(SensorManager.class);
        // Not every device has a gyroscope
        final Sensor gravity = mSensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        mSensor = gravity != null
                ? gravity : mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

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

        final float radius = res.getDimension(R.dimen.magnitude_release_card_radius);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        setClipToOutline(true);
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
        setListening(isVisible && mSensor != null && ValueAnimator.areAnimatorsEnabled()
                && !getContext().getSystemService(PowerManager.class).isPowerSaveMode());
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // RecyclerView can drop a row without a visibility change
        setListening(false);
    }

    private void setListening(boolean listen) {
        if (listen == mListening) {
            return;
        }
        mListening = listen;
        if (listen) {
            mHasRest = false;
            mSensorManager.registerListener(this, mSensor, SensorManager.SENSOR_DELAY_GAME);
            postOnAnimation(mFollow);
        } else {
            mSensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        final float x = event.values[0];
        final float y = event.values[1];
        final float force = MathUtils.mag(x, y, event.values[2]);
        // An accelerometer also picks up shaking
        if (Math.abs(force - SensorManager.GRAVITY_EARTH) > MAX_FORCE) {
            return;
        }
        final float leanX;
        final float leanY;
        switch (getDisplay() != null ? getDisplay().getRotation() : Surface.ROTATION_0) {
            case Surface.ROTATION_90 -> {
                leanX = -y;
                leanY = x;
            }
            case Surface.ROTATION_180 -> {
                leanX = -x;
                leanY = -y;
            }
            case Surface.ROTATION_270 -> {
                leanX = y;
                leanY = -x;
            }
            default -> {
                leanX = x;
                leanY = y;
            }
        }

        final long now = AnimationUtils.currentAnimationTimeMillis();
        final float rest = mHasRest ? approach(now - mLastEvent, REST_MS) : 1f;
        mHasRest = true;
        mLastEvent = now;
        mRestX = MathUtils.lerp(mRestX, leanX, rest);
        mRestY = MathUtils.lerp(mRestY, leanY, rest);
        final float targetX = MathUtils.constrain((leanX - mRestX) / MAX_LEAN, -1f, 1f);
        final float targetY = MathUtils.constrain((leanY - mRestY) / MAX_LEAN, -1f, 1f);
        if (Math.abs(targetX - mTargetX) > MIN_MOVE || Math.abs(targetY - mTargetY) > MIN_MOVE) {
            mTargetX = targetX;
            mTargetY = targetY;
            removeCallbacks(mFollow);
            postOnAnimation(mFollow);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // RuntimeShader throws on a software canvas
        if (!canvas.isHardwareAccelerated()) {
            canvas.drawColor(FALLBACK_COLOR);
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
        shader.setFloatUniform("tilt", mTiltX, mTiltY);
        shader.setFloatUniform("sway", mSway);
        shader.setFloatUniform("touch", mTouchX, mTouchY);
        shader.setFloatUniform("clear", clear * clear * (3f - 2f * clear));
        shader.setFloatUniform("night", mNight ? 1f : 0f);
        shader.setFloatUniform("hold", (float) mHold.getAnimatedValue());
        shader.setFloatUniform("reveal", reveal);
        mPaint.setShader(shader);
        canvas.drawPaint(mPaint);
    }

    private void follow() {
        final long now = AnimationUtils.currentAnimationTimeMillis();
        final float distance = (float) Math.hypot(mTargetX - mTiltX, mTargetY - mTiltY);
        final float followMs = MathUtils.lerp(FOLLOW_SLOW_MS, FOLLOW_FAST_MS,
                Math.min(1f, distance / FAST_DISTANCE));
        final long elapsed = MathUtils.constrain(now - mLastFrame, 8L, 32L);
        final float follow = approach(elapsed, followMs);
        final float maxStep = MAX_SPEED * elapsed;
        mLastFrame = now;
        mTiltX += MathUtils.constrain((mTargetX - mTiltX) * follow, -maxStep, maxStep);
        mTiltY += MathUtils.constrain((mTargetY - mTiltY) * follow, -maxStep, maxStep);

        mEndSpeed += ((mTiltX - mEndX) * SWAY_STIFFNESS - mEndSpeed * SWAY_DAMPING) * elapsed;
        mEndX += mEndSpeed * elapsed;
        final float sway = MathUtils.constrain(
                (mEndX - mTiltX) * SWAY_GAIN, -MAX_SWAY, MAX_SWAY);
        mSway += MathUtils.constrain(sway - mSway, -maxStep, maxStep);

        setRotationX(-MAX_ROTATION_X * mTiltY);
        setRotationY(MAX_ROTATION_Y * mTiltX);
        final float offset = MAX_FLOAT_DP * mDensity;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).setTranslationX(offset * mTiltX);
            getChildAt(i).setTranslationY(offset * mTiltY);
        }
        invalidate();

        final boolean settled = distance < SETTLED && Math.abs(mSway) < SETTLED
                && Math.abs(mEndSpeed) * FOLLOW_SLOW_MS < SETTLED;
        if (mListening && !settled) {
            postOnAnimation(mFollow);
        }
    }

    private static float approach(long elapsedMs, float timeMs) {
        return 1f - (float) Math.exp(-elapsedMs / timeMs);
    }
}
