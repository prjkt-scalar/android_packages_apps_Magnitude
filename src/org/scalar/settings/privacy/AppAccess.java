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

package org.scalar.settings.privacy;

import android.app.AppOpsManager;
import android.app.AppOpsManager.HistoricalOp;
import android.app.AppOpsManager.HistoricalOps;
import android.app.AppOpsManager.HistoricalPackageOps;
import android.app.AppOpsManager.HistoricalUidOps;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;

import com.android.settings.R;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

class AppAccess {

    static final List<String> OPS = List.of(
            AppOpsManager.OPSTR_CAMERA,
            AppOpsManager.OPSTR_RECORD_AUDIO,
            AppOpsManager.OPSTR_FINE_LOCATION,
            AppOpsManager.OPSTR_COARSE_LOCATION);
    static final int OP_FLAGS = AppOpsManager.OP_FLAGS_ALL_TRUSTED;

    final String packageName;
    CharSequence label;
    Drawable icon;
    long camera;
    long microphone;
    long location;

    private AppAccess(String packageName) {
        this.packageName = packageName;
    }

    long total() {
        return camera + microphone + location;
    }

    String getSummary(Context context) {
        final List<String> parts = new ArrayList<>();
        if (camera > 0) {
            parts.add(context.getString(R.string.magnitude_access_camera, camera));
        }
        if (microphone > 0) {
            parts.add(context.getString(R.string.magnitude_access_microphone, microphone));
        }
        if (location > 0) {
            parts.add(context.getString(R.string.magnitude_access_location, location));
        }
        return String.join(" · ", parts);
    }

    static List<AppAccess> from(Context context, HistoricalOps history) {
        final List<AppAccess> apps = new ArrayList<>();
        if (history == null) {
            return apps;
        }
        final PackageManager pm = context.getPackageManager();
        for (int i = 0; i < history.getUidCount(); i++) {
            final HistoricalUidOps uidOps = history.getUidOpsAt(i);
            if (UserHandle.getUserId(uidOps.getUid()) != UserHandle.myUserId()) {
                continue;
            }
            for (int j = 0; j < uidOps.getPackageCount(); j++) {
                final AppAccess app = from(pm, uidOps.getPackageOpsAt(j));
                if (app != null) {
                    apps.add(app);
                }
            }
        }
        apps.sort(Comparator.comparingLong(AppAccess::total).reversed());
        return apps;
    }

    private static AppAccess from(PackageManager pm, HistoricalPackageOps ops) {
        final AppAccess app = new AppAccess(ops.getPackageName());
        for (int i = 0; i < ops.getOpCount(); i++) {
            final HistoricalOp op = ops.getOpAt(i);
            final long count = op.getForegroundAccessCount(OP_FLAGS)
                    + op.getBackgroundAccessCount(OP_FLAGS);
            switch (op.getOpName()) {
                case AppOpsManager.OPSTR_CAMERA -> app.camera += count;
                case AppOpsManager.OPSTR_RECORD_AUDIO -> app.microphone += count;
                case AppOpsManager.OPSTR_FINE_LOCATION,
                        AppOpsManager.OPSTR_COARSE_LOCATION -> app.location += count;
            }
        }
        if (app.total() == 0) {
            return null;
        }
        try {
            final ApplicationInfo info = pm.getApplicationInfo(app.packageName, 0);
            // System services without a launcher icon only add noise here.
            if (info.isSystemApp() && pm.getLaunchIntentForPackage(app.packageName) == null) {
                return null;
            }
            app.label = info.loadLabel(pm);
            app.icon = info.loadIcon(pm);
            return app;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }
}
