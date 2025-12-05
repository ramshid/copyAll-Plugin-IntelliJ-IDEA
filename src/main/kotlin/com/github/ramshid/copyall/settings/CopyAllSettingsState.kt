package com.github.ramshid.copyall.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

@State(
    name = "com.github.ramshid.copyall.settings.CopyAllSettingsState",
    storages = [Storage("CopyAllPluginSettings.xml")]
)
class CopyAllSettingsState : PersistentStateComponent<CopyAllSettingsState> {

    enum class PathType {
        CONTENT_ROOT,
        SOURCE_ROOT,
        ABSOLUTE
    }

    var pathType: PathType = PathType.CONTENT_ROOT
    var addFileNameAfterPath: Boolean = false
    var commentStyle: String = "//"
    var prependText: String = ""

    // Changed: String instead of Boolean for more control
    var ignorePatterns: String = "node_modules, .git, vendor, .idea, target, build, dist"

    // New: Markdown Wrapper
    var wrapInMarkdown: Boolean = false

    override fun getState(): CopyAllSettingsState {
        return this
    }

    override fun loadState(state: CopyAllSettingsState) {
        XmlSerializerUtil.copyBean(state, this)
    }

    companion object {
        val instance: CopyAllSettingsState
            get() = ApplicationManager.getApplication().getService(CopyAllSettingsState::class.java)
    }
}