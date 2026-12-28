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

package org.scalar.settings.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import com.android.settings.R;

/** Lets the user pick one of a few words that share the width. */
public class ChoicePreference extends OptionsPreference {

    public ChoicePreference(Context context, AttributeSet attrs) {
        super(context, attrs, R.layout.magnitude_choice);
        setLayoutResource(R.layout.magnitude_choices);
    }

    @Override
    protected void bindOption(View item, Option option) {
        ((TextView) item).setText(option.label());
    }
}
