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

import android.os.Bundle
import androidx.preference.ListPreference
import com.kolakek.pimiwidget.R
import com.kolakek.pimiwidget.data.AuxDisplayPref
import com.kolakek.pimiwidget.data.KEY_AUX_DISPLAY_LIST
import com.kolakek.pimiwidget.data.SettingsRepository

class WidgetSettingsPlusFragment : CardPreferenceFragment() {
    override val titleRes = R.string.config_section_settings_plus

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.sharedPreferencesName = SettingsRepository.widgetPrefsName(
            requireActivity().appWidgetId
        )
        setPreferencesFromResource(R.xml.pimi_widget_prefs_plus, rootKey)

        val auxDisplayList: ListPreference? = findPreference(KEY_AUX_DISPLAY_LIST)

        auxDisplayList?.setOptions(
            options = AuxDisplayPref.entries,
            default = AuxDisplayPref.DEFAULT,
            keyOf = { it.key },
            labelOf = { it.labelRes }
        )
    }
}
