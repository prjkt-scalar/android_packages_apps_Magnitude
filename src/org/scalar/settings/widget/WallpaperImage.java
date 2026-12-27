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

import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

/** The home screen wallpaper cropped to a size, and how much to dim it below white text. */
public record WallpaperImage(Bitmap bitmap, float brightness) {

    private static final float MAX_LUMINANCE = 0.30f;

    /** Decodes the wallpaper, so call it in the background. */
    public static WallpaperImage load(Context context, int width, int height) {
        final WallpaperManager manager = context.getSystemService(WallpaperManager.class);
        final WallpaperInfo info = manager.getWallpaperInfo();
        final Drawable drawable = info != null
                ? info.loadThumbnail(context.getPackageManager()) : manager.getDrawable();
        if (drawable == null || drawable.getIntrinsicWidth() <= 0) {
            return null;
        }
        final Bitmap bitmap = crop(drawable, width, height);
        manager.forgetLoadedWallpaper();
        return new WallpaperImage(bitmap, Math.min(1f, MAX_LUMINANCE / getLuminance(bitmap)));
    }

    private static Bitmap crop(Drawable drawable, int width, int height) {
        final float scale = Math.max((float) width / drawable.getIntrinsicWidth(),
                (float) height / drawable.getIntrinsicHeight());
        final int scaledWidth = Math.round(drawable.getIntrinsicWidth() * scale);
        final int scaledHeight = Math.round(drawable.getIntrinsicHeight() * scale);
        final int left = (width - scaledWidth) / 2;
        final int top = (height - scaledHeight) / 2;
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        drawable.setBounds(left, top, left + scaledWidth, top + scaledHeight);
        drawable.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static float getLuminance(Bitmap bitmap) {
        final int size = 16;
        final Bitmap small = Bitmap.createScaledBitmap(bitmap, size, size, true);
        float sum = 0f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                final int color = small.getPixel(x, y);
                sum += (Color.red(color) + Color.green(color) + Color.blue(color)) / (3f * 255f);
            }
        }
        return Math.max(0.01f, sum / (size * size));
    }
}
