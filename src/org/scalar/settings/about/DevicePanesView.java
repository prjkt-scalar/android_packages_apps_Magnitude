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

import android.app.ActivityManager;
import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RuntimeShader;
import android.graphics.drawable.Drawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemProperties;
import android.os.UserManager;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.text.format.Formatter.BytesResult;
import android.text.style.RelativeSizeSpan;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.internal.os.PowerProfile;
import com.android.settings.R;
import com.android.settingslib.Utils;
import com.android.settingslib.fuelgauge.BatteryUtils;
import com.android.settingslib.utils.ThreadUtils;

import java.io.IOException;

/** The device and its hardware, on panes cut out of one picture that follows the tilt. */
public class DevicePanesView extends LinearLayout {

    private static final String TAG = "DevicePanesView";

    // The name the chip is sold under, set by the device tree
    private static final String PROP_PROCESSOR = "ro.scalar.processor";
    private static final String PROP_CODENAME = "ro.scalar.codename";

    private static final int[] PANES = {
        R.id.device_pane, R.id.storage_pane, R.id.memory_pane, R.id.battery_pane
    };

    private static final int FALLBACK_COLOR = 0xFF0848A6;
    private static final float UNIT_SIZE = 0.625f;
    private static final float RIB_WIDTH_DP = 17.25f;
    private static final float MAX_ROTATION_X = 8f;
    private static final float MAX_ROTATION_Y = 11f;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RuntimeShader mShader = new RuntimeShader(DeviceArtwork.SHADER);
    private final TiltTracker mTilt = new TiltTracker(this);
    private final Path mPanes = new Path();
    private final Path mOutline = new Path();
    private final Rect mBounds = new Rect();
    private final Matrix mMirror = new Matrix();
    private final float mDensity;
    private final float mRadius;
    private final float mPaneRadius;

    public DevicePanesView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setRequestedFrameRate(REQUESTED_FRAME_RATE_CATEGORY_NORMAL);

        final Resources res = getResources();
        mDensity = res.getDisplayMetrics().density;
        mRadius = res.getDimension(R.dimen.magnitude_release_card_radius);
        mPaneRadius = res.getDimension(R.dimen.magnitude_pane_radius);
        mShader.setFloatUniform("night", res.getConfiguration().isNightModeActive() ? 1f : 0f);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        final Context context = getContext();
        setText(R.id.device_codename, context.getString(R.string.magnitude_about_codename,
                SystemProperties.get(PROP_CODENAME, context.getString(R.string.unknown))));
        setText(R.id.processor, getProcessor());
        if (UserManager.supportsMultipleUsers()) {
            findViewById(R.id.user_photo).setOnClickListener(v ->
                    context.startActivity(new Intent(Settings.ACTION_USER_SETTINGS)));
        }
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        mTilt.setEnabled(isVisible);
        if (isVisible) {
            load();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // RecyclerView can drop a row without a visibility change
        mTilt.setEnabled(false);
    }

    private void load() {
        final Context context = getContext();
        ThreadUtils.postOnBackgroundThread(() -> {
            final UserManager userManager = context.getSystemService(UserManager.class);
            final Drawable photo = Utils.getUserIcon(context, userManager,
                    userManager.getUserInfo(context.getUserId()));
            final CharSequence memory = getMemory();
            final CharSequence battery = getBattery();
            ThreadUtils.postOnMainThread(() -> {
                ((ImageView) findViewById(R.id.user_photo)).setImageDrawable(photo);
                setText(R.id.memory, memory);
                setText(R.id.battery, battery);
            });
            loadStorage();
        });
    }

    private void loadStorage() {
        final StorageStatsManager stats = getContext().getSystemService(StorageStatsManager.class);
        try {
            final long total = stats.getTotalBytes(StorageManager.UUID_DEFAULT);
            final long free = stats.getFreeBytes(StorageManager.UUID_DEFAULT);
            final BytesResult used = format(total - free);
            final BytesResult size = format(total);
            ThreadUtils.postOnMainThread(() -> {
                setText(R.id.storage, withUnit(used.value, used.units));
                setText(R.id.storage_total, getContext().getString(
                        R.string.magnitude_about_storage_total, size.value, size.units));
            });
        } catch (IOException e) {
            Log.w(TAG, "Failed to read the storage size", e);
        }
    }

    private static String getProcessor() {
        final String name = SystemProperties.get(PROP_PROCESSOR);
        return TextUtils.isEmpty(name) ? Build.SOC_MANUFACTURER + " " + Build.SOC_MODEL : name;
    }

    private CharSequence getMemory() {
        final ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        getContext().getSystemService(ActivityManager.class).getMemoryInfo(info);
        // The firmware keeps a part, and above 4 GB there are only even sizes
        final double total = (double) info.totalMem / (1L << 30);
        final long size = total > 4 ? 2 * (long) Math.ceil(total / 2) : (long) Math.ceil(total);
        return withUnit(String.format("%d", size),
                format(size * 1_000_000_000L).units);
    }

    private CharSequence getBattery() {
        final int design = BatteryUtils.getBatteryIntent(getContext())
                .getIntExtra(BatteryManager.EXTRA_DESIGN_CAPACITY, 0) / 1000;
        final int capacity = design > 0
                ? design : (int) new PowerProfile(getContext()).getBatteryCapacity();
        return withUnit(String.format("%d", capacity),
                getContext().getString(R.string.magnitude_about_battery_unit));
    }

    private BytesResult format(long bytes) {
        return Formatter.formatBytes(getResources(), bytes, Formatter.FLAG_SHORTER);
    }

    private static CharSequence withUnit(String value, String unit) {
        return new SpannableStringBuilder(value).append(" ").append(unit,
                new RelativeSizeSpan(UNIT_SIZE), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void setText(int id, CharSequence text) {
        ((TextView) findViewById(id)).setText(text);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        mPanes.rewind();
        for (int id : PANES) {
            final View pane = findViewById(id);
            mBounds.set(0, 0, pane.getWidth(), pane.getHeight());
            offsetDescendantRectToMyCoords(pane, mBounds);
            mPanes.addRoundRect(mBounds.left, mBounds.top, mBounds.right, mBounds.bottom,
                    mPaneRadius, mPaneRadius, Path.Direction.CW);
        }
        mOutline.rewind();
        mOutline.addRoundRect(0, 0, getWidth(), getHeight(), mRadius, mRadius, Path.Direction.CW);
        mPanes.op(mOutline, Path.Op.INTERSECT);

        final float width = getWidth();
        mShader.setFloatUniform("size", width, getHeight());
        mShader.setFloatUniform("split", findViewById(R.id.device_pane).getBottom());
        mShader.setFloatUniform("ribs",
                Math.max(1, Math.round(width / (RIB_WIDTH_DP * mDensity))));
        mMirror.setScale(isLayoutRtl() ? -1f : 1f, 1f, width / 2f, 0f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // RuntimeShader throws on a software canvas
        if (canvas.isHardwareAccelerated()) {
            mShader.setFloatUniform("tilt",
                    isLayoutRtl() ? -mTilt.getX() : mTilt.getX(), mTilt.getY());
            mShader.setFloatUniform("sway", isLayoutRtl() ? -mTilt.getSway() : mTilt.getSway());
            final Matrix picture = mTilt.getLean(MAX_ROTATION_X, MAX_ROTATION_Y);
            picture.preConcat(mMirror);
            mShader.setLocalMatrix(picture);
            mPaint.setShader(mShader);
        } else {
            mPaint.setShader(null);
            mPaint.setColor(FALLBACK_COLOR);
        }
        canvas.drawPath(mPanes, mPaint);
    }
}
