package com.github.projectdelta6.themeswitcher.startup

import com.github.projectdelta6.themeswitcher.services.AlsThemeService
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

class AlsStartupActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        AlsThemeService.getInstance().startPolling()
    }
}
