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
import android.provider.Settings;

import com.android.settings.core.BasePreferenceController;

/** Hides ambient display options the device has no hardware for. */
public class AmbientPreferenceController extends BasePreferenceController {

    public AmbientPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        final AmbientDisplayConfiguration config = new AmbientDisplayConfiguration(mContext);
        final boolean available = switch (getPreferenceKey()) {
            case Settings.Secure.DOZE_TAP_GESTURE_AMBIENT -> config.tapSensorAvailable();
            case Settings.Secure.DOZE_PICK_UP_GESTURE_AMBIENT ->
                    config.dozePickupSensorAvailable();
            default -> config.pulseOnNotificationAvailable();
        };
        return available ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
