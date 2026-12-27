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

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

import org.json.JSONException;
import org.json.JSONObject;

public class ScalarClockPreferenceController extends TogglePreferenceController {

    private static final String TAG = "ScalarClock";

    private static final String KEY_CLOCK_ID = "clockId";
    private static final String CLOCK_SCALAR = "SCALAR_DOT";
    private static final String CLOCK_DEFAULT = "DEFAULT";

    public ScalarClockPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return CLOCK_SCALAR.equals(readClock().optString(KEY_CLOCK_ID));
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        try {
            final JSONObject clock = readClock()
                    .put(KEY_CLOCK_ID, isChecked ? CLOCK_SCALAR : CLOCK_DEFAULT);
            return Settings.Secure.putString(mContext.getContentResolver(),
                    Settings.Secure.LOCK_SCREEN_CUSTOM_CLOCK_FACE, clock.toString());
        } catch (JSONException e) {
            Log.w(TAG, "Could not set clock", e);
            return false;
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_magnitude;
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
