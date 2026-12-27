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

package org.scalar.settings.screen;

import android.content.Context;
import android.hardware.display.AmbientDisplayConfiguration;
import android.os.UserHandle;
import android.provider.Settings;

import com.android.internal.display.AodTimeoutSettings;

import org.scalar.settings.SettingListPreferenceController;

public class AodTimeoutPreferenceController extends SettingListPreferenceController {

    public AodTimeoutPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return new AmbientDisplayConfiguration(mContext)
                .alwaysOnAvailableForUser(UserHandle.myUserId())
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    protected String getSetting() {
        return Settings.Secure.getString(mContext.getContentResolver(),
                AodTimeoutSettings.KEY);
    }

    @Override
    protected boolean putSetting(String value) {
        return Settings.Secure.putString(mContext.getContentResolver(),
                AodTimeoutSettings.KEY, value);
    }
}
