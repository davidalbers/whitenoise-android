package dalbers.com.noise.widget

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import dalbers.com.noise.shared.defaultSharedPreferences

private const val PREF_WIDGET_PREVIEW_VERSION = "widget_preview_version"

/** The system rate limits publishing previews, so this only runs once per app version. */
suspend fun publishWidgetPreviewIfNeeded(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val preferences = context.defaultSharedPreferences()
    val version =
        PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
    if (preferences.getLong(PREF_WIDGET_PREVIEW_VERSION, -1L) == version) return
    val result = GlanceAppWidgetManager(context).setWidgetPreviews(NoiseWidgetReceiver::class)
    if (result == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
        preferences.edit { putLong(PREF_WIDGET_PREVIEW_VERSION, version) }
    }
}
