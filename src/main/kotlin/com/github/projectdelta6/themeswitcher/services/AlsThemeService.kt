package com.github.projectdelta6.themeswitcher.services

import com.github.projectdelta6.themeswitcher.settings.AlsSettings
import com.intellij.ide.ui.LafManager
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Service(Service.Level.APP)
class AlsThemeService(private val scope: CoroutineScope) {

    private val log = logger<AlsThemeService>()
    private var binaryPath: File? = null
    private var polling = false

    fun startPolling() {
        if (polling) return
        polling = true

        binaryPath = extractBinary()
        if (binaryPath == null) {
            log.error("Failed to extract als-reader binary — ALS theme switching disabled")
            return
        }

        scope.launch {
            log.info("ALS theme polling started")
            while (polling) {
                val interval = AlsSettings.getInstance().state.pollIntervalSeconds
                try {
                    poll()
                } catch (e: Exception) {
                    log.warn("ALS poll failed", e)
                }
                delay(interval * 1000L)
            }
        }
    }

    fun stopPolling() {
        polling = false
    }

    private fun poll() {
        val binary = binaryPath ?: return
        val process = ProcessBuilder(binary.absolutePath)
            .redirectErrorStream(false)
            .start()

        val output = process.inputStream.bufferedReader().readText().trim()
        val exitCode = process.waitFor()

        if (exitCode != 0) {
            val error = process.errorStream.bufferedReader().readText().trim()
            log.warn("als-reader exited with code $exitCode: $error")
            return
        }

        val lux = output.toIntOrNull()
        if (lux == null) {
            log.warn("als-reader returned non-integer: $output")
            return
        }

        val settings = AlsSettings.getInstance().state
        val upperBound = settings.threshold + settings.hysteresis
        val lowerBound = settings.threshold - settings.hysteresis

        val currentLafName = LafManager.getInstance().currentUIThemeLookAndFeel?.name

        when {
            lux >= upperBound && currentLafName != settings.lightTheme -> {
                log.info("Ambient light $lux >= $upperBound — switching to light theme: ${settings.lightTheme}")
                switchTheme(settings.lightTheme)
            }
            lux <= lowerBound && currentLafName != settings.darkTheme -> {
                log.info("Ambient light $lux <= $lowerBound — switching to dark theme: ${settings.darkTheme}")
                switchTheme(settings.darkTheme)
            }
        }
    }

    private fun switchTheme(themeName: String) {
        ApplicationManager.getApplication().invokeLater {
            val lafManager = LafManager.getInstance()
            val targetLaf = lafManager.installedThemes.find { it.name == themeName }
            if (targetLaf != null) {
                lafManager.setCurrentUIThemeLookAndFeel(targetLaf)
                lafManager.updateUI()
            } else {
                log.warn("Theme '$themeName' not found in installed themes")
            }
        }
    }

    private fun extractBinary(): File? {
        val resourceStream = javaClass.classLoader.getResourceAsStream("natives/als-reader")
            ?: run {
                log.error("als-reader binary not found in plugin resources")
                return null
            }

        val tempDir = Files.createTempDirectory("als-theme-switcher").toFile()
        tempDir.deleteOnExit()
        val binary = File(tempDir, "als-reader")

        resourceStream.use { input ->
            Files.copy(input, binary.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }

        binary.setExecutable(true)
        binary.deleteOnExit()
        return binary
    }

    companion object {
        fun getInstance(): AlsThemeService =
            ApplicationManager.getApplication().getService(AlsThemeService::class.java)
    }
}
