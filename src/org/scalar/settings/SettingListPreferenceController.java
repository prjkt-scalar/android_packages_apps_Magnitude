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

package org.scalar.settings;

import android.content.Context;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

/** Binds a list to a setting, the first entry is the default. */
public abstract class SettingListPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public SettingListPreferenceController(Context context, String key) {
        super(context, key);
    }

    protected abstract String getSetting();

    protected abstract boolean putSetting(String value);

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        final ListPreference list = (ListPreference) preference;
        final int index = list.findIndexOfValue(getSetting());
        list.setValueIndex(Math.max(index, 0));
        list.setSummary(list.getEntry());
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!putSetting((String) newValue)) {
            return false;
        }
        updateState(preference);
        return true;
    }
}
