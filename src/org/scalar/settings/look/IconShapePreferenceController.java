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

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;

import androidx.core.graphics.PathParser;
import androidx.preference.Preference;

import com.android.settingslib.Utils;

import org.scalar.settings.widget.OptionsPreference;
import org.scalar.settings.widget.OptionsPreference.Option;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IconShapePreferenceController
        extends LauncherPreferenceController<IconShapePreferenceController.Shapes> {

    record Shapes(List<Option> options, Map<String, Path> paths, String value) {}

    private static final String COLUMN_KEY = "shape_key";
    private static final String COLUMN_TITLE = "shape_title";
    private static final String COLUMN_PATH = "path";
    private static final String COLUMN_SELECTED = "is_default";
    private static final float PATH_SIZE = 100f;

    private Map<String, Path> mPaths = Map.of();

    public IconShapePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    protected String getQueryPath() {
        return "shape_options";
    }

    @Override
    protected Shapes read(Cursor cursor) {
        final int key = cursor.getColumnIndexOrThrow(COLUMN_KEY);
        final int title = cursor.getColumnIndexOrThrow(COLUMN_TITLE);
        final int path = cursor.getColumnIndexOrThrow(COLUMN_PATH);
        final int selected = cursor.getColumnIndexOrThrow(COLUMN_SELECTED);
        final List<Option> options = new ArrayList<>();
        final Map<String, Path> paths = new HashMap<>();
        String value = null;
        while (cursor.moveToNext()) {
            final Path shape = PathParser.createPathFromPathData(cursor.getString(path));
            paths.put(cursor.getString(key), shape);
            options.add(new Option(cursor.getString(key), cursor.getString(title),
                    createShape(shape)));
            if (Boolean.parseBoolean(cursor.getString(selected))) {
                value = cursor.getString(key);
            }
        }
        return options.size() > 1 ? new Shapes(options, paths, value) : null;
    }

    @Override
    protected void show(Preference preference, Shapes shapes) {
        ((OptionsPreference) preference).setOptions(shapes.options(), shapes.value());
        mPaths = shapes.paths();
        mPreview.setIconShape(mPaths.get(shapes.value()));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        mPreview.setIconShape(mPaths.get((String) newValue));
        return super.onPreferenceChange(preference, newValue);
    }

    @Override
    protected String getUpdatePath() {
        return "shape";
    }

    @Override
    protected ContentValues getUpdateValues(Object newValue) {
        final ContentValues values = new ContentValues();
        values.put(COLUMN_KEY, (String) newValue);
        return values;
    }

    private Drawable createShape(Path path) {
        final ShapeDrawable shape = new ShapeDrawable(
                new PathShape(path, PATH_SIZE, PATH_SIZE));
        shape.setIntrinsicWidth((int) PATH_SIZE);
        shape.setIntrinsicHeight((int) PATH_SIZE);
        shape.getPaint().setColor(
                Utils.getColorAttrDefaultColor(mContext, android.R.attr.textColorPrimary));
        return shape;
    }
}
