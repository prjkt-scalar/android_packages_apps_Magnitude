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

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import org.scalar.settings.widget.OptionsPreference;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.List;

public class MediaCoverPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public MediaCoverPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        final int value = Settings.System.getInt(mContext.getContentResolver(),
                Settings.System.LOCKSCREEN_MEDIA_COVER, 0);
        ((OptionsPreference) preference).setOptions(List.of(
                createOption(0, R.string.magnitude_cover_off, R.drawable.magnitude_cover_off),
                createOption(1, R.string.magnitude_cover_full, R.drawable.magnitude_cover_full),
                createOption(2, R.string.magnitude_cover_blurred,
                        R.drawable.magnitude_cover_blurred),
                createOption(3, R.string.magnitude_cover_dots, R.drawable.magnitude_cover_dots)),
                String.valueOf(value));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        return Settings.System.putString(mContext.getContentResolver(),
                Settings.System.LOCKSCREEN_MEDIA_COVER, (String) newValue);
    }

    private Option createOption(int value, @StringRes int label, @DrawableRes int preview) {
        return new Option(String.valueOf(value), mContext.getString(label),
                mContext.getDrawable(preview));
    }
}
