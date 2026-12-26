package com.dynamicisland.app

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.Lang
import com.dynamicisland.app.data.SettingsRepo
import com.dynamicisland.app.ui.SetTimerActivity
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class IslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsRepo.init(this)
        com.dynamicisland.app.data.ExtrasRepo.init(this)
        com.dynamicisland.app.service.StepRepo.start(this, IslandBus.scope)
        Lang.init(this)
        IslandBus.scope.launch {
            SettingsRepo.state.map { it.timerFromAssistant }.distinctUntilChanged().collect { on ->
                runCatching {
                    packageManager.setComponentEnabledSetting(
                        ComponentName(this@IslandApp, SetTimerActivity::class.java),
                        if (on) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }
}
