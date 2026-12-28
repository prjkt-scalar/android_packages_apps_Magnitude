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

package org.scalar.settings.sound;

import android.content.Context;
import android.provider.Settings;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import org.scalar.settings.widget.OptionsPreference;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.List;

public class VolumePanelPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String VOLUME_STYLE = "compose_volume_style";
    private static final int STYLE_STOCK = -1;
    private static final int STYLE_AXION = 0;
    private static final int STYLE_LUNARIS = 1;
    private static final int STYLE_MOTO = 2;

    public VolumePanelPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        final int value = Settings.System.getInt(mContext.getContentResolver(),
                VOLUME_STYLE, STYLE_STOCK);
        ((OptionsPreference) preference).setOptions(List.of(
                createOption(STYLE_STOCK, R.string.magnitude_volume_default,
                        R.drawable.magnitude_volume_default),
                createOption(STYLE_AXION, R.string.magnitude_volume_axion,
                        R.drawable.magnitude_volume_axion),
                createOption(STYLE_LUNARIS, R.string.magnitude_volume_lunaris,
                        R.drawable.magnitude_volume_lunaris),
                createOption(STYLE_MOTO, R.string.magnitude_volume_moto,
                        R.drawable.magnitude_volume_moto)),
                String.valueOf(value));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        return Settings.System.putString(mContext.getContentResolver(),
                VOLUME_STYLE, (String) newValue);
    }

    private Option createOption(int value, @StringRes int label, @DrawableRes int preview) {
        return new Option(String.valueOf(value), mContext.getString(label),
                mContext.getDrawable(preview));
    }
}
