/*
 * This file is part of Pimi Widget.
 *
 * Pimi Widget is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.kolakek.pimiwidget.data

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.core.content.edit
import androidx.core.text.util.LocalePreferences
import androidx.preference.PreferenceManager
import com.kolakek.pimiwidget.location.LocationSource
import com.kolakek.pimiwidget.ui.AppSettings
import com.kolakek.pimiwidget.utility.AppLookup
import com.kolakek.pimiwidget.widget.PimiWidget
import com.kolakek.pimiwidget.widget.WidgetIntent
import com.kolakek.pimiwidget.widget.WidgetSettings

object SettingsRepository {

    fun loadAppSettings(context: Context): AppSettings {
        val iconStylePref = getAppIconStylePref(context)
        val tempUnitPref = getTempUnitPref(context)
        val rainUnitPref = getRainUnitPref(context)
        val snowUnitPref = getSnowUnitPref(context)
        val windUnitPref = getWindUnitPref(context)
        val pressureUnitPref = getPressureUnitPref(context)

        val iconStyle = when (iconStylePref) {
            AppIconStylePref.TWINKLE_SHADOW -> IconStyle.TWINKLE_SHADOW
            AppIconStylePref.FLAT_SKETCH -> IconStyle.FLAT_SKETCH
        }
        val iconColor = if (context.isNightMode()) IconColor.LIGHT else IconColor.DARK

        return AppSettings(
            iconStyle = iconStyle,
            iconColor = iconColor,
            tempUnit = tempUnitFromPref(tempUnitPref),
            windUnit = windUnitFromPref(windUnitPref),
            pressureUnit = pressureUnitFromPref(pressureUnitPref),
            rainUnit = rainUnitFromPref(rainUnitPref),
            snowUnit = snowUnitFromPref(snowUnitPref),
            showWeather = isWeatherActive(context),
            usesDeviceLocation = usesDeviceLocation(context)
        )
    }

    fun loadWidgetSettings(context: Context, appWidgetId: Int): WidgetSettings {
        val widgetColorPref = getWidgetColorPref(context, appWidgetId)
        val textColorPref = getTextColorPref(context, appWidgetId)
        val iconColorPref = getWidgetIconColorPref(context, appWidgetId)
        val iconStylePref = getWidgetIconStylePref(context, appWidgetId)
        val widgetStylePref = getWidgetStylePref(context, appWidgetId)
        val widgetThemePref = getWidgetThemePref(context, appWidgetId)
        val auxDisplayPref = getAuxDisplayPref(context, appWidgetId)
        val weatherApp = getWeatherApp(context, appWidgetId)
        val tempUnitPref = getTempUnitPref(context)

        val widgetColor = when (widgetColorPref) {
            WidgetColorPref.DYNAMIC -> when (widgetThemePref) {
                WidgetThemePref.AUTO -> WidgetColor.DYNAMIC
                WidgetThemePref.DARK -> WidgetColor.DYNAMIC_DARK
                WidgetThemePref.LIGHT -> WidgetColor.DYNAMIC_LIGHT
            }
            WidgetColorPref.NEUTRAL -> when (widgetThemePref) {
                WidgetThemePref.AUTO -> WidgetColor.NEUTRAL
                WidgetThemePref.DARK -> WidgetColor.NEUTRAL_DARK
                WidgetThemePref.LIGHT -> WidgetColor.NEUTRAL_LIGHT
            }
        }
        val textColor = when (textColorPref) {
            TextColorPref.AUTO -> when (widgetStylePref) {
                WidgetStylePref.CLASSIC,
                WidgetStylePref.MODERN
                    -> textColorForWallpaper(context)
                WidgetStylePref.SOLID -> TextColor.DYNAMIC
            }
            TextColorPref.DARK -> TextColor.DARK
            TextColorPref.LIGHT -> TextColor.LIGHT
        }
        val iconColor = when (iconColorPref) {
            WidgetIconColorPref.LIGHT -> IconColor.LIGHT
            WidgetIconColorPref.DARK -> IconColor.DARK
            WidgetIconColorPref.AUTO -> when (widgetStylePref) {
                WidgetStylePref.SOLID -> IconColor.LIGHT
                else -> if (textColor == TextColor.DARK) IconColor.DARK else IconColor.LIGHT
            }
        }
        val needsShadowStyle =
            (textColor == TextColor.LIGHT) && (iconStylePref == WidgetIconStylePref.TWINKLE_SHADOW)

        val widgetStyle = when (widgetStylePref) {
            WidgetStylePref.SOLID -> WidgetStyle.SOLID
            WidgetStylePref.CLASSIC ->
                if (needsShadowStyle) WidgetStyle.CLASSIC_SHADOW else WidgetStyle.CLASSIC
            WidgetStylePref.MODERN ->
                if (needsShadowStyle) WidgetStyle.MODERN_SHADOW else WidgetStyle.MODERN
        }
        val iconStyle = when (iconStylePref) {
            WidgetIconStylePref.TWINKLE_SHADOW -> IconStyle.TWINKLE_SHADOW
            WidgetIconStylePref.FLAT_SKETCH -> IconStyle.FLAT_SKETCH
        }
        val auxDisplay = when (auxDisplayPref) {
            AuxDisplayPref.AUTO -> when (widgetStylePref) {
                WidgetStylePref.SOLID -> AuxDisplay.PLACE_CONDITION
                WidgetStylePref.CLASSIC ->
                    if (usesFixedLocation(context)) AuxDisplay.PLACE
                    else AuxDisplay.NOTHING

                WidgetStylePref.MODERN ->
                    if (usesFixedLocation(context)) AuxDisplay.PLACE_CONDITION
                    else AuxDisplay.NOTHING
            }
            AuxDisplayPref.NOTHING -> AuxDisplay.NOTHING
            AuxDisplayPref.PLACE_CONDITION -> AuxDisplay.PLACE_CONDITION
            AuxDisplayPref.UPDATE_TIME -> AuxDisplay.UPDATE_TIME
        }
        return WidgetSettings(
            showAlarms = isAlarmEnabled(context, appWidgetId),
            showWeather = isWeatherEnabled(context, appWidgetId),
            showBirthday = isBirthdayEnabled(context, appWidgetId),
            showDailyForecast = isDailyForecastEnabled(context, appWidgetId),
            showWeatherWarning = isWeatherWarningEnabled(context, appWidgetId),
            showPermanentAlarm = isPermanentAlarmIconEnabled(context, appWidgetId),
            showTempUnit = isTempUnitDisplayEnabled(context, appWidgetId),
            backgroundAlpha = getWidgetAlpha(context, appWidgetId),
            calendarApp = getCalendarApp(context, appWidgetId),
            tempUnit = tempUnitFromPref(tempUnitPref),
            iconStyle = iconStyle,
            widgetStyle = widgetStyle,
            iconColor = iconColor,
            textColor = textColor,
            widgetColor = widgetColor,
            auxDisplay = auxDisplay,
            weatherApp = weatherApp
        )
    }

    fun widgetPrefsName(appWidgetId: Int) = "${WIDGET_PREFS_NAME}_$appWidgetId"

    fun deleteWidgetSettings(context: Context, appWidgetId: Int) =
        context.deleteSharedPreferences(widgetPrefsName(appWidgetId))

    fun clearGlobalSettings(context: Context) = globalPrefs(context).edit { clear() }

    fun isWidgetConfigured(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_WIDGET_CONFIGURED, false)

    fun setWidgetConfigured(context: Context, appWidgetId: Int, value: Boolean) =
        prefs(context, appWidgetId).edit { putBoolean(KEY_WIDGET_CONFIGURED, value) }

    fun isWeatherEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_WEATHER_SWITCH, false)

    fun setWeatherEnabled(context: Context, appWidgetId: Int, value: Boolean) =
        prefs(context, appWidgetId).edit { putBoolean(KEY_WEATHER_SWITCH, value) }

    fun isBirthdayEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_BIRTHDAY_SWITCH, false)

    fun setBirthdayEnabled(context: Context, appWidgetId: Int, value: Boolean) =
        prefs(context, appWidgetId).edit { putBoolean(KEY_BIRTHDAY_SWITCH, value) }

    private fun isAlarmEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_ALARM_SWITCH, false)

    private fun isDailyForecastEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_DAILY_FORECAST, true)

    private fun isWeatherWarningEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_WEATHER_WARNING, true)

    private fun isPermanentAlarmIconEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_PERMANENT_ALARM, false)

    private fun isTempUnitDisplayEnabled(context: Context, appWidgetId: Int): Boolean =
        prefs(context, appWidgetId).getBoolean(KEY_SHOW_TEMP_UNIT, true)

    private fun getWidgetAlpha(context: Context, appWidgetId: Int): Int {
        val transparency = prefs(context, appWidgetId).getInt(KEY_WIDGET_TRANSPARENCY, 0)
        return (100 - transparency) * 255 / 100
    }

    fun getCalendarApp(context: Context, appWidgetId: Int): String? {
        val installed = WidgetIntent
            .categoryApps(context, Intent.CATEGORY_APP_CALENDAR)
            .map { it.packageName }
        val selected = prefs(context, appWidgetId).getString(KEY_CALENDAR_APP, null)
        val systemDefault = context.packageManager
            .resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                PackageManager.MATCH_DEFAULT_ONLY
            )
            ?.activityInfo?.packageName
        return selected?.takeIf { it in installed }
            ?: systemDefault?.takeIf { it in installed }
            ?: installed.firstOrNull()
    }

    fun setCalendarApp(context: Context, appWidgetId: Int, packageName: String) =
        prefs(context, appWidgetId).edit { putString(KEY_CALENDAR_APP, packageName) }

    fun getWeatherApp(context: Context, appWidgetId: Int): WeatherApp =
        WeatherApp.fromPrefs(prefs(context, appWidgetId)).takeIf {
            it == WeatherApp.PIMI || AppLookup.isAppInstalled(context, it.packageName)
        } ?: WeatherApp.PIMI

    fun setWeatherApp(context: Context, appWidgetId: Int, pref: WeatherApp) =
        pref.save(prefs(context, appWidgetId))

    fun getWidgetColorPref(context: Context, appWidgetId: Int): WidgetColorPref =
        WidgetColorPref.fromPrefs(prefs(context, appWidgetId))

    fun setWidgetColorPref(context: Context, appWidgetId: Int, pref: WidgetColorPref) =
        pref.save(prefs(context, appWidgetId))

    fun getTextColorPref(context: Context, appWidgetId: Int): TextColorPref =
        TextColorPref.fromPrefs(prefs(context, appWidgetId))

    fun setTextColorPref(context: Context, appWidgetId: Int, pref: TextColorPref) =
        pref.save(prefs(context, appWidgetId))

    fun getWidgetIconStylePref(context: Context, appWidgetId: Int): WidgetIconStylePref =
        WidgetIconStylePref.fromPrefs(prefs(context, appWidgetId))

    fun setWidgetIconStylePref(context: Context, appWidgetId: Int, pref: WidgetIconStylePref) =
        pref.save(prefs(context, appWidgetId))

    fun getWidgetIconColorPref(context: Context, appWidgetId: Int): WidgetIconColorPref =
        WidgetIconColorPref.fromPrefs(prefs(context, appWidgetId))

    fun setWidgetIconColorPref(context: Context, appWidgetId: Int, pref: WidgetIconColorPref) =
        pref.save(prefs(context, appWidgetId))

    fun getWidgetStylePref(context: Context, appWidgetId: Int): WidgetStylePref =
        WidgetStylePref.fromPrefs(prefs(context, appWidgetId))

    fun setWidgetStylePref(context: Context, appWidgetId: Int, pref: WidgetStylePref) =
        pref.save(prefs(context, appWidgetId))

    fun getWidgetThemePref(context: Context, appWidgetId: Int): WidgetThemePref =
        WidgetThemePref.fromPrefs(prefs(context, appWidgetId))

    private fun getAuxDisplayPref(context: Context, appWidgetId: Int): AuxDisplayPref =
        AuxDisplayPref.fromPrefs(prefs(context, appWidgetId))

    fun setAuxDisplayPref(context: Context, appWidgetId: Int, pref: AuxDisplayPref) =
        pref.save(prefs(context, appWidgetId))

    fun isWeatherActive(context: Context): Boolean =
        PimiWidget.widgetIds(context).any { isWeatherEnabled(context, it) }

    fun deactivateWeather(context: Context) =
        PimiWidget.widgetIds(context).forEach { setWeatherEnabled(context, it, false) }

    fun isBirthdayActive(context: Context): Boolean =
        PimiWidget.widgetIds(context).any { isBirthdayEnabled(context, it) }

    fun deactivateBirthday(context: Context) =
        PimiWidget.widgetIds(context).forEach { setBirthdayEnabled(context, it, false) }

    fun usesDeviceLocation(context: Context) =
        getLocationSourcePref(context) == LocationSourcePref.DEVICE

    fun usesFixedLocation(context: Context) =
        getLocationSourcePref(context) == LocationSourcePref.FIXED

    fun getLocationSource(context: Context): LocationSource =
        when (getLocationSourcePref(context)) {
            LocationSourcePref.DEVICE -> LocationSource.DEVICE
            LocationSourcePref.FIXED -> LocationSource.FIXED
        }

    fun getLocationSourcePref(context: Context): LocationSourcePref =
        LocationSourcePref.fromPrefs(globalPrefs(context))

    fun setLocationSourcePref(context: Context, pref: LocationSourcePref) =
        pref.save(globalPrefs(context))

    fun getTempUnitPref(context: Context): TempUnitPref =
        TempUnitPref.fromPrefs(globalPrefs(context))

    fun setTempUnitPref(context: Context, pref: TempUnitPref) =
        pref.save(globalPrefs(context))

    private fun getRainUnitPref(context: Context): RainUnitPref =
        RainUnitPref.fromPrefs(globalPrefs(context))

    private fun getSnowUnitPref(context: Context): SnowUnitPref =
        SnowUnitPref.fromPrefs(globalPrefs(context))

    private fun getPressureUnitPref(context: Context): PressureUnitPref =
        PressureUnitPref.fromPrefs(globalPrefs(context))

    private fun getWindUnitPref(context: Context): WindUnitPref =
        WindUnitPref.fromPrefs(globalPrefs(context))

    private fun getAppIconStylePref(context: Context): AppIconStylePref =
        AppIconStylePref.fromPrefs(globalPrefs(context))

    private fun textColorForWallpaper(context: Context): TextColor {
        val needsLightText = WallpaperManager
            .getInstance(context)
            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?.colorHints
            ?.let { it and WallpaperColors.HINT_SUPPORTS_DARK_TEXT == 0 } ?: true
        return if (needsLightText) TextColor.LIGHT else TextColor.DARK
    }

    private fun tempUnitFromPref(tempUnitPref: TempUnitPref): TempUnit {
        return when (tempUnitPref) {
            TempUnitPref.AUTO -> {
                if (LocalePreferences.getTemperatureUnit()
                    == LocalePreferences.TemperatureUnit.CELSIUS
                ) {
                    TempUnit.CELSIUS
                } else {
                    TempUnit.FAHRENHEIT
                }
            }

            TempUnitPref.CELSIUS -> TempUnit.CELSIUS
            TempUnitPref.FAHRENHEIT -> TempUnit.FAHRENHEIT
        }
    }

    private fun windUnitFromPref(windUnitPref: WindUnitPref): WindUnit {
        return when (windUnitPref) {
            WindUnitPref.AUTO -> {
                when (UnitSystem.fromLocale()) {
                    UnitSystem.US, UnitSystem.UK -> WindUnit.MPH
                    UnitSystem.METRIC -> WindUnit.KMH
                }
            }

            WindUnitPref.KMH -> WindUnit.KMH
            WindUnitPref.MPH -> WindUnit.MPH
            WindUnitPref.MS -> WindUnit.MS
            WindUnitPref.KNOT -> WindUnit.KNOT
        }
    }

    private fun pressureUnitFromPref(pressureUnitPref: PressureUnitPref): PressureUnit {
        return when (pressureUnitPref) {
            PressureUnitPref.AUTO -> {
                when (UnitSystem.fromLocale()) {
                    UnitSystem.US -> PressureUnit.INHG
                    UnitSystem.UK -> PressureUnit.MB
                    UnitSystem.METRIC -> PressureUnit.HPA
                }
            }

            PressureUnitPref.HPA -> PressureUnit.HPA
            PressureUnitPref.MB -> PressureUnit.MB
            PressureUnitPref.INHG -> PressureUnit.INHG
            PressureUnitPref.MMHG -> PressureUnit.MMHG
        }
    }

    private fun rainUnitFromPref(rainUnitPref: RainUnitPref): RainUnit {
        return when (rainUnitPref) {
            RainUnitPref.AUTO -> {
                when (UnitSystem.fromLocale()) {
                    UnitSystem.US -> RainUnit.INCH
                    UnitSystem.UK -> RainUnit.MM
                    UnitSystem.METRIC -> RainUnit.MM
                }
            }

            RainUnitPref.MM -> RainUnit.MM
            RainUnitPref.INCH -> RainUnit.INCH
        }
    }

    private fun snowUnitFromPref(snowUnitPref: SnowUnitPref): SnowUnit {
        return when (snowUnitPref) {
            SnowUnitPref.AUTO -> {
                when (UnitSystem.fromLocale()) {
                    UnitSystem.US -> SnowUnit.INCH
                    UnitSystem.UK -> SnowUnit.CM
                    UnitSystem.METRIC -> SnowUnit.CM
                }
            }

            SnowUnitPref.CM -> SnowUnit.CM
            SnowUnitPref.INCH -> SnowUnit.INCH
        }
    }

    private fun Context.isNightMode(): Boolean {
        val mode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun globalPrefs(context: Context) =
        PreferenceManager.getDefaultSharedPreferences(context)

    private fun prefs(context: Context, appWidgetId: Int) =
        context.getSharedPreferences(widgetPrefsName(appWidgetId), Context.MODE_PRIVATE)

    fun migrateSettings(context: Context) {
        val migratedKeys = setOf(
            KEY_WEATHER_SWITCH,
            KEY_BIRTHDAY_SWITCH,
            KEY_ALARM_SWITCH,
            KEY_DAILY_FORECAST,
            KEY_WEATHER_WARNING,
            KEY_PERMANENT_ALARM,
            KEY_SHOW_TEMP_UNIT,
            KEY_WIDGET_TRANSPARENCY,
            KEY_CALENDAR_APP,
            KEY_WIDGET_COLOR_LIST,
            KEY_TEXT_COLOR_LIST,
            KEY_ICON_STYLE_LIST,
            KEY_ICON_COLOR_LIST,
            KEY_WIDGET_STYLE_LIST,
            KEY_WIDGET_THEME_LIST,
            KEY_AUX_DISPLAY_LIST
        )
        val global = globalPrefs(context)
        val widgetEntries = global.all.filterKeys { it in migratedKeys }

        PimiWidget.widgetIds(context).forEach { appWidgetId ->
            prefs(context, appWidgetId).edit {
                widgetEntries.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> putBoolean(key, value)
                        is Int -> putInt(key, value)
                        is Long -> putLong(key, value)
                        is Float -> putFloat(key, value)
                        is String -> putString(key, value)
                        is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                }
            }
        }
        global.edit { widgetEntries.keys.forEach { remove(it) } }
    }
}
