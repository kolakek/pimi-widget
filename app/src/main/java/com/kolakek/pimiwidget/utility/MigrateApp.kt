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

package com.kolakek.pimiwidget.utility

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import com.kolakek.pimiwidget.data.AuxDisplayPref
import com.kolakek.pimiwidget.data.DataRepository
import com.kolakek.pimiwidget.data.WidgetIconColorPref
import com.kolakek.pimiwidget.data.SettingsRepository
import com.kolakek.pimiwidget.data.TempUnitPref
import com.kolakek.pimiwidget.data.TextColorPref
import com.kolakek.pimiwidget.data.WidgetStylePref
import com.kolakek.pimiwidget.widget.PimiWidget
import com.kolakek.pimiwidget.widget.WidgetUpdater
import com.kolakek.pimiwidget.worker.UpdateAction
import com.kolakek.pimiwidget.worker.WorkManagerHelper

object MigrateApp {

    fun migrate(context: Context) {
        val previousVersionCode = DataRepository.loadVersionCode(context)

        if (previousVersionCode < 22) {
            setWidgetSetting(context) { id ->
                SettingsRepository.setTempUnitPref(context, TempUnitPref.AUTO)
                SettingsRepository.setTextColorPref(context, id, TextColorPref.AUTO)
                SettingsRepository.setWidgetIconColorPref(context, id, WidgetIconColorPref.AUTO)
                SettingsRepository.setWidgetStylePref(context, id, WidgetStylePref.CLASSIC)
                SettingsRepository.setAuxDisplayPref(context, id, AuxDisplayPref.NOTHING)
            }
        }
        if (previousVersionCode < 23) {
            val widgetStyleSolid = WidgetStylePref.SOLID
            val auxDisplayPlace = AuxDisplayPref.PLACE_CONDITION
            val auxDisplayNothing = AuxDisplayPref.NOTHING

            setWidgetSetting(context) { id ->
                if (SettingsRepository.getWidgetStylePref(context, id) == widgetStyleSolid) {
                    SettingsRepository.setAuxDisplayPref(context, id, auxDisplayPlace)
                } else {
                    SettingsRepository.setAuxDisplayPref(context, id, auxDisplayNothing)
                }
            }
        }
        if (previousVersionCode < 26) {
            setWidgetSetting(context) { id ->
                SettingsRepository.setWidgetConfigured(context, id, true)
                SettingsRepository.setAuxDisplayPref(context, id, AuxDisplayPref.AUTO)
            }
        }
        if (previousVersionCode < 27) {
            SettingsRepository.migrateSettings(context)
        }
        DataRepository.storeVersionCode(context)

        WidgetUpdater.updateWidgets(context)

        WorkManagerHelper.enqueueOneTimeWork(
            context,
            UpdateAction.REFRESH_THEN_FETCH,
            ExistingWorkPolicy.REPLACE
        )
        WorkManagerHelper.enqueuePeriodicWork(
            context,
            workPolicy = ExistingPeriodicWorkPolicy.UPDATE
        )
    }

    private fun setWidgetSetting(
        context: Context,
        updateSetting: (Int) -> Unit
    ) {
        for (appWidgetId in PimiWidget.widgetIds(context)) {
            updateSetting(appWidgetId)
        }
    }
}
