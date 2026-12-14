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

package com.kolakek.pimiwidget.settings

import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceCategory
import com.kolakek.pimiwidget.R
import com.kolakek.pimiwidget.data.DataRepository
import com.kolakek.pimiwidget.data.SettingsRepository
import com.kolakek.pimiwidget.data.TempUnitPref
import com.kolakek.pimiwidget.widget.WidgetUpdater
import kotlinx.coroutines.launch

class WidgetSettingsTempFragment : CardPreferenceFragment() {
    override val titleRes = R.string.config_temp_unit

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pimi_widget_prefs_temp, rootKey)

        val context = requireContext()

        val tempCategory = findPreference<PreferenceCategory>(KEY_CATEGORY_TEMP_UNIT)

        tempCategory?.addRadioGroup(
            options = TempUnitPref.entries,
            current = SettingsRepository.getTempUnitPref(context),
            keyOf = { it.key },
            labelOf = { it.labelRes }
        ) { tempUnit ->
            SettingsRepository.setTempUnitPref(context, tempUnit)
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                val appContext = context.applicationContext
                lifecycleScope.launch {
                    WidgetUpdater.refreshWeather(
                        appContext,
                        DataRepository.loadWeatherData(appContext)
                    )
                }
            }
        }
    }
}
