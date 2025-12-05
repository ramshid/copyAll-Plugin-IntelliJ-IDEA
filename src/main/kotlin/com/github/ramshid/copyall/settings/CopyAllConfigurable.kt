package com.github.ramshid.copyall.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.bindItem
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.layout.ValidationInfoBuilder
import javax.swing.JComponent

class CopyAllConfigurable : Configurable {

    private val settings = CopyAllSettingsState.instance
    private var mySettingsPanel: DialogPanel? = null

    override fun getDisplayName(): String = "Copy All - Settings"

    override fun createComponent(): JComponent {
        mySettingsPanel = panel {
            group("Path and Content Formatting") {
                row("Path copy type:") {
                    comboBox(CopyAllSettingsState.PathType.entries)
                        .bindItem(
                            getter = { settings.pathType },
                            setter = { settings.pathType = it ?: CopyAllSettingsState.PathType.CONTENT_ROOT }
                        )
                }
                row {
                    checkBox("Append file name after path")
                        .bindSelected(settings::addFileNameAfterPath)
                        .comment("(e.g., path/to/file.js // file.js)")
                }
                row {
                    checkBox("Wrap content in Markdown code blocks")
                        .bindSelected(settings::wrapInMarkdown)
                        .comment("(```java ... ```)")
                }
                row("Comment style:") {
                    textField()
                        .bindText(settings::commentStyle)
                        .comment("Used to comment out the path (e.g., // or #)")
                }
                row("Prepend text:") {
                    textArea()
                        .bindText(settings::prependText)
                        .applyToComponent { rows = 3 }
                        .comment("Text to add at the very top of the clipboard content")
                }
            }

            group("Ignore Rules") {
                row("Ignore folders/files: (comma separated)") {

                }
                row(){
                    textArea()
                        .bindText(settings::ignorePatterns)
                        .applyToComponent { rows = 3 }
                        .applyToComponent { columns = 32 }
                        .comment("Example: node_modules, .git, .env, .jar")
                        .validationOnInput {
                            if (it.text.isEmpty()) {
                                return@validationOnInput error("Ignore list cannot be empty (add at least 'node_modules')")
                            }
                            if (it.text.contains("/")) {
                                return@validationOnInput warning("Just use folder names (e.g., 'vendor'), paths/slashes are not needed.")
                            }
                            null
                        }
                }
            }
        }
        return mySettingsPanel!!
    }

    override fun isModified(): Boolean = mySettingsPanel?.isModified() ?: false
    override fun apply() = mySettingsPanel?.apply() ?: Unit
    override fun reset() = mySettingsPanel?.reset() ?: Unit
    override fun disposeUIResources() { mySettingsPanel = null }
}