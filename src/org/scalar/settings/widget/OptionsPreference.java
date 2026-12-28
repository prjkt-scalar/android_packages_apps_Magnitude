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
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.widget.GroupSectionDividerMixin;

import java.util.List;

/** Lets the user pick one of a few previews. */
public class OptionsPreference extends Preference implements GroupSectionDividerMixin {

    public record Option(String value, CharSequence label, Drawable preview, boolean wide) {

        public Option(String value, CharSequence label, Drawable preview) {
            this(value, label, preview, false);
        }

        public Option(String value, CharSequence label) {
            this(value, label, null);
        }
    }

    private final int mItemLayout;
    private List<Option> mOptions = List.of();
    private String mValue;

    public OptionsPreference(Context context, AttributeSet attrs) {
        this(context, attrs, R.layout.magnitude_option);
    }

    protected OptionsPreference(Context context, AttributeSet attrs, @LayoutRes int itemLayout) {
        super(context, attrs);
        mItemLayout = itemLayout;
        setLayoutResource(R.layout.magnitude_options);
        setSelectable(false);
    }

    public void setOptions(List<Option> options, String value) {
        mOptions = options;
        mValue = value;
        notifyChanged();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final ViewGroup row = (ViewGroup) holder.findViewById(R.id.options);
        final TextView selected = (TextView) holder.findViewById(R.id.selected_option);
        if (row instanceof OptionsLayout layout) {
            layout.setFirstWide(!mOptions.isEmpty() && mOptions.get(0).wide());
        }
        while (row.getChildCount() > mOptions.size()) {
            row.removeViewAt(row.getChildCount() - 1);
        }
        for (int i = 0; i < mOptions.size(); i++) {
            View item = row.getChildAt(i);
            if (item == null) {
                item = LayoutInflater.from(getContext())
                        .inflate(mItemLayout, row, false);
                row.addView(item);
            }
            final Option option = mOptions.get(i);
            final boolean isSelected = option.value().equals(mValue);
            bindOption(item, option);
            item.setSelected(isSelected);
            if (isSelected && selected != null) {
                selected.setText(option.label());
            }
            item.setOnClickListener(v -> {
                if (callChangeListener(option.value())) {
                    mValue = option.value();
                    notifyChanged();
                }
            });
        }
    }

    protected void bindOption(View item, Option option) {
        ((ImageView) item).setImageDrawable(option.preview());
        item.setContentDescription(option.label());
    }
}
