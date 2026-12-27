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

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import androidx.preference.Preference;
import androidx.preference.TwoStatePreference;

public class ThemedIconsPreferenceController extends LauncherPreferenceController<Boolean> {

    private static final String COLUMN_VALUE = "boolean_value";

    public ThemedIconsPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    protected String getQueryPath() {
        return "icon_themed";
    }

    @Override
    protected Boolean read(Cursor cursor) {
        return cursor.moveToFirst()
                ? cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_VALUE)) != 0 : null;
    }

    @Override
    protected void show(Preference preference, Boolean isChecked) {
        ((TwoStatePreference) preference).setChecked(isChecked);
        mPreview.setThemedIcons(isChecked);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        mPreview.setThemedIcons((Boolean) newValue);
        return super.onPreferenceChange(preference, newValue);
    }

    @Override
    protected String getUpdatePath() {
        return "icon_themed";
    }

    @Override
    protected ContentValues getUpdateValues(Object newValue) {
        final ContentValues values = new ContentValues();
        values.put(COLUMN_VALUE, (Boolean) newValue);
        return values;
    }
}
