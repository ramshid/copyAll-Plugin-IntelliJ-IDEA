package com.github.ramshid.copyall.actions

import com.github.ramshid.copyall.settings.CopyAllSettingsState
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ContentIterator
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.util.concurrency.AppExecutorUtil
import java.awt.datatransfer.StringSelection
import java.util.concurrent.TimeUnit

class CopyAllAction : AnAction() {

    // Safety Limit added: 10 MB (Prevents OS clipboard freeze)
    private val MAX_CLIPBOARD_SIZE = 10 * 1024 * 1024

    // UI Update Throttle: Update progress text only every X files
    private val UI_UPDATE_INTERVAL = 20

    // Hardcoded ignore list
    private val HARDCODED_IGNORED_EXTENSIONS = setOf(
        "exe", "dll", "so", "dylib", "zip", "tar", "gz", "7z", "jar", "war", "ear",
        "class", "pyc", "o", "obj", "ico", "png", "jpg", "jpeg", "gif", "bmp", "svg",
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "mp3", "mp4", "avi", "mov"
    )

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }

    override fun update(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        e.presentation.isEnabledAndVisible = !files.isNullOrEmpty()
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val selectedFiles = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY) ?: return

        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Copying files...", true) {
            override fun run(indicator: ProgressIndicator) {
                val settings = CopyAllSettingsState.instance
                val sb = StringBuilder()
                var aborted = false

                val userIgnorePatterns = settings.ignorePatterns
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                if (settings.prependText.isNotEmpty()) {
                    sb.append(settings.prependText).append("\n\n")
                }

                val processedFiles = HashSet<VirtualFile>()
                var count = 0

                val iterator = object : ContentIterator {
                    override fun processFile(fileOrDir: VirtualFile): Boolean {
                        if (indicator.isCanceled) return false

                        // SAFETY CHECK: Stop if buffer is too large
                        if (sb.length > MAX_CLIPBOARD_SIZE) {
                            aborted = true
                            return false // Stop iteration
                        }

                        // Pass 'count' to helper to decide on UI updates
                        if (processSingleFile(fileOrDir, project, sb, settings, indicator, processedFiles, userIgnorePatterns, count)) {
                            count++
                        }
                        return true
                    }
                }

                for (rootFile in selectedFiles) {
                    if (indicator.isCanceled || aborted) break
                    VfsUtilCore.iterateChildrenRecursively(rootFile, null, iterator)
                }

                if (aborted) {
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showWarningDialog(project,
                            "Copied $count files but stopped because the content size exceeded 10MB.\n" +
                                    "Please select fewer files or folders.",
                            "Copy Limit Reached")
                    }
                    // We still copy what we collected so far
                }

                if (count > 0 && !indicator.isCanceled) {
                    CopyPasteManager.getInstance().setContents(StringSelection(sb.toString()))

                    // Calculate rough size for display
                    val sizeKb = sb.length / 1024
                    val sizeMsg = if (sizeKb > 1024) "${String.format("%.1f", sizeKb / 1024.0)} MB" else "$sizeKb KB"

                    val notification = NotificationGroupManager.getInstance()
                        .getNotificationGroup("CopyAll Notification Group")
                        .createNotification("Copied $count files ($sizeMsg)", NotificationType.INFORMATION)

                    notification.notify(project)

                    AppExecutorUtil.getAppScheduledExecutorService().schedule({
                        ApplicationManager.getApplication().invokeLater {
                            notification.expire()
                        }
                    }, 3, TimeUnit.SECONDS) // Increased to 3s to let user read the size

                } else if (count == 0 && !indicator.isCanceled) {
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showInfoMessage(project, "No text files found to copy.", "Copy All")
                    }
                }
            }
        })
    }

    private fun processSingleFile(
        file: VirtualFile,
        project: Project,
        sb: StringBuilder,
        settings: CopyAllSettingsState,
        indicator: ProgressIndicator,
        processedFiles: MutableSet<VirtualFile>,
        userIgnorePatterns: List<String>,
        currentCount: Int
    ): Boolean {
        if (!file.isValid || file.isDirectory || processedFiles.contains(file)) return false

        if (file.extension != null && HARDCODED_IGNORED_EXTENSIONS.contains(file.extension!!.lowercase())) return false
        if (file.fileType.isBinary) return false

        for (pattern in userIgnorePatterns) {
            if (pattern.startsWith(".")) {
                if (file.name.endsWith(pattern, ignoreCase = true)) return false
            } else {
                if (file.name.equals(pattern, ignoreCase = true)) return false
                if (file.path.contains("/$pattern/", ignoreCase = true)) return false
            }
        }

        processedFiles.add(file)

        // OPTIMIZATION: Update UI only every 20 files to reduce flicker and overhead
        if (currentCount % UI_UPDATE_INTERVAL == 0) {
            indicator.text = "Copying ($currentCount): ${file.name}"
        }

        val pathStr = formatPath(file, project, settings)

        sb.append(settings.commentStyle).append(" ").append(pathStr)
        if (settings.addFileNameAfterPath) {
            sb.append(" // ").append(file.name)
        }
        sb.append("\n")

        try {
            val content = VfsUtilCore.loadText(file)
            if (settings.wrapInMarkdown) {
                val lang = file.extension ?: "text"
                sb.append("```").append(lang).append("\n")
                sb.append(content)
                if (!content.endsWith("\n")) sb.append("\n")
                sb.append("```\n")
            } else {
                sb.append("\n").append(content).append("\n")
            }
        } catch (ex: Exception) {
            sb.append("[Error reading file: ${ex.message}]\n")
        }

        sb.append("\n")
        return true
    }

    private fun formatPath(file: VirtualFile, project: Project, settings: CopyAllSettingsState): String {
        return when (settings.pathType) {
            CopyAllSettingsState.PathType.ABSOLUTE -> file.path
            CopyAllSettingsState.PathType.CONTENT_ROOT -> {
                val baseDir = project.basePath?.let { LocalFileSystem.getInstance().findFileByPath(it) }
                if (baseDir != null) VfsUtil.getRelativePath(file, baseDir) ?: file.path else file.path
            }
            CopyAllSettingsState.PathType.SOURCE_ROOT -> {
                val projectFileIndex = ProjectFileIndex.getInstance(project)
                val sourceRoot = projectFileIndex.getSourceRootForFile(file)
                if (sourceRoot != null) VfsUtil.getRelativePath(file, sourceRoot) ?: file.path else file.path
            }
        }
    }
}