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

package com.kolakek.pimiwidget.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.kolakek.pimiwidget.R
import com.kolakek.pimiwidget.birthday.BirthdayData
import com.kolakek.pimiwidget.data.DataRepository
import com.kolakek.pimiwidget.data.SettingsRepository
import com.kolakek.pimiwidget.data.WidgetStyle
import com.kolakek.pimiwidget.weather.WeatherData
import kotlinx.coroutines.runBlocking

object WidgetUpdater {

    fun updateWidgets(context: Context) {
        val weatherData = if (SettingsRepository.isWeatherActive(context)) {
            runBlocking { DataRepository.loadWeatherData(context) }
        } else null

        val birthdayData = if (SettingsRepository.isBirthdayActive(context)) {
            runBlocking { DataRepository.loadBirthdayData(context) }
        } else null

        updateViews(context, partialUpdate = false) { views, settings, appWidgetId ->
            CoreUpdater.updateViews(context, views, appWidgetId, settings)
            AlarmUpdater.updateViews(context, views, settings)
            WeatherUpdater.updateViews(context, views, settings, weatherData)
            val birthdayStatus = BirthdayUpdater.updateViews(context, views, settings, birthdayData)
            VisibilityUpdater.updateEventViews(views, birthdayStatus)
        }
    }

    fun refreshWidgets(
        context: Context,
        weatherData: WeatherData?,
        birthdayData: BirthdayData?
    ): WeatherUpdateStatus {
        var lastWeatherStatus = WeatherUpdateStatus.NO_ACTION_NEEDED

        updateViews(context, partialUpdate = true) { views, settings, _ ->
            AlarmUpdater.updateViews(context, views, settings)
            lastWeatherStatus = WeatherUpdater.updateViews(context, views, settings, weatherData)
            val birthdayStatus = BirthdayUpdater.updateViews(context, views, settings, birthdayData)
            VisibilityUpdater.updateEventViews(views, birthdayStatus)
        }
        return lastWeatherStatus
    }

    fun refreshWeather(
        context: Context,
        weatherData: WeatherData?
    ) {
        updateViews(context, partialUpdate = true) { views, settings, _ ->
            WeatherUpdater.updateViews(context, views, settings, weatherData)
        }
    }

    fun refreshAlarms(context: Context) {
        updateViews(context, partialUpdate = true) { views, settings, _ ->
            AlarmUpdater.updateViews(context, views, settings)
        }
    }

    fun refreshBirthdays(context: Context) {
        val birthdayData = if (SettingsRepository.isBirthdayActive(context)) {
            runBlocking { DataRepository.loadBirthdayData(context) }
        } else null

        refreshBirthdays(context, birthdayData)
    }

    fun refreshBirthdays(
        context: Context,
        birthdayData: BirthdayData?
    ) {
        updateViews(context, partialUpdate = true) { views, settings, _ ->
            val birthdayStatus = BirthdayUpdater.updateViews(context, views, settings, birthdayData)
            VisibilityUpdater.updateEventViews(views, birthdayStatus)
        }
    }

    private fun getWidgetLayout(widgetStyle: WidgetStyle): Int {
        return when (widgetStyle) {
            WidgetStyle.SOLID -> R.layout.widget_solid
            WidgetStyle.CLASSIC -> R.layout.widget_classic
            WidgetStyle.CLASSIC_SHADOW -> R.layout.widget_classic_shadow
            WidgetStyle.MODERN -> R.layout.widget_modern
            WidgetStyle.MODERN_SHADOW -> R.layout.widget_modern_shadow
        }
    }

    private inline fun updateViews(
        context: Context,
        partialUpdate: Boolean,
        update: (RemoteViews, WidgetSettings, Int) -> Unit
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)

        for (appWidgetId in PimiWidget.widgetIds(context)) {
            val settings = SettingsRepository.loadWidgetSettings(context, appWidgetId)
            val views = RemoteViews(
                context.packageName,
                getWidgetLayout(settings.widgetStyle)
            )
            update(views, settings, appWidgetId)
            if (partialUpdate) appWidgetManager.partiallyUpdateAppWidget(appWidgetId, views)
            else appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
