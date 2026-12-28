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

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;

import org.json.JSONException;
import org.json.JSONObject;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AccentColorPreferenceController extends ThemePreferenceController {

    private static final String KEY_ACCENT = "android.theme.customization.accent_color";
    private static final String KEY_INDEX = "android.theme.customization.color_index";
    private static final String KEY_SOURCE = "android.theme.customization.color_source";
    private static final String SOURCE_PRESET = "preset";
    private static final String SOURCE_WALLPAPER = "home_wallpaper";

    private Bitmap mWallpaper;

    public AccentColorPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final PreviewPreference preview = screen.findPreference(PreviewPreference.KEY);
        final Preference preference = screen.findPreference(getPreferenceKey());
        preview.setWallpaperListener(wallpaper -> {
            mWallpaper = wallpaper;
            updateState(preference);
        });
    }

    @Override
    protected List<Option> getOptions(JSONObject theme) {
        final String[] names =
                mContext.getResources().getStringArray(R.array.magnitude_accent_entries);
        final String[] values =
                mContext.getResources().getStringArray(R.array.magnitude_accent_values);
        final List<Option> options = new ArrayList<>();
        options.add(new Option(SOURCE_WALLPAPER,
                mContext.getString(R.string.magnitude_accent_wallpaper),
                mWallpaper != null ? new WallpaperDrawable(mWallpaper)
                        : createPill(getWallpaperColor()),
                true));
        for (int i = 0; i < values.length; i++) {
            options.add(new Option(values[i], names[i],
                    createPill(Color.parseColor("#" + values[i]))));
        }
        return options;
    }

    @Override
    protected String getValue(JSONObject theme) {
        if (!SOURCE_PRESET.equals(theme.optString(KEY_SOURCE))) {
            return SOURCE_WALLPAPER;
        }
        return theme.optString(KEY_COLOR).toUpperCase(Locale.ROOT);
    }

    @Override
    protected void putValue(JSONObject theme, String value) throws JSONException {
        theme.remove(KEY_INDEX);
        if (SOURCE_WALLPAPER.equals(value)) {
            theme.remove(KEY_COLOR);
            theme.remove(KEY_ACCENT);
            theme.put(KEY_SOURCE, SOURCE_WALLPAPER);
        } else {
            theme.put(KEY_COLOR, value);
            theme.put(KEY_ACCENT, value);
            theme.put(KEY_SOURCE, SOURCE_PRESET);
        }
    }

    private Drawable createPill(int color) {
        final GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(
                mContext.getResources().getDimension(R.dimen.magnitude_option_size));
        pill.setColor(color);
        return pill;
    }
}
