package io.autocomplete.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBUI
import io.autocomplete.i18n.message
import io.autocomplete.log.LogEntry
import io.autocomplete.plugin.AutoCompleteAppService
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.Font
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.ScrollPaneConstants

/** Plain Swing log viewer tool window (no JCEF). */
class LogsToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(
        project: Project,
        toolWindow: ToolWindow,
    ) {
        val panel = LogsPanel()
        val content =
            com.intellij.ui.content.ContentFactory.getInstance().createContent(panel, "", false)
        content.setDisposer(panel)
        toolWindow.contentManager.addContent(content)
    }

    companion object {
        const val TOOL_WINDOW_ID = "Auto Complete Logs"
    }
}

private class LogsPanel : JPanel(BorderLayout()), Disposable {
    private val app = AutoCompleteAppService.getInstance()
    private val textArea =
        JBTextArea().apply {
            isEditable = false
            lineWrap = false
            font = Font(Font.MONOSPACED, Font.PLAIN, font.size)
            border = JBUI.Borders.empty(6)
        }

    private val logListener: (LogEntry) -> Unit = { entry ->
        ApplicationManager.getApplication().invokeLater({
            appendEntry(entry)
        }, ModalityState.any())
    }

    init {
        val toolbar =
            JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply {
                add(
                    JButton(message("logs.action.clear")).apply {
                        addActionListener {
                            app.logs.clear()
                            textArea.text = ""
                        }
                    },
                )
                add(
                    JButton(message("logs.action.copy")).apply {
                        addActionListener {
                            CopyPasteManager.copyTextToClipboard(textArea.text)
                        }
                    },
                )
            }
        val scroll =
            JBScrollPane(
                textArea,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED,
            )
        add(toolbar, BorderLayout.NORTH)
        add(scroll, BorderLayout.CENTER)

        app.logs.snapshot().forEach { appendEntry(it) }
        app.logs.addListener(logListener)
    }

    private fun appendEntry(entry: LogEntry) {
        val line = entry.summary()
        if (textArea.text.isNotEmpty()) textArea.append("\n")
        textArea.append(line)
        textArea.caretPosition = textArea.document.length
    }

    override fun dispose() {
        app.logs.removeListener(logListener)
    }
}
