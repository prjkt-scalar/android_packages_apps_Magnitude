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

package org.scalar.settings.privacy;

import android.app.AppOpsManager;
import android.app.AppOpsManager.HistoricalOpsRequest;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.text.format.DateUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.utils.ThreadUtils;
import com.android.settingslib.widget.AppPreference;

import java.lang.ref.WeakReference;
import java.util.List;

@SearchIndexable
public class AccessMapSettings extends DashboardFragment {

    private static final String TAG = "AccessMapSettings";

    private static final String KEY_MAP = "magnitude_access_map";
    private static final String KEY_APPS = "magnitude_access_apps";
    private static final String KEY_EMPTY = "magnitude_access_empty";

    private static final int MAX_LISTED_APPS = 15;

    @Override
    public void onStart() {
        super.onStart();
        final Context context = getContext().getApplicationContext();
        // The system may hold on to the callback after this page is gone.
        final WeakReference<AccessMapSettings> page = new WeakReference<>(this);
        final long now = System.currentTimeMillis();
        final HistoricalOpsRequest request =
                new HistoricalOpsRequest.Builder(now - DateUtils.WEEK_IN_MILLIS, now)
                        .setOpNames(AppAccess.OPS)
                        .setFlags(AppAccess.OP_FLAGS)
                        .build();
        context.getSystemService(AppOpsManager.class).getHistoricalOps(request,
                ThreadUtils.getBackgroundExecutor(), history -> {
                    final List<AppAccess> apps = AppAccess.from(context, history);
                    ThreadUtils.postOnMainThread(() -> show(page.get(), apps));
                });
    }

    private static void show(AccessMapSettings page, List<AppAccess> apps) {
        if (page != null && page.isAdded()) {
            page.show(apps);
        }
    }

    private void show(List<AppAccess> apps) {
        final AccessMapPreference map = findPreference(KEY_MAP);
        final PreferenceCategory category = findPreference(KEY_APPS);
        final Preference empty = findPreference(KEY_EMPTY);

        map.setVisible(!apps.isEmpty());
        map.setCounts(apps.stream().mapToLong(AppAccess::total).toArray());
        category.setVisible(!apps.isEmpty());
        empty.setVisible(apps.isEmpty());

        category.removeAll();
        for (AppAccess app : apps.subList(0, Math.min(apps.size(), MAX_LISTED_APPS))) {
            final AppPreference preference = new AppPreference(getPrefContext());
            preference.setKey(app.packageName);
            preference.setTitle(app.label);
            preference.setIcon(app.icon);
            preference.setSummary(app.getSummary(getContext()));
            preference.setIntent(new Intent(Intent.ACTION_MANAGE_APP_PERMISSIONS)
                    .putExtra(Intent.EXTRA_PACKAGE_NAME, app.packageName));
            category.addPreference(preference);
        }
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.magnitude_access_map;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.magnitude_access_map);
}
