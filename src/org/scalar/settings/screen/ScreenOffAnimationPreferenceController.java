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

import android.app.ActivityManager;
import android.content.Context;
import android.provider.Settings;

import org.scalar.settings.SettingListPreferenceController;

public class ScreenOffAnimationPreferenceController extends SettingListPreferenceController {

    public ScreenOffAnimationPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        // DisplayPowerController has no screen-off animation on low RAM devices.
        return ActivityManager.isLowRamDeviceStatic() ? UNSUPPORTED_ON_DEVICE : AVAILABLE;
    }

    @Override
    protected String getSetting() {
        return Settings.System.getString(mContext.getContentResolver(),
                Settings.System.SCREEN_OFF_ANIMATION);
    }

    @Override
    protected boolean putSetting(String value) {
        return Settings.System.putString(mContext.getContentResolver(),
                Settings.System.SCREEN_OFF_ANIMATION, value);
    }
}
