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
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.animation.OvershootInterpolator;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.widget.GroupSectionDividerMixin;

/** The Scalar logo, which turns into place when it is first shown or tapped. */
public class ReleaseLogoPreference extends Preference implements GroupSectionDividerMixin {

    private static final float START_ROTATION = -270f;
    private static final float OVERSHOOT = 1.1f;
    private static final long TURN_MS = 1500L;

    private boolean mShown;

    public ReleaseLogoPreference(Context context) {
        super(context);
        setLayoutResource(R.layout.magnitude_release_logo);
        setSelectable(false);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final View logo = holder.findViewById(R.id.release_logo);
        holder.findViewById(R.id.release_lockup).setOnClickListener(v -> turn(logo)
                .withEndAction(() -> v.performHapticFeedback(HapticFeedbackConstants.CONFIRM)));
        if (!mShown) {
            mShown = true;
            turn(logo);
        }
    }

    private static ViewPropertyAnimator turn(View logo) {
        logo.setRotation(START_ROTATION);
        return logo.animate()
                .rotation(0f)
                .setDuration(TURN_MS)
                .setInterpolator(new OvershootInterpolator(OVERSHOOT));
    }
}
