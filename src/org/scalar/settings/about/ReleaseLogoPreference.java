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

package org.scalar.settings.about;

import android.content.Context;
import android.os.Build;
import android.os.SystemProperties;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.widget.GroupSectionDividerMixin;

/** Shows the release banner with the codename and Android version. */
public class ReleaseLogoPreference extends Preference implements GroupSectionDividerMixin {

    public ReleaseLogoPreference(Context context) {
        super(context);
        setLayoutResource(R.layout.magnitude_release_logo);
        setSelectable(false);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final Context context = getContext();
        final String codename = SystemProperties.get("ro.scalar.codename",
                context.getString(R.string.unknown));
        ((TextView) holder.findViewById(R.id.release_name)).setText(context.getString(
                R.string.magnitude_release_name, codename,
                Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY));
    }
}
