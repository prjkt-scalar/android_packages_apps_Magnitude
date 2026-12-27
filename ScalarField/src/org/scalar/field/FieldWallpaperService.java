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

package org.scalar.field;

import android.app.WallpaperColors;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.SurfaceHolder;

import java.util.List;

public class FieldWallpaperService extends WallpaperService {

    private static final float SPACING_DP = 27f;
    private static final float MIN_RADIUS_DP = 0.8f;
    private static final float MAX_RADIUS_DP = 5f;
    private static final float TOUCH_SIZE_DP = 80f;
    private static final int MIN_ALPHA = 40;
    private static final int MAX_ALPHA = 200;

    private static final float RISE_MS = 160f;
    private static final float FADE_MS = 900f;

    private static final float WAVE_LEVEL = 0.35f;
    private static final float WAVE_FADE_MS = 1200f;
    private static final long WAVE_PERIOD_MS = 6000;
    private static final long WAVE_FRAME_MS = 25;

    @Override
    public Engine onCreateEngine() {
        return new FieldEngine();
    }

    private class FieldEngine extends Engine implements Choreographer.FrameCallback {

        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float mDensity = getResources().getDisplayMetrics().density;

        private int mWidth;
        private int mHeight;
        private int mColumns;
        private int mRows;
        private float[] mField = new float[0];

        private float mTouchX;
        private float mTouchY;
        private float mTouchLevel;
        private boolean mTouching;
        private float mWaveLevel;
        private boolean mMusicPlaying;
        private boolean mAnimating;
        private long mLastFrame;

        private final AudioManager mAudioManager = getSystemService(AudioManager.class);
        private final AudioManager.AudioPlaybackCallback mPlaybackCallback =
                new AudioManager.AudioPlaybackCallback() {
                    @Override
                    public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
                        updateMusic(configs);
                    }
                };

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            setTouchEventsEnabled(true);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            mWidth = width;
            mHeight = height;
            mColumns = Math.round(width / (SPACING_DP * mDensity));
            mRows = Math.round(height / (SPACING_DP * mDensity));
            mField = new float[mColumns * mRows];
            for (int i = 0; i < mField.length; i++) {
                final float x = (i % mColumns + 0.5f) / mColumns;
                final float y = (i / mColumns + 0.5f) / mRows * height / width;
                final float bottom = (float) height / width;
                mField[i] = 0.75f * bell(x - 0.78f, y - 0.72f * bottom, 0.30f)
                        + 0.45f * bell(x - 0.18f, y - 0.30f * bottom, 0.24f);
            }
        }

        @Override
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            super.onSurfaceRedrawNeeded(holder);
            draw();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            mAudioManager.unregisterAudioPlaybackCallback(mPlaybackCallback);
            if (visible) {
                draw();
                mAudioManager.registerAudioPlaybackCallback(mPlaybackCallback, null);
                updateMusic(mAudioManager.getActivePlaybackConfigurations());
            } else {
                stop();
            }
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            stop();
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onDestroy() {
            mAudioManager.unregisterAudioPlaybackCallback(mPlaybackCallback);
            stop();
            super.onDestroy();
        }

        private void updateMusic(List<AudioPlaybackConfiguration> configs) {
            mMusicPlaying = configs.stream().anyMatch(config ->
                    config.getAudioAttributes().getUsage() == AudioAttributes.USAGE_MEDIA);
            animate();
        }

        @Override
        public void onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                    mTouchX = event.getX();
                    mTouchY = event.getY();
                    mTouching = true;
                    animate();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    mTouching = false;
                    animate();
                    break;
            }
        }

        @Override
        public WallpaperColors onComputeColors() {
            return new WallpaperColors(
                    Color.valueOf(Color.BLACK), Color.valueOf(Color.WHITE), null);
        }

        @Override
        public void doFrame(long frameTimeNanos) {
            final long now = SystemClock.uptimeMillis();
            final float elapsed = now - mLastFrame;
            mLastFrame = now;
            mTouchLevel = mTouching
                    ? Math.min(1f, mTouchLevel + elapsed / RISE_MS)
                    : Math.max(0f, mTouchLevel - elapsed / FADE_MS);
            mWaveLevel = mMusicPlaying
                    ? Math.min(1f, mWaveLevel + elapsed / WAVE_FADE_MS)
                    : Math.max(0f, mWaveLevel - elapsed / WAVE_FADE_MS);
            draw();
            // Without touch or music nothing moves, so stop drawing.
            final boolean touchMoving = mTouching ? mTouchLevel < 1f : mTouchLevel > 0f;
            mAnimating = touchMoving || mWaveLevel > 0f || mMusicPlaying;
            if (touchMoving) {
                Choreographer.getInstance().postFrameCallback(this);
            } else if (mAnimating) {
                Choreographer.getInstance().postFrameCallbackDelayed(this, WAVE_FRAME_MS);
            }
        }

        private void animate() {
            if (!mAnimating && isVisible()) {
                mAnimating = true;
                mLastFrame = SystemClock.uptimeMillis();
                Choreographer.getInstance().postFrameCallback(this);
            }
        }

        private void stop() {
            Choreographer.getInstance().removeFrameCallback(this);
            mAnimating = false;
            mTouching = false;
            mTouchLevel = 0f;
            mWaveLevel = 0f;
            mMusicPlaying = false;
        }

        private void draw() {
            final SurfaceHolder holder = getSurfaceHolder();
            if (mField.length == 0 || !holder.getSurface().isValid()) {
                return;
            }
            final Canvas canvas = holder.lockHardwareCanvas();
            if (canvas == null) {
                return;
            }
            try {
                drawField(canvas);
            } finally {
                holder.unlockCanvasAndPost(canvas);
            }
        }

        private void drawField(Canvas canvas) {
            canvas.drawColor(Color.BLACK);
            final float level = mTouchLevel * mTouchLevel * (3f - 2f * mTouchLevel);
            final double phase = SystemClock.uptimeMillis() % WAVE_PERIOD_MS
                    * 2 * Math.PI / WAVE_PERIOD_MS;
            for (int i = 0; i < mField.length; i++) {
                final float x = (i % mColumns + 0.5f) * mWidth / mColumns;
                final float y = (i / mColumns + 0.5f) * mHeight / mRows;
                float value = mField[i];
                if (level > 0f) {
                    value += level * bell(x - mTouchX, y - mTouchY, TOUCH_SIZE_DP * mDensity);
                }
                if (mWaveLevel > 0f) {
                    final double wave = Math.sin(phase * 2 - i % mColumns * 0.45)
                            * Math.sin(phase + i / mColumns * 0.3);
                    value += mWaveLevel * WAVE_LEVEL * (float) wave;
                }
                value = Math.clamp(value, 0f, 1f);
                mPaint.setColor(Color.WHITE);
                mPaint.setAlpha((int) (MIN_ALPHA + (MAX_ALPHA - MIN_ALPHA) * value));
                canvas.drawCircle(x, y, mDensity
                        * (MIN_RADIUS_DP + (MAX_RADIUS_DP - MIN_RADIUS_DP) * value), mPaint);
            }
        }
    }

    private static float bell(float x, float y, float size) {
        return (float) Math.exp(-(x * x + y * y) / (2f * size * size));
    }
}
