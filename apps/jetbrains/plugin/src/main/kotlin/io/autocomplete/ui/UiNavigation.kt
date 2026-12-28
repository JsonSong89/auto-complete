package io.autocomplete.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager

/** Navigation helpers for actions, status bar menu and settings links. */
object AutoCompleteUi {
    const val CONFIGURABLE_ID = "io.autocomplete.settings"

    fun openSettings(project: Project?) {
        ApplicationManager.getApplication().invokeLater({
            if (project != null && project.isDisposed) return@invokeLater
            ShowSettingsUtil.getInstance().showSettingsDialog(
                project,
                { configurable ->
                    (configurable as? SearchableConfigurable)?.id == CONFIGURABLE_ID
                },
                null,
            )
        }, ModalityState.any())
    }

    fun openLogs(project: Project?) {
        if (project == null || project.isDisposed) return
        ApplicationManager.getApplication().invokeLater({
            if (project.isDisposed) return@invokeLater
            ToolWindowManager.getInstance(project)
                .getToolWindow(LogsToolWindowFactory.TOOL_WINDOW_ID)
                ?.show {}
        }, ModalityState.any())
    }

    fun openKeymap(project: Project?) {
        ApplicationManager.getApplication().invokeLater({
            if (project != null && project.isDisposed) return@invokeLater
            ShowSettingsUtil.getInstance().showSettingsDialog(
                project,
                { configurable ->
                    (configurable as? SearchableConfigurable)?.id == "preferences.keymap"
                },
                null,
            )
        }, ModalityState.any())
    }
}
