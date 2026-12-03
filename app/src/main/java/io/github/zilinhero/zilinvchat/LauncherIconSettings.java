package io.github.zilinhero.zilinvchat;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/** Launcher-only component state, stored by Android separately for each user. */
final class LauncherIconSettings {
    private LauncherIconSettings() {}

    private static ComponentName alias(Context context) {
        return new ComponentName(context.getPackageName(), context.getPackageName() + ".LauncherAlias");
    }

    static boolean isHidden(Context context) {
        int state = context.getPackageManager().getComponentEnabledSetting(alias(context));
        return state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                || state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                || state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED;
    }

    static void setHidden(Context context, boolean hidden) {
        context.getPackageManager().setComponentEnabledSetting(alias(context),
                hidden ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                       : PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);
    }
}
