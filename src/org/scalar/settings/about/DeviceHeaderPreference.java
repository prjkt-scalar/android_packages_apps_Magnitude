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

import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settings.widget.ValidatedEditTextPreference;
import com.android.settingslib.utils.ThreadUtils;
import com.android.settingslib.widget.GroupSectionDividerMixin;

import org.scalar.settings.widget.WallpaperImage;

/** The device name on the blurred wallpaper. A tap renames the device. */
public class DeviceHeaderPreference extends ValidatedEditTextPreference
        implements GroupSectionDividerMixin {

    private static final String PROP_RELEASE_TYPE = "ro.lineage.releasetype";
    private static final String RELEASE_TYPE_OFFICIAL = "OFFICIAL";
    private static final float RINGS_BRIGHTNESS = 2f;

    private final boolean mOfficial =
            RELEASE_TYPE_OFFICIAL.equals(SystemProperties.get(PROP_RELEASE_TYPE));
    private final WallpaperManager mWallpaperManager;
    private final WallpaperManager.OnColorsChangedListener mWallpaperListener = (colors, which) -> {
        if ((which & WallpaperManager.FLAG_SYSTEM) != 0) {
            loadWallpaper();
        }
    };

    private WallpaperImage mWallpaper;
    private Bitmap mRings;

    public DeviceHeaderPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        mWallpaperManager = context.getSystemService(WallpaperManager.class);
        setLayoutResource(R.layout.magnitude_device_header);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        mWallpaperManager.addOnColorsChangedListener(
                mWallpaperListener, new Handler(Looper.getMainLooper()));
        loadWallpaper();
    }

    @Override
    public void onDetached() {
        mWallpaperManager.removeOnColorsChangedListener(mWallpaperListener);
        super.onDetached();
    }

    private void loadWallpaper() {
        final Resources res = getContext().getResources();
        final int width = res.getDisplayMetrics().widthPixels;
        final int height = res.getDimensionPixelSize(R.dimen.magnitude_about_header_height);
        ThreadUtils.postOnBackgroundThread(() -> {
            final WallpaperImage wallpaper = WallpaperImage.load(getContext(), width, height);
            final Bitmap rings = LogoRingsView.createRings(getContext());
            ThreadUtils.postOnMainThread(() -> {
                mWallpaper = wallpaper;
                mRings = rings;
                notifyChanged();
            });
        });
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        ((TextView) holder.findViewById(R.id.device_name)).setText(getSummary());
        ((TextView) holder.findViewById(R.id.device_model)).setText(getModel());
        final LogoRingsView logo = (LogoRingsView) holder.findViewById(R.id.logo_rings);
        logo.setOfficial(mOfficial);
        if (mWallpaper == null) {
            return;
        }
        final ImageView background = (ImageView) holder.findViewById(R.id.wallpaper);
        final float radius = getContext().getResources()
                .getDimension(R.dimen.magnitude_about_blur_radius);
        background.setImageBitmap(mWallpaper.bitmap());
        background.setColorFilter(createFilter(mWallpaper.brightness()));
        background.setRenderEffect(
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        logo.setImage(mRings, mWallpaper.bitmap(),
                createFilter(Math.min(1f, RINGS_BRIGHTNESS * mWallpaper.brightness())));
    }

    private String getModel() {
        final Context context = getContext();
        if (TextUtils.equals(getSummary(), Build.MODEL)) {
            return context.getString(mOfficial
                    ? R.string.magnitude_build_official : R.string.magnitude_build_unofficial);
        }
        return context.getString(mOfficial
                ? R.string.magnitude_model_official : R.string.magnitude_model_unofficial,
                Build.MODEL);
    }

    private static ColorFilter createFilter(float brightness) {
        final ColorMatrix matrix = new ColorMatrix();
        matrix.setScale(brightness, brightness, brightness, 1f);
        return new ColorMatrixColorFilter(matrix);
    }
}
