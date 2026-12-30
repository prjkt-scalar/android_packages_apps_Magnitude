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

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Camera;
import android.graphics.Matrix;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.MathUtils;
import android.view.Surface;
import android.view.View;
import android.view.animation.AnimationUtils;

/** Smoothed tilt of the device, from -1 to 1 around the way it is usually held. */
final class TiltTracker implements SensorEventListener {

    private static final String KEY_TILT_EFFECT = "magnitude_tilt_effect";

    // In m/s²
    private static final float MAX_LEAN = 2.6f;
    private static final float MAX_FORCE = 2f;

    // In the units of Camera, 72 pixels each
    private static final float CAMERA_DISTANCE = 4f;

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

    private final Camera mCamera = new Camera();
    private final Matrix mMatrix = new Matrix();
    private final View mView;
    private final Runnable mFollow = this::follow;
    private final SensorManager mSensorManager;
    private final PowerManager mPowerManager;
    private final Sensor mSensor;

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

    TiltTracker(View view) {
        mView = view;
        final Context context = view.getContext();
        mCamera.setLocation(0f, 0f,
                -CAMERA_DISTANCE * context.getResources().getDisplayMetrics().density);
        mPowerManager = context.getSystemService(PowerManager.class);
        mSensorManager = context.getSystemService(SensorManager.class);
        // Not every device has a gyroscope
        final Sensor gravity = mSensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        mSensor = gravity != null
                ? gravity : mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    float getX() {
        return mTiltX;
    }

    float getY() {
        return mTiltY;
    }

    /** How far the last rib is behind the first one. */
    float getSway() {
        return mSway;
    }

    /** Turns a picture behind the view, which stays still itself. */
    Matrix getLean(float maxDegreesX, float maxDegreesY) {
        mCamera.save();
        mCamera.rotateX(-maxDegreesX * mTiltY);
        mCamera.rotateY(maxDegreesY * mTiltX);
        mCamera.getMatrix(mMatrix);
        mCamera.restore();
        final float centerX = mView.getWidth() / 2f;
        final float centerY = mView.getHeight() / 2f;
        mMatrix.preTranslate(-centerX, -centerY);
        mMatrix.postTranslate(centerX, centerY);
        return mMatrix;
    }

    /** Has to be turned off when the view is detached, the sensor service keeps a reference. */
    void setEnabled(boolean enabled) {
        final boolean listen = enabled && mSensor != null && ValueAnimator.areAnimatorsEnabled()
                && !mPowerManager.isPowerSaveMode()
                && Settings.Secure.getInt(mView.getContext().getContentResolver(),
                        KEY_TILT_EFFECT, 1) != 0;
        if (listen == mListening) {
            return;
        }
        mListening = listen;
        if (listen) {
            mHasRest = false;
            mSensorManager.registerListener(this, mSensor, SensorManager.SENSOR_DELAY_GAME);
            mView.postOnAnimation(mFollow);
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
        switch (mView.getDisplay() != null
                ? mView.getDisplay().getRotation() : Surface.ROTATION_0) {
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
            mView.removeCallbacks(mFollow);
            mView.postOnAnimation(mFollow);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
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

        mView.invalidate();

        final boolean settled = distance < SETTLED && Math.abs(mSway) < SETTLED
                && Math.abs(mEndSpeed) * FOLLOW_SLOW_MS < SETTLED;
        if (mListening && !settled) {
            mView.postOnAnimation(mFollow);
        }
    }

    private static float approach(long elapsedMs, float timeMs) {
        return 1f - (float) Math.exp(-elapsedMs / timeMs);
    }
}
