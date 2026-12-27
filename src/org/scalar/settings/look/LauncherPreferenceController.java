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

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.utils.ThreadUtils;

/** Changes an option of the default launcher, hidden when the launcher does not have it. */
public abstract class LauncherPreferenceController<T> extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String META_DATA_CONTROL = "com.android.launcher3.grid.control";

    protected PreviewPreference mPreview;

    public LauncherPreferenceController(Context context, String key) {
        super(context, key);
    }

    protected abstract String getQueryPath();

    /** Returns null when the launcher has nothing to choose from. */
    protected abstract T read(Cursor cursor);

    protected abstract void show(Preference preference, T value);

    protected abstract String getUpdatePath();

    protected abstract ContentValues getUpdateValues(Object newValue);

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreview = screen.findPreference(PreviewPreference.KEY);
        screen.findPreference(getPreferenceKey()).setVisible(false);
    }

    @Override
    public void updateState(Preference preference) {
        ThreadUtils.postOnBackgroundThread(() -> {
            final T value = query();
            ThreadUtils.postOnMainThread(() -> {
                if (value != null) {
                    show(preference, value);
                }
                preference.setVisible(value != null);
            });
        });
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final ContentValues values = getUpdateValues(newValue);
        ThreadUtils.postOnBackgroundThread(() -> {
            final Uri uri = getUri(getUpdatePath());
            if (uri != null) {
                mContext.getContentResolver().update(uri, values, null);
            }
        });
        return true;
    }

    private T query() {
        final Uri uri = getUri(getQueryPath());
        if (uri == null) {
            return null;
        }
        try (Cursor cursor = mContext.getContentResolver().query(uri, null, null, null)) {
            return cursor != null ? read(cursor) : null;
        }
    }

    private Uri getUri(String path) {
        final Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        final ResolveInfo info = mContext.getPackageManager().resolveActivity(home,
                PackageManager.MATCH_DEFAULT_ONLY | PackageManager.GET_META_DATA);
        if (info == null || info.activityInfo.metaData == null) {
            return null;
        }
        final String authority = info.activityInfo.metaData.getString(META_DATA_CONTROL);
        return authority == null ? null : new Uri.Builder()
                .scheme(ContentResolver.SCHEME_CONTENT)
                .authority(authority)
                .appendPath(path)
                .build();
    }
}
