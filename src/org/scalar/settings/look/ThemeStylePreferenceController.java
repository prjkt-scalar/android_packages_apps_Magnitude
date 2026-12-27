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

import android.content.Context;

import androidx.annotation.StringRes;

import com.android.settings.R;

import com.google.ux.material.libmonet.dynamiccolor.DynamicScheme;
import com.google.ux.material.libmonet.hct.Hct;
import com.google.ux.material.libmonet.scheme.SchemeExpressive;
import com.google.ux.material.libmonet.scheme.SchemeFruitSalad;
import com.google.ux.material.libmonet.scheme.SchemeMonochrome;
import com.google.ux.material.libmonet.scheme.SchemeNeutral;
import com.google.ux.material.libmonet.scheme.SchemeRainbow;
import com.google.ux.material.libmonet.scheme.SchemeTonalSpot;
import com.google.ux.material.libmonet.scheme.SchemeVibrant;

import org.json.JSONException;
import org.json.JSONObject;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.ArrayList;
import java.util.List;

public class ThemeStylePreferenceController extends ThemePreferenceController {

    private static final String KEY_STYLE = "android.theme.customization.theme_style";

    private enum Style {
        TONAL_SPOT(R.string.magnitude_style_tonal, SchemeTonalSpot::new),
        MONOCHROMATIC(R.string.magnitude_style_mono, SchemeMonochrome::new),
        SPRITZ(R.string.magnitude_style_soft, SchemeNeutral::new),
        VIBRANT(R.string.magnitude_style_vibrant, SchemeVibrant::new),
        EXPRESSIVE(R.string.magnitude_style_expressive, SchemeExpressive::new),
        RAINBOW(R.string.magnitude_style_rainbow, SchemeRainbow::new),
        FRUIT_SALAD(R.string.magnitude_style_fruit, SchemeFruitSalad::new);

        private final int mLabel;
        private final SchemeFactory mFactory;

        Style(@StringRes int label, SchemeFactory factory) {
            mLabel = label;
            mFactory = factory;
        }
    }

    private interface SchemeFactory {
        DynamicScheme create(Hct seed, boolean isDark, double contrast);
    }

    public ThemeStylePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    protected List<Option> getOptions(JSONObject theme) {
        final Hct seed = Hct.fromInt(getSeedColor(theme));
        final boolean isDark = mContext.getResources().getConfiguration().isNightModeActive();
        final List<Option> options = new ArrayList<>();
        for (Style style : Style.values()) {
            final DynamicScheme scheme = style.mFactory.create(seed, isDark, 0);
            options.add(new Option(style.name(), mContext.getString(style.mLabel),
                    new ThemeStyleDrawable(scheme.getPrimary(), scheme.getSecondary(),
                            scheme.getTertiary())));
        }
        return options;
    }

    @Override
    protected String getValue(JSONObject theme) {
        return theme.optString(KEY_STYLE, Style.TONAL_SPOT.name());
    }

    @Override
    protected void putValue(JSONObject theme, String value) throws JSONException {
        theme.put(KEY_STYLE, value);
    }
}
