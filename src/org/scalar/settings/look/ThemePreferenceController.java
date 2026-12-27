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

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Color;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

import org.json.JSONException;
import org.json.JSONObject;
import org.scalar.settings.widget.OptionsPreference;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.List;

/** Changes one value of the system theme. */
public abstract class ThemePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String TAG = "ThemePreference";

    protected static final String KEY_COLOR = "android.theme.customization.system_palette";

    private final ContentResolver mResolver;

    public ThemePreferenceController(Context context, String key) {
        super(context, key);
        mResolver = context.getContentResolver();
    }

    protected abstract List<Option> getOptions(JSONObject theme);

    protected abstract String getValue(JSONObject theme);

    protected abstract void putValue(JSONObject theme, String value) throws JSONException;

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        final JSONObject theme = readTheme();
        ((OptionsPreference) preference).setOptions(getOptions(theme), getValue(theme));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final JSONObject theme = readTheme();
        try {
            putValue(theme, (String) newValue);
        } catch (JSONException e) {
            Log.w(TAG, "Could not change " + getPreferenceKey(), e);
            return false;
        }
        return Settings.Secure.putString(mResolver,
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, theme.toString());
    }

    protected int getSeedColor(JSONObject theme) {
        try {
            return Color.parseColor("#" + theme.optString(KEY_COLOR));
        } catch (IllegalArgumentException e) {
            return getWallpaperColor();
        }
    }

    protected int getWallpaperColor() {
        final WallpaperColors colors = WallpaperManager.getInstance(mContext)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
        return colors != null ? colors.getPrimaryColor().toArgb() : Color.BLUE;
    }

    private JSONObject readTheme() {
        final String value = Settings.Secure.getString(mResolver,
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES);
        try {
            return TextUtils.isEmpty(value) ? new JSONObject() : new JSONObject(value);
        } catch (JSONException e) {
            Log.w(TAG, "Invalid theme setting", e);
            return new JSONObject();
        }
    }
}
