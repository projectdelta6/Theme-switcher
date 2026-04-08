package com.github.projectdelta6.themeswitcher.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(
    name = "com.github.projectdelta6.themeswitcher.settings.AlsSettings",
    storages = [Storage("AlsThemeSwitcher.xml")]
)
class AlsSettings : PersistentStateComponent<AlsSettings.State> {

    data class State(
        var lightTheme: String = DEFAULT_LIGHT_THEME,
        var darkTheme: String = DEFAULT_DARK_THEME,
        var threshold: Int = DEFAULT_THRESHOLD,
        var hysteresis: Int = DEFAULT_HYSTERESIS,
        var pollIntervalSeconds: Int = DEFAULT_POLL_INTERVAL,
    )

    private var state = State()

    override fun getState(): State = state

    override fun loadState(state: State) {
        this.state = state
    }

    companion object {
        const val DEFAULT_LIGHT_THEME = "Islands Light"
        const val DEFAULT_DARK_THEME = "Islands Dark"
        const val DEFAULT_THRESHOLD = 50_000
        const val DEFAULT_HYSTERESIS = 20_000
        const val DEFAULT_POLL_INTERVAL = 30

        fun getInstance(): AlsSettings =
            ApplicationManager.getApplication().getService(AlsSettings::class.java)
    }
}
