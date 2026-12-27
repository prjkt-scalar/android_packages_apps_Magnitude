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
import android.view.Display;

import com.android.settings.core.BasePreferenceController;

import java.util.Arrays;

public class BatterySaverRefreshRatePreferenceController extends BasePreferenceController {

    private static final float LOW_REFRESH_RATE = 61f;

    public BatterySaverRefreshRatePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        final Display display = mContext.getDisplayNoVerify();
        final boolean available = display != null && Arrays.stream(display.getSupportedModes())
                .anyMatch(mode -> mode.getRefreshRate() > LOW_REFRESH_RATE);
        return available ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
