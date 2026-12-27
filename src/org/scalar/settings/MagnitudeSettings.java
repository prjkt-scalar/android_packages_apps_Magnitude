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

import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.SettingsActivity;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import org.scalar.settings.look.PreviewPreference;
import org.scalar.settings.widget.TabCategory;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable
public class MagnitudeSettings extends MagnitudeFragment {

    private static final String STATE_TAB = "tab";

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.magnitude_settings;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        final PreferenceScreen screen = getPreferenceScreen();
        final List<TabCategory> tabs = new ArrayList<>();
        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            if (screen.getPreference(i) instanceof TabCategory tab) {
                tabs.add(tab);
            }
        }
        final PreviewPreference preview = findPreference(PreviewPreference.KEY);
        preview.setTabs(tabs, findTab(tabs, getStartKey(savedInstanceState)));
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        final PreviewPreference preview = findPreference(PreviewPreference.KEY);
        if (preview != null) {
            outState.putString(STATE_TAB, preview.getSelectedTab().getKey());
        }
    }

    /** The key of the last tab, or of the option a search result points to. */
    private String getStartKey(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            return savedInstanceState.getString(STATE_TAB);
        }
        return getArguments() == null ? null
                : getArguments().getString(SettingsActivity.EXTRA_FRAGMENT_ARG_KEY);
    }

    private static TabCategory findTab(List<TabCategory> tabs, String key) {
        for (TabCategory tab : tabs) {
            if (key != null && tab.<Preference>findPreference(key) != null) {
                return tab;
            }
        }
        return tabs.get(0);
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.magnitude_settings);
}
