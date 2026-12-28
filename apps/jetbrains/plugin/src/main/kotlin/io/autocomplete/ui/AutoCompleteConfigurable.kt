package io.autocomplete.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import io.autocomplete.client.HttpCompletionClient
import io.autocomplete.client.ProviderKind
import io.autocomplete.client.RequestStyle
import io.autocomplete.config.AutoCompleteSettingsService
import io.autocomplete.config.ProviderProfile
import io.autocomplete.i18n.message
import io.autocomplete.plugin.AutoCompleteAppService
import io.autocomplete.prompt.PromptTemplate
import io.autocomplete.util.SecretRedactor
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JSpinner
import javax.swing.JTabbedPane
import javax.swing.SpinnerNumberModel
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

/** Standard IntelliJ Settings page for Auto Complete (plain Swing, no JCEF). */
class AutoCompleteConfigurable : SearchableConfigurable {
    private var panel: AutoCompleteSettingsPanel? = null

    override fun getId(): String = AutoCompleteUi.CONFIGURABLE_ID

    override fun getDisplayName(): String = message("settings.displayName")

    override fun createComponent(): JComponent {
        val created = AutoCompleteSettingsPanel(AutoCompleteSettingsService.getInstance())
        panel = created
        return created
    }

    override fun isModified(): Boolean = panel?.isModified() ?: false

    override fun apply() {
        panel?.apply()
    }

    override fun reset() {
        panel?.reset()
    }

    override fun disposeUIResources() {
        panel?.dispose()
        panel = null
    }
}

private data class ProfileChoice(
    val id: String,
    var name: String,
) {
    override fun toString(): String = name
}

private data class PresetChoice(
    val label: String,
    val preset: String?,
) {
    override fun toString(): String = label
}

private class AutoCompleteSettingsPanel(
    private val service: AutoCompleteSettingsService,
) : JPanel(BorderLayout()) {
    private var initial: AutoCompleteSettingsService.State = service.snapshot().deepCopy()
    private var working: AutoCompleteSettingsService.State = initial.deepCopy()
    private var selectedProfileId: String =
        working.activeProfileId.ifBlank { working.profiles.firstOrNull()?.id.orEmpty() }
    private var loading = false
    private var pendingClearKey = false
    private val pendingKeys = mutableMapOf<String, String>()
    private val pendingClearIds = mutableSetOf<String>()

    // Profile controls
    private val profileCombo = JComboBox<ProfileChoice>()
    private val presetCombo =
        JComboBox(
            arrayOf(
                PresetChoice(message("settings.preset.blank"), null),
                PresetChoice("Ollama", "ollama"),
                PresetChoice("DeepSeek Beta FIM", "deepseek-beta"),
                PresetChoice("Mistral Codestral", "codestral"),
                PresetChoice("vLLM / LM Studio", "vllm"),
            ),
        )
    private val newProfileButton = JButton(message("settings.profile.new"))
    private val deleteProfileButton = JButton(message("settings.profile.delete"))
    private val nameField = JBTextField()
    private val baseUrlField = JBTextField()
    private val modelField = JBTextField()
    private val apiKeyField = JBPasswordField()
    private val clearKeyButton = JButton(message("settings.key.clear"))
    private val keyStatusLabel = JBLabel()
    private val templateCombo =
        JComboBox(PromptTemplate.values().map { it.name }.toTypedArray())
    private val maxTokensSpinner = intSpinner(128, 16, 1024, 8)
    private val temperatureSpinner = JSpinner(SpinnerNumberModel(0.0, 0.0, 2.0, 0.1))
    private val timeoutSpinner = intSpinner(3000, 500, 30_000, 500)
    private val settingsTimeoutSpinner = intSpinner(15_000, 1000, 120_000, 1000)
    private val streamCheck = JBCheckBox(message("settings.stream"))
    private val fimPathField = JBTextField()
    private val chatPathField = JBTextField()
    private val completionsPathField = JBTextField()
    private val responsesPathField = JBTextField()
    private val authHeaderField = JBTextField()
    private val extraHeadersArea = JBTextArea()
    private val extraBodyArea = JBTextArea()
    private val stopSequencesField = JBTextField()
    private val overrideBudgetCheck = JBCheckBox(message("settings.profile.overrideBudget"))
    private val profilePrefixSpinner = intSpinner(8000, 1, 1_000_000, 100)
    private val profileSuffixSpinner = intSpinner(2000, 1, 1_000_000, 100)
    private val testButton = JButton(message("settings.testConnection"))
    private val testStatusLabel = JBLabel()

    // Global controls
    private val enabledCheck = JBCheckBox(message("settings.enabled"))
    private val autoTriggerCheck = JBCheckBox(message("settings.autoTrigger"))
    private val showStatusBarCheck = JBCheckBox(message("settings.showStatusBar"))
    private val enableInCommentsCheck = JBCheckBox(message("settings.enableInComments"))
    private val enableInStringsCheck = JBCheckBox(message("settings.enableInStrings"))
    private val firstLineOnlyCheck = JBCheckBox(message("settings.firstLineOnly"))
    private val sendFilePathCheck = JBCheckBox(message("settings.sendFilePath"))
    private val respectGitignoreCheck = JBCheckBox(message("settings.respectGitignore"))
    private val disabledLanguagesField = JBTextField()
    private val ignoreGlobsArea = JBTextArea()
    private val debounceMinSpinner = intSpinner(150, 0, 60_000, 10)
    private val debounceInitialSpinner = intSpinner(300, 0, 60_000, 10)
    private val debounceMaxSpinner = intSpinner(1000, 0, 60_000, 10)
    private val maxPrefixSpinner = intSpinner(8000, 1, 1_000_000, 100)
    private val maxSuffixSpinner = intSpinner(2000, 1, 1_000_000, 100)
    private val maxInFlightSpinner = intSpinner(1, 1, 16, 1)
    private val cacheSizeSpinner = intSpinner(20, 1, 10_000, 1)
    private val lruSizeSpinner = intSpinner(64, 1, 10_000, 1)
    private val maxFileSizeSpinner = intSpinner(512, 1, 100_000, 64)
    private val enableRecentCheck = JBCheckBox(message("settings.enableRecent"))
    private val recentLimitSpinner = intSpinner(3, 0, 50, 1)
    private val recentMaxCharsSpinner = intSpinner(1200, 1, 100_000, 100)
    private val logLevelCombo = JComboBox(arrayOf("debug", "info", "warn", "error"))
    private val logRetentionSpinner = intSpinner(1000, 50, 10_000, 50)
    private val logPromptBodiesCheck = JBCheckBox(message("settings.logPromptBodies"))
    private val notifyFatalCheck = JBCheckBox(message("settings.notifyFatal"))
    private val showCostCheck = JBCheckBox(message("settings.showCost"))

    init {
        buildUi()
        attachListeners()
        reset()
    }

    fun reset() {
        initial = service.snapshot().deepCopy()
        working = initial.deepCopy()
        selectedProfileId = working.activeProfileId.ifBlank { working.profiles.firstOrNull()?.id.orEmpty() }
        pendingKeys.clear()
        pendingClearIds.clear()
        pendingClearKey = false
        loadFormFromWorking()
    }

    fun isModified(): Boolean {
        if (loading) return false
        commitFormToWorking()
        return working != initial ||
            pendingKeys.isNotEmpty() ||
            pendingClearIds.isNotEmpty() ||
            pendingClearKey ||
            apiKeyText().isNotEmpty()
    }

    fun apply() {
        if (loading) return
        stashSecretEdits()
        commitFormToWorking()
        val errors = validateWorking()
        if (errors.isNotEmpty()) {
            throw ConfigurationException(errors.joinToString("\n"))
        }

        val oldIds = service.profiles().map { it.id }.toSet()
        val newIds = working.profiles.map { it.id }.toSet()
        val removed = oldIds - newIds
        if (removed.isNotEmpty()) service.clearSecretsForProfiles(removed)

        service.update {
            enabled = working.enabled
            autoTrigger = working.autoTrigger
            showStatusBar = working.showStatusBar
            enableInComments = working.enableInComments
            enableInStrings = working.enableInStrings
            firstLineOnlyWhenMidLine = working.firstLineOnlyWhenMidLine
            sendFilePath = working.sendFilePath
            respectGitignore = working.respectGitignore
            ignoreGlobs = working.ignoreGlobs
            disabledLanguages = working.disabledLanguages
            debounceMinMs = working.debounceMinMs
            debounceInitialMs = working.debounceInitialMs
            debounceMaxMs = working.debounceMaxMs
            maxPrefixChars = working.maxPrefixChars
            maxSuffixChars = working.maxSuffixChars
            maxInFlight = working.maxInFlight
            cacheSize = working.cacheSize
            lruSize = working.lruSize
            maxFileSizeKb = working.maxFileSizeKb
            enableRecentFileContext = working.enableRecentFileContext
            recentFileLimit = working.recentFileLimit
            recentFileMaxChars = working.recentFileMaxChars
            logLevel = working.logLevel
            logPromptBodies = working.logPromptBodies
            logRetention = working.logRetention
            notifyOnFatalError = working.notifyOnFatalError
            showCostApprox = working.showCostApprox
            profiles.clear()
            profiles.addAll(working.profiles.map { it.copy() })
            profilesBootstrapped = true
            activeProfileId = working.activeProfileId
            provider = working.provider
            baseUrl = working.baseUrl
            model = working.model
            authHeaderTemplate = working.authHeaderTemplate
            extraHeadersJson = working.extraHeadersJson
            extraBodyJson = working.extraBodyJson
            stopSequences = working.stopSequences
            fimPath = working.fimPath
            chatPath = working.chatPath
            completionsPath = working.completionsPath
            responsesPath = working.responsesPath
            requestStyle = working.requestStyle
            promptTemplate = working.promptTemplate
            temperature = working.temperature
            maxTokens = working.maxTokens
            timeoutMs = working.timeoutMs
            settingsTimeoutMs = working.settingsTimeoutMs
            stream = working.stream
            allowRemote = true
            overrideContextBudget = working.overrideContextBudget
            profileMaxPrefixChars = working.profileMaxPrefixChars
            profileMaxSuffixChars = working.profileMaxSuffixChars
        }

        for ((id, value) in pendingKeys) {
            if (id in newIds) service.setApiKeyFor(id, value)
        }
        for (id in pendingClearIds) {
            if (id in newIds) service.clearApiKeyForProfile(id)
        }

        reset()
    }

    private fun buildUi() {
        val tabs = JTabbedPane()
        tabs.addTab(message("settings.tab.profile"), buildProfileTab())
        tabs.addTab(message("settings.tab.general"), buildGeneralTab())
        tabs.addTab(message("settings.tab.performance"), buildPerformanceTab())
        tabs.addTab(message("settings.tab.logs"), buildLogsTab())
        add(tabs, BorderLayout.CENTER)
    }

    private fun buildProfileTab(): JComponent {
        val topBar =
            JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply {
                add(profileCombo)
                add(presetCombo)
                add(newProfileButton)
                add(deleteProfileButton)
            }
        val keyRow =
            JPanel(BorderLayout(6, 0)).apply {
                add(apiKeyField, BorderLayout.CENTER)
                add(clearKeyButton, BorderLayout.EAST)
            }
        val testRow =
            JPanel(FlowLayout(FlowLayout.LEFT, 6, 0)).apply {
                add(testButton)
                add(testStatusLabel)
            }
        val form =
            FormBuilder.createFormBuilder()
                .addLabeledComponent(message("settings.profile.name"), nameField)
                .addLabeledComponent(message("settings.baseUrl"), baseUrlField)
                .addLabeledComponent(message("settings.model"), modelField)
                .addLabeledComponent(message("settings.apiKey"), keyRow)
                .addComponent(keyStatusLabel)
                .addLabeledComponent(message("settings.promptTemplate"), templateCombo)
                .addLabeledComponent(message("settings.maxTokens"), maxTokensSpinner)
                .addLabeledComponent(message("settings.temperature"), temperatureSpinner)
                .addLabeledComponent(message("settings.timeoutMs"), timeoutSpinner)
                .addLabeledComponent(message("settings.settingsTimeoutMs"), settingsTimeoutSpinner)
                .addComponent(streamCheck)
                .addSeparator()
                .addLabeledComponent(message("settings.fimPath"), fimPathField)
                .addLabeledComponent(message("settings.chatPath"), chatPathField)
                .addLabeledComponent(message("settings.completionsPath"), completionsPathField)
                .addLabeledComponent(message("settings.responsesPath"), responsesPathField)
                .addLabeledComponent(message("settings.authHeader"), authHeaderField)
                .addLabeledComponent(message("settings.extraHeaders"), areaScroll(extraHeadersArea, 3))
                .addLabeledComponent(message("settings.extraBodyJson"), areaScroll(extraBodyArea, 3))
                .addLabeledComponent(message("settings.stopSequences"), stopSequencesField)
                .addComponent(overrideBudgetCheck)
                .addLabeledComponent(message("settings.profile.maxPrefix"), profilePrefixSpinner)
                .addLabeledComponent(message("settings.profile.maxSuffix"), profileSuffixSpinner)
                .addComponent(testRow)
                .panel
        form.border = JBUI.Borders.empty(8)
        return JPanel(BorderLayout()).apply {
            add(topBar, BorderLayout.NORTH)
            add(scrolled(form), BorderLayout.CENTER)
        }
    }

    private fun buildGeneralTab(): JComponent {
        val form =
            FormBuilder.createFormBuilder()
                .addComponent(enabledCheck)
                .addComponent(autoTriggerCheck)
                .addComponent(showStatusBarCheck)
                .addComponent(enableInCommentsCheck)
                .addComponent(enableInStringsCheck)
                .addComponent(firstLineOnlyCheck)
                .addComponent(sendFilePathCheck)
                .addComponent(respectGitignoreCheck)
                .addLabeledComponent(message("settings.disabledLanguages"), disabledLanguagesField)
                .addLabeledComponent(message("settings.ignoreGlobs"), areaScroll(ignoreGlobsArea, 6))
                .panel
        form.border = JBUI.Borders.empty(8)
        return scrolled(form)
    }

    private fun buildPerformanceTab(): JComponent {
        val form =
            FormBuilder.createFormBuilder()
                .addLabeledComponent(message("settings.debounceMin"), debounceMinSpinner)
                .addLabeledComponent(message("settings.debounceInitial"), debounceInitialSpinner)
                .addLabeledComponent(message("settings.debounceMax"), debounceMaxSpinner)
                .addLabeledComponent(message("settings.maxPrefix"), maxPrefixSpinner)
                .addLabeledComponent(message("settings.maxSuffix"), maxSuffixSpinner)
                .addLabeledComponent(message("settings.maxInFlight"), maxInFlightSpinner)
                .addLabeledComponent(message("settings.cacheSize"), cacheSizeSpinner)
                .addLabeledComponent(message("settings.lruSize"), lruSizeSpinner)
                .addLabeledComponent(message("settings.maxFileSize"), maxFileSizeSpinner)
                .addComponent(enableRecentCheck)
                .addLabeledComponent(message("settings.recentLimit"), recentLimitSpinner)
                .addLabeledComponent(message("settings.recentMaxChars"), recentMaxCharsSpinner)
                .panel
        form.border = JBUI.Borders.empty(8)
        return scrolled(form)
    }

    private fun buildLogsTab(): JComponent {
        val form =
            FormBuilder.createFormBuilder()
                .addLabeledComponent(message("settings.logLevel"), logLevelCombo)
                .addLabeledComponent(message("settings.logRetention"), logRetentionSpinner)
                .addComponent(logPromptBodiesCheck)
                .addComponent(notifyFatalCheck)
                .addComponent(showCostCheck)
                .panel
        form.border = JBUI.Borders.empty(8)
        return scrolled(form)
    }

    private fun attachListeners() {
        val docListener =
            object : DocumentListener {
                override fun insertUpdate(e: DocumentEvent) = onEdited()

                override fun removeUpdate(e: DocumentEvent) = onEdited()

                override fun changedUpdate(e: DocumentEvent) = onEdited()
            }
        listOf(
            nameField, baseUrlField, modelField, fimPathField, chatPathField,
            completionsPathField, responsesPathField, authHeaderField,
            stopSequencesField, disabledLanguagesField,
        ).forEach { it.document.addDocumentListener(docListener) }
        listOf(extraHeadersArea, extraBodyArea, ignoreGlobsArea).forEach {
            it.document.addDocumentListener(docListener)
        }
        apiKeyField.document.addDocumentListener(
            object : DocumentListener {
                override fun insertUpdate(e: DocumentEvent) = onApiKeyEdited()

                override fun removeUpdate(e: DocumentEvent) = onApiKeyEdited()

                override fun changedUpdate(e: DocumentEvent) = onApiKeyEdited()
            },
        )

        listOf(
            streamCheck, overrideBudgetCheck, enabledCheck, autoTriggerCheck,
            showStatusBarCheck, enableInCommentsCheck, enableInStringsCheck,
            firstLineOnlyCheck, sendFilePathCheck, respectGitignoreCheck,
            enableRecentCheck, logPromptBodiesCheck, notifyFatalCheck, showCostCheck,
        ).forEach { it.addActionListener { onEdited() } }

        listOf(
            templateCombo, logLevelCombo, maxTokensSpinner, temperatureSpinner,
            timeoutSpinner, settingsTimeoutSpinner, profilePrefixSpinner,
            profileSuffixSpinner, debounceMinSpinner, debounceInitialSpinner,
            debounceMaxSpinner, maxPrefixSpinner, maxSuffixSpinner,
            maxInFlightSpinner, cacheSizeSpinner, lruSizeSpinner, maxFileSizeSpinner,
            recentLimitSpinner, recentMaxCharsSpinner, logRetentionSpinner,
        ).forEach { component ->
            when (component) {
                is JComboBox<*> -> component.addActionListener { onEdited() }
                is JSpinner -> component.addChangeListener { onEdited() }
            }
        }

        profileCombo.addActionListener {
            if (loading) return@addActionListener
            val choice = profileCombo.selectedItem as? ProfileChoice ?: return@addActionListener
            if (choice.id == selectedProfileId) return@addActionListener
            stashSecretEdits()
            commitFormToWorking()
            selectedProfileId = choice.id
            working.activeProfileId = choice.id
            syncActiveToFlat()
            loadProfileForm()
        }
        newProfileButton.addActionListener { createProfile() }
        deleteProfileButton.addActionListener { deleteSelectedProfile() }
        clearKeyButton.addActionListener {
            if (loading) return@addActionListener
            pendingClearKey = true
            loading = true
            apiKeyField.text = ""
            loading = false
            updateKeyStatus()
        }
        testButton.addActionListener { testConnection() }
    }

    private fun onEdited() {
        if (loading) return
        commitFormToWorking()
        val profile = selectedProfile() ?: return
        val choice = profileCombo.selectedItem as? ProfileChoice
        if (choice != null && choice.id == profile.id && choice.name != profile.name) {
            choice.name = profile.name
            profileCombo.repaint()
        }
    }

    private fun onApiKeyEdited() {
        if (loading) return
        updateKeyStatus()
    }

    private fun loadFormFromWorking() {
        loading = true
        try {
            enabledCheck.isSelected = working.enabled
            autoTriggerCheck.isSelected = working.autoTrigger
            showStatusBarCheck.isSelected = working.showStatusBar
            enableInCommentsCheck.isSelected = working.enableInComments
            enableInStringsCheck.isSelected = working.enableInStrings
            firstLineOnlyCheck.isSelected = working.firstLineOnlyWhenMidLine
            sendFilePathCheck.isSelected = working.sendFilePath
            respectGitignoreCheck.isSelected = working.respectGitignore
            disabledLanguagesField.text = working.disabledLanguages
            ignoreGlobsArea.text = working.ignoreGlobs
            debounceMinSpinner.value = working.debounceMinMs.coerceIn(0, 60_000)
            debounceInitialSpinner.value = working.debounceInitialMs.coerceIn(0, 60_000)
            debounceMaxSpinner.value = working.debounceMaxMs.coerceIn(0, 60_000)
            maxPrefixSpinner.value = working.maxPrefixChars.coerceIn(1, 1_000_000)
            maxSuffixSpinner.value = working.maxSuffixChars.coerceIn(1, 1_000_000)
            maxInFlightSpinner.value = working.maxInFlight.coerceIn(1, 16)
            cacheSizeSpinner.value = working.cacheSize.coerceIn(1, 10_000)
            lruSizeSpinner.value = working.lruSize.coerceIn(1, 10_000)
            maxFileSizeSpinner.value = working.maxFileSizeKb.coerceIn(1, 100_000)
            enableRecentCheck.isSelected = working.enableRecentFileContext
            recentLimitSpinner.value = working.recentFileLimit.coerceIn(0, 50)
            recentMaxCharsSpinner.value = working.recentFileMaxChars.coerceIn(1, 100_000)
            logLevelCombo.selectedItem = working.logLevel
            logRetentionSpinner.value = working.logRetention.coerceIn(50, 10_000)
            logPromptBodiesCheck.isSelected = working.logPromptBodies
            notifyFatalCheck.isSelected = working.notifyOnFatalError
            showCostCheck.isSelected = working.showCostApprox

            profileCombo.removeAllItems()
            working.profiles.forEach { profileCombo.addItem(ProfileChoice(it.id, it.name)) }
            if (working.profiles.isNotEmpty()) {
                val index =
                    working.profiles.indexOfFirst { it.id == selectedProfileId }.let {
                        if (it < 0) 0 else it
                    }
                selectedProfileId = working.profiles[index].id
                profileCombo.selectedIndex = index
            } else {
                selectedProfileId = ""
            }
            loadProfileForm()
        } finally {
            loading = false
        }
        updateKeyStatus()
    }

    private fun loadProfileForm() {
        val profile = selectedProfile()
        val has = profile != null
        val wasLoading = loading
        loading = true
        try {
            if (profile != null) {
                nameField.text = profile.name
                baseUrlField.text = profile.baseUrl
                modelField.text = profile.model
                templateCombo.selectedItem = profile.promptTemplate
                maxTokensSpinner.value = profile.maxTokens.coerceIn(16, 1024)
                temperatureSpinner.value = profile.temperature.coerceIn(0.0, 2.0)
                timeoutSpinner.value = profile.timeoutMs.coerceIn(500, 30_000)
                settingsTimeoutSpinner.value = profile.settingsTimeoutMs.coerceIn(1000, 120_000)
                streamCheck.isSelected = profile.stream
                fimPathField.text = profile.fimPath
                chatPathField.text = profile.chatPath
                completionsPathField.text = profile.completionsPath
                responsesPathField.text = profile.responsesPath
                authHeaderField.text = profile.authHeaderTemplate
                extraHeadersArea.text = profile.extraHeadersJson
                extraBodyArea.text = profile.extraBodyJson
                stopSequencesField.text = profile.stopSequences
                overrideBudgetCheck.isSelected = profile.overrideContextBudget
                profilePrefixSpinner.value = profile.maxPrefixChars.coerceIn(1, 1_000_000)
                profileSuffixSpinner.value = profile.maxSuffixChars.coerceIn(1, 1_000_000)
                apiKeyField.text = pendingKeys[profile.id].orEmpty()
                pendingClearKey = profile.id in pendingClearIds
            } else {
                nameField.text = ""
                baseUrlField.text = ""
                modelField.text = ""
                templateCombo.selectedItem = PromptTemplate.AUTO.name
                maxTokensSpinner.value = 128
                temperatureSpinner.value = 0.0
                timeoutSpinner.value = 3000
                settingsTimeoutSpinner.value = 15_000
                streamCheck.isSelected = false
                fimPathField.text = ""
                chatPathField.text = ""
                completionsPathField.text = ""
                responsesPathField.text = ""
                authHeaderField.text = ""
                extraHeadersArea.text = "{}"
                extraBodyArea.text = ""
                stopSequencesField.text = ""
                overrideBudgetCheck.isSelected = false
                profilePrefixSpinner.value = 8000
                profileSuffixSpinner.value = 2000
                apiKeyField.text = ""
                pendingClearKey = false
            }
            setProfileFieldsEnabled(has)
        } finally {
            loading = wasLoading
        }
        updateKeyStatus()
    }

    private fun setProfileFieldsEnabled(enabled: Boolean) {
        deleteProfileButton.isEnabled = enabled
        testButton.isEnabled = enabled
        listOf(
            nameField, baseUrlField, modelField, apiKeyField, clearKeyButton,
            templateCombo, maxTokensSpinner, temperatureSpinner, timeoutSpinner,
            settingsTimeoutSpinner, streamCheck, fimPathField, chatPathField,
            completionsPathField, responsesPathField, authHeaderField,
            extraHeadersArea, extraBodyArea, stopSequencesField, overrideBudgetCheck,
            profilePrefixSpinner, profileSuffixSpinner,
        ).forEach { it.isEnabled = enabled }
    }

    private fun apiKeyText(): String = String(apiKeyField.password)

    private fun updateKeyStatus() {
        val profile = selectedProfile()
        val status =
            when {
                profile == null -> ""
                pendingClearKey -> message("settings.key.willClear")
                apiKeyText().isNotEmpty() -> message("settings.key.pendingSave")
                service.hasApiKeyFor(profile.id) -> message("settings.key.configured")
                else -> message("settings.key.missing")
            }
        keyStatusLabel.text = status
        clearKeyButton.isEnabled =
            profile != null &&
                (pendingClearKey || apiKeyText().isNotEmpty() || service.hasApiKeyFor(profile.id))
    }

    private fun selectedProfile(): ProviderProfile? =
        working.profiles.firstOrNull { it.id == selectedProfileId }

    private fun stashSecretEdits() {
        val id = selectedProfileId
        if (id.isBlank()) return
        val typed = apiKeyText()
        when {
            pendingClearKey -> {
                pendingKeys.remove(id)
                pendingClearIds += id
            }
            typed.isNotEmpty() -> {
                pendingClearIds.remove(id)
                pendingKeys[id] = typed
            }
        }
    }

    private fun commitFormToWorking() {
        working.enabled = enabledCheck.isSelected
        working.autoTrigger = autoTriggerCheck.isSelected
        working.showStatusBar = showStatusBarCheck.isSelected
        working.enableInComments = enableInCommentsCheck.isSelected
        working.enableInStrings = enableInStringsCheck.isSelected
        working.firstLineOnlyWhenMidLine = firstLineOnlyCheck.isSelected
        working.sendFilePath = sendFilePathCheck.isSelected
        working.respectGitignore = respectGitignoreCheck.isSelected
        working.disabledLanguages = disabledLanguagesField.text
        working.ignoreGlobs = ignoreGlobsArea.text
        working.debounceMinMs = (debounceMinSpinner.value as Number).toInt()
        working.debounceInitialMs = (debounceInitialSpinner.value as Number).toInt()
        working.debounceMaxMs = (debounceMaxSpinner.value as Number).toInt()
        working.maxPrefixChars = (maxPrefixSpinner.value as Number).toInt()
        working.maxSuffixChars = (maxSuffixSpinner.value as Number).toInt()
        working.maxInFlight = (maxInFlightSpinner.value as Number).toInt()
        working.cacheSize = (cacheSizeSpinner.value as Number).toInt()
        working.lruSize = (lruSizeSpinner.value as Number).toInt()
        working.maxFileSizeKb = (maxFileSizeSpinner.value as Number).toInt()
        working.enableRecentFileContext = enableRecentCheck.isSelected
        working.recentFileLimit = (recentLimitSpinner.value as Number).toInt()
        working.recentFileMaxChars = (recentMaxCharsSpinner.value as Number).toInt()
        working.logLevel = logLevelCombo.selectedItem?.toString() ?: "info"
        working.logRetention = (logRetentionSpinner.value as Number).toInt()
        working.logPromptBodies = logPromptBodiesCheck.isSelected
        working.notifyOnFatalError = notifyFatalCheck.isSelected
        working.showCostApprox = showCostCheck.isSelected

        val profile = selectedProfile()
        if (profile != null) {
            profile.name = nameField.text.trim().ifBlank { profile.name.ifBlank { ProviderProfile.DEFAULT_NAME } }
            profile.baseUrl = baseUrlField.text.trim()
            profile.model = modelField.text.trim()
            val nextTemplate = templateCombo.selectedItem?.toString() ?: PromptTemplate.AUTO.name
            if (nextTemplate != profile.promptTemplate) {
                profile.requestStyle = RequestStyle.AUTO.name
            }
            profile.promptTemplate = nextTemplate
            profile.maxTokens = (maxTokensSpinner.value as Number).toInt()
            profile.temperature = (temperatureSpinner.value as Number).toDouble()
            profile.timeoutMs = (timeoutSpinner.value as Number).toInt()
            profile.settingsTimeoutMs = (settingsTimeoutSpinner.value as Number).toInt()
            profile.stream = streamCheck.isSelected
            profile.fimPath = fimPathField.text.trim()
            profile.chatPath = chatPathField.text.trim()
            profile.completionsPath = completionsPathField.text.trim()
            profile.responsesPath = responsesPathField.text.trim()
            profile.authHeaderTemplate = authHeaderField.text
            profile.extraHeadersJson = extraHeadersArea.text.trim()
            profile.extraBodyJson = extraBodyArea.text.trim()
            profile.stopSequences = stopSequencesField.text
            profile.overrideContextBudget = overrideBudgetCheck.isSelected
            profile.maxPrefixChars = (profilePrefixSpinner.value as Number).toInt()
            profile.maxSuffixChars = (profileSuffixSpinner.value as Number).toInt()
            working.activeProfileId = profile.id
        } else {
            working.activeProfileId = ""
        }
        syncActiveToFlat()
    }

    private fun syncActiveToFlat() {
        val profile =
            working.profiles.firstOrNull { it.id == working.activeProfileId }
                ?: working.profiles.firstOrNull()
        if (profile == null) {
            val empty = ProviderProfile.empty()
            working.activeProfileId = ""
            applyProfileToFlat(empty)
            return
        }
        working.activeProfileId = profile.id
        applyProfileToFlat(profile)
    }

    private fun applyProfileToFlat(profile: ProviderProfile) {
        working.provider = ProviderKind.normalize(profile.provider).name
        working.baseUrl = profile.baseUrl
        working.model = profile.model
        working.authHeaderTemplate = profile.authHeaderTemplate
        working.extraHeadersJson = profile.extraHeadersJson
        working.extraBodyJson = profile.extraBodyJson
        working.stopSequences = profile.stopSequences
        working.fimPath = profile.fimPath
        working.chatPath = profile.chatPath
        working.completionsPath = profile.completionsPath
        working.responsesPath = profile.responsesPath
        working.requestStyle = profile.requestStyle
        working.promptTemplate = profile.promptTemplate
        working.temperature = profile.temperature
        working.maxTokens = profile.maxTokens
        working.timeoutMs = profile.timeoutMs
        working.settingsTimeoutMs = profile.settingsTimeoutMs
        working.stream = profile.stream
        working.allowRemote = true
        working.overrideContextBudget = profile.overrideContextBudget
        working.profileMaxPrefixChars = profile.maxPrefixChars
        working.profileMaxSuffixChars = profile.maxSuffixChars
    }

    private fun createProfile() {
        stashSecretEdits()
        commitFormToWorking()
        val preset = (presetCombo.selectedItem as? PresetChoice)?.preset
        val baseName = ProviderProfile.defaultNameForPreset(preset)
        val name = ProviderProfile.uniqueName(baseName, working.profiles.map { it.name })
        val profile = ProviderProfile.fromPreset(preset, name)
        working.profiles.add(profile)
        working.profilesBootstrapped = true
        selectedProfileId = profile.id
        working.activeProfileId = profile.id
        syncActiveToFlat()
        loadFormFromWorking()
    }

    private fun deleteSelectedProfile() {
        val profile = selectedProfile() ?: return
        stashSecretEdits()
        val wasPersisted = initial.profiles.any { it.id == profile.id }
        working.profiles.removeAll { it.id == profile.id }
        if (wasPersisted) {
            pendingKeys.remove(profile.id)
            pendingClearIds.remove(profile.id)
        }
        if (working.profiles.isEmpty()) {
            selectedProfileId = ""
            working.activeProfileId = ""
        } else {
            selectedProfileId = working.profiles.first().id
            working.activeProfileId = selectedProfileId
        }
        syncActiveToFlat()
        loadFormFromWorking()
    }

    private fun validateWorking(): List<String> {
        syncActiveToFlat()
        val errors = mutableListOf<String>()
        errors += service.validateState(working)
        val names = working.profiles.map { it.name.trim() }
        if (names.any { it.isEmpty() }) errors += message("settings.error.profileNameRequired")
        if (names.size != names.toSet().size) errors += message("settings.error.profileNameDuplicate")
        for (profile in working.profiles) {
            errors += service.validateProfile(profile, working, requireConnection = false)
        }
        return errors.distinct()
    }

    private fun testConnection() {
        stashSecretEdits()
        commitFormToWorking()
        val profile = selectedProfile() ?: return
        val errors = service.validateProfile(profile, working, requireConnection = true)
        if (errors.isNotEmpty()) {
            testStatusLabel.text = errors.joinToString("; ")
            return
        }
        val typed = apiKeyText()
        val apiKey =
            when {
                pendingClearKey -> ""
                typed.isNotEmpty() -> typed
                else -> service.getApiKeyFor(profile.id)
            }
        val config = service.providerConfigFromProfile(profile, apiKey)
        testStatusLabel.text = message("settings.testing")
        val app = AutoCompleteAppService.getInstance()
        ApplicationManager.getApplication().executeOnPooledThread {
            val result =
                try {
                    val client =
                        HttpCompletionClient(
                            config = config,
                            http = app.sharedHttpClient(),
                            operation = "connection_test",
                        )
                    val response = client.testConnection()
                    if (response.text.isBlank()) {
                        "EMPTY (${response.rawStatus ?: "?"})"
                    } else {
                        "SUCCESS (${response.rawStatus ?: "?"}): " +
                            response.text.replace('\n', ' ').trim().take(80)
                    }
                } catch (e: Exception) {
                    "FAILED: " + SecretRedactor.redactText(e.message ?: e.javaClass.simpleName, config.apiKey)
                }
            ApplicationManager.getApplication().invokeLater({
                testStatusLabel.text = result
            }, ModalityState.any())
        }
    }

    fun dispose() {
        // Swing components are released by the IDE; no external listeners are registered here.
    }

    private fun scrolled(component: JComponent): JBScrollPane =
        JBScrollPane(component).apply {
            border = JBUI.Borders.empty()
            horizontalScrollBarPolicy = javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED
            verticalScrollBarPolicy = javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED
        }

    private fun areaScroll(area: JBTextArea, rows: Int): JBScrollPane {
        area.rows = rows
        area.lineWrap = true
        area.wrapStyleWord = true
        return JBScrollPane(area).apply {
            preferredSize = Dimension(420, rows * 20)
        }
    }

    private fun intSpinner(
        value: Int,
        min: Int,
        max: Int,
        step: Int,
    ): JSpinner =
        JSpinner(SpinnerNumberModel(value.coerceIn(min, max), min, max, step))

    private fun AutoCompleteSettingsService.State.deepCopy(): AutoCompleteSettingsService.State =
        copy(profiles = profiles.map { it.copy() }.toMutableList())
}
