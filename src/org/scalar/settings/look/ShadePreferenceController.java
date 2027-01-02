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
import android.provider.Settings;

import androidx.annotation.StringRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.system.ShadePanelsPreferenceController;

import org.scalar.settings.widget.OptionsPreference;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.List;

public class ShadePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_MEDIA_PANEL = "magnitude_media_panel";

    private Preference mMediaPanel;

    public ShadePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return ShadePanelsPreferenceController.isDualShadeAvailable(mContext)
                ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mMediaPanel = screen.findPreference(KEY_MEDIA_PANEL);
    }

    @Override
    public void updateState(Preference preference) {
        final int value = Settings.Secure.getInt(mContext.getContentResolver(),
                Settings.Secure.DUAL_SHADE, 0);
        ((OptionsPreference) preference).setOptions(List.of(
                createOption(0, R.string.magnitude_shade_together),
                createOption(1, R.string.magnitude_shade_split)),
                String.valueOf(value));
        mMediaPanel.setVisible(value == 1);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        mMediaPanel.setVisible("1".equals(newValue));
        return Settings.Secure.putString(mContext.getContentResolver(),
                Settings.Secure.DUAL_SHADE, (String) newValue);
    }

    private Option createOption(int value, @StringRes int label) {
        return new Option(String.valueOf(value), mContext.getString(label));
    }
}
