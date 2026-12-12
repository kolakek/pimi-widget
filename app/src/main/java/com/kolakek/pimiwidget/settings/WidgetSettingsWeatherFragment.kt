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

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.TwoStatePreference
import androidx.work.ExistingPeriodicWorkPolicy
import com.kolakek.pimiwidget.R
import com.kolakek.pimiwidget.data.DataRepository
import com.kolakek.pimiwidget.data.KEY_WEATHER_APP_LIST
import com.kolakek.pimiwidget.data.KEY_WEATHER_SWITCH
import com.kolakek.pimiwidget.data.SettingsRepository
import com.kolakek.pimiwidget.utility.AppLookup
import com.kolakek.pimiwidget.data.WeatherApp
import com.kolakek.pimiwidget.ui.AppOption
import com.kolakek.pimiwidget.ui.LocationSearchActivity
import com.kolakek.pimiwidget.ui.showAppPickerSheet
import com.kolakek.pimiwidget.worker.WorkManagerHelper
import kotlinx.coroutines.launch

class WidgetSettingsWeatherFragment : CardPreferenceFragment() {
    override val titleRes = R.string.config_section_weather

    private val weatherHandler = WeatherSwitchHandler(this)

    private val locationField get() = findPreference<Preference>(KEY_FIELD_LOCATION_SOURCE)

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.sharedPreferencesName = SettingsRepository.widgetPrefsName(
            requireActivity().appWidgetId
        )
        setPreferencesFromResource(R.xml.pimi_widget_prefs_weather, rootKey)

        val context = requireContext()

        val weatherSwitch = findPreference<TwoStatePreference>(KEY_WEATHER_SWITCH)
        val weatherAppList = findPreference<Preference>(KEY_WEATHER_APP_LIST)
        val tempUnitField = findPreference<Preference>(KEY_FIELD_TEMP_UNIT)

        weatherSwitch?.setOnPreferenceChangeListener { _, newValue ->
            if (newValue == true) {
                WorkManagerHelper.enqueuePeriodicWork(
                    context,
                    workPolicy = ExistingPeriodicWorkPolicy.KEEP
                )
            }
            weatherHandler.weatherSwitchCallback(newValue == true)
        }
        tempUnitField?.setOnPreferenceClickListener {
            openSubScreen(WidgetSettingsTempFragment())
            true
        }
        weatherAppList?.setOnPreferenceClickListener {
            showWeatherAppPicker()
            true
        }
        locationField?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), LocationSearchActivity::class.java))
            true
        }
        updateWeatherLocationSummary()
        updateWeatherTempUnitSummary()
        updateWeatherAppSummary()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        weatherHandler.refreshSwitch(appWidgetId)
    }

    override fun onResume() {
        super.onResume()
        updateWeatherLocationSummary()
        updateWeatherTempUnitSummary()
        updateWeatherAppSummary()
        weatherHandler.refreshSwitch(appWidgetId)
    }

    private fun updateWeatherLocationSummary() {
        val context = requireContext()
        lifecycleScope.launch {
            locationField?.summary =
                if (SettingsRepository.usesDeviceLocation(context)) {
                    getString(R.string.config_weather_location_device)
                } else {
                    DataRepository.loadLocationData(context)?.place
                        ?: getString(R.string.config_weather_location_fixed)
                }
        }
    }

    private fun showWeatherAppPicker() {
        val context = requireContext()
        val packageManager = context.packageManager
        val choices = WeatherApp.entries
            .filter { it == WeatherApp.PIMI || AppLookup.isAppInstalled(context, it.packageName) }
            .map {
                val icon =
                    if (it == WeatherApp.PIMI) context.applicationInfo.loadIcon(packageManager) else packageManager.getApplicationIcon(
                        it.packageName
                    )
                AppOption(it.key, getString(it.labelRes), icon)
            }

        requireActivity().showAppPickerSheet(
            R.string.config_weather_app,
            choices,
            SettingsRepository.getWeatherApp(context, appWidgetId).key,
            R.string.config_weather_app_request,
            ISSUE_TRACKER_URL
        ) { key ->
            SettingsRepository.setWeatherApp(
                context,
                appWidgetId,
                WeatherApp.entries.first { it.key == key }
            )
            updateWeatherAppSummary()
        }
    }

    private fun updateWeatherAppSummary() {
        findPreference<Preference>(KEY_WEATHER_APP_LIST)?.summary = getString(
            R.string.config_weather_app_summary,
            getString(
                SettingsRepository.getWeatherApp(requireContext(), appWidgetId).labelRes
            )
        )
    }

    private fun updateWeatherTempUnitSummary() {
        findPreference<Preference>(KEY_FIELD_TEMP_UNIT)?.summary = getString(
            SettingsRepository.getTempUnitPref(requireContext()).labelRes
        )
    }
}
