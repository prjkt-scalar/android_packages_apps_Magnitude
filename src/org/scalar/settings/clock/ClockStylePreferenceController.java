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

package org.scalar.settings.clock;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import org.json.JSONException;
import org.json.JSONObject;

import org.scalar.settings.widget.OptionsPreference;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.List;

public class ClockStylePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String TAG = "ClockStyle";

    private static final String KEY_CLOCK_ID = "clockId";
    private static final String KEY_DOT_OPTIONS = "magnitude_clock_dot_options";
    private static final String CLOCK_DEFAULT = "DEFAULT";
    private static final String CLOCK_DOT = "SCALAR_DOT";

    private Preference mDotOptions;

    public ClockStylePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mDotOptions = screen.findPreference(KEY_DOT_OPTIONS);
    }

    @Override
    public void updateState(Preference preference) {
        final String clock = readClock().optString(KEY_CLOCK_ID, CLOCK_DEFAULT);
        ((OptionsPreference) preference).setOptions(List.of(
                createOption(CLOCK_DEFAULT, R.string.magnitude_clock_default,
                        R.drawable.magnitude_clock_default),
                createOption(CLOCK_DOT, R.string.magnitude_clock_dots,
                        R.drawable.magnitude_clock_dots),
                createOption("STACK", R.string.magnitude_clock_stack,
                        R.drawable.magnitude_clock_stack),
                createOption("WORD", R.string.magnitude_clock_words,
                        R.drawable.magnitude_clock_words)),
                clock);
        mDotOptions.setVisible(CLOCK_DOT.equals(clock));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        try {
            final JSONObject clock = readClock().put(KEY_CLOCK_ID, newValue);
            if (!Settings.Secure.putString(mContext.getContentResolver(),
                    Settings.Secure.LOCK_SCREEN_CUSTOM_CLOCK_FACE, clock.toString())) {
                return false;
            }
        } catch (JSONException e) {
            Log.w(TAG, "Could not set clock", e);
            return false;
        }
        mDotOptions.setVisible(CLOCK_DOT.equals(newValue));
        return true;
    }

    private Option createOption(String value, @StringRes int label, @DrawableRes int preview) {
        return new Option(value, mContext.getString(label), mContext.getDrawable(preview));
    }

    private JSONObject readClock() {
        final String value = Settings.Secure.getString(mContext.getContentResolver(),
                Settings.Secure.LOCK_SCREEN_CUSTOM_CLOCK_FACE);
        try {
            return TextUtils.isEmpty(value) ? new JSONObject() : new JSONObject(value);
        } catch (JSONException e) {
            Log.w(TAG, "Invalid clock setting", e);
            return new JSONObject();
        }
    }
}
