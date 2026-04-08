package com.github.projectdelta6.themeswitcher.settings

import com.intellij.ide.ui.LafManager
import com.intellij.openapi.options.Configurable
import com.intellij.ui.dsl.builder.bindIntText
import com.intellij.ui.dsl.builder.bindItem
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.builder.toNullableProperty
import javax.swing.JComponent

class AlsSettingsConfigurable : Configurable {

    private var lightTheme: String = ""
    private var darkTheme: String = ""
    private var threshold: Int = AlsSettings.DEFAULT_THRESHOLD
    private var hysteresis: Int = AlsSettings.DEFAULT_HYSTERESIS
    private var pollInterval: Int = AlsSettings.DEFAULT_POLL_INTERVAL

    override fun getDisplayName(): String = "ALS Theme Switcher"

    override fun createComponent(): JComponent {
        val settings = AlsSettings.getInstance().state
        lightTheme = settings.lightTheme
        darkTheme = settings.darkTheme
        threshold = settings.threshold
        hysteresis = settings.hysteresis
        pollInterval = settings.pollIntervalSeconds

        val themeNames = LafManager.getInstance().installedThemes
            .map { it.name }
            .sorted()
            .toList()

        return panel {
            group("Themes") {
                row("Light theme:") {
                    comboBox(themeNames)
                        .bindItem(::lightTheme.toNullableProperty())
                }
                row("Dark theme:") {
                    comboBox(themeNames)
                        .bindItem(::darkTheme.toNullableProperty())
                }
            }
            group("Sensor") {
                row("Threshold:") {
                    intTextField(range = IntRange(0, 10_000_000))
                        .bindIntText(::threshold)
                        .comment("Base light level for switching themes")
                }
                row("Hysteresis band:") {
                    intTextField(range = IntRange(0, 1_000_000))
                        .bindIntText(::hysteresis)
                        .comment("Dead zone around threshold to prevent flickering")
                }
                row("Poll interval (seconds):") {
                    intTextField(range = IntRange(5, 600))
                        .bindIntText(::pollInterval)
                }
            }
        }
    }

    override fun isModified(): Boolean {
        val settings = AlsSettings.getInstance().state
        return lightTheme != settings.lightTheme ||
                darkTheme != settings.darkTheme ||
                threshold != settings.threshold ||
                hysteresis != settings.hysteresis ||
                pollInterval != settings.pollIntervalSeconds
    }

    override fun apply() {
        val settings = AlsSettings.getInstance()
        settings.loadState(
            AlsSettings.State(
                lightTheme = lightTheme,
                darkTheme = darkTheme,
                threshold = threshold,
                hysteresis = hysteresis,
                pollIntervalSeconds = pollInterval,
            )
        )
    }

    override fun reset() {
        val settings = AlsSettings.getInstance().state
        lightTheme = settings.lightTheme
        darkTheme = settings.darkTheme
        threshold = settings.threshold
        hysteresis = settings.hysteresis
        pollInterval = settings.pollIntervalSeconds
    }
}
