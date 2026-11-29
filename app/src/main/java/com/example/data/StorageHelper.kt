package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiscoveredPdf(
    val file: File,
    val title: String,
    val folderLabel: String,
    val sizeBytes: Long,
    val lastModified: Long
) {
    val uri: Uri get() = Uri.fromFile(file)

    val formattedSize: String
        get() = when {
            sizeBytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f))
            sizeBytes >= 1024L -> "${sizeBytes / 1024L} KB"
            else -> "$sizeBytes B"
        }
}

object StorageHelper {

    fun hasStorageReadPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager() ||
                (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2 &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED)
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasFullAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Launches the best supported Storage Permission screen on Android TV,
     * with fallbacks for TV ROMs that omit specific Settings activities.
     */
    fun openStoragePermissionSettings(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri))
                add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
        }

        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = intent.resolveActivity(context.packageManager)
            if (resolved != null) {
                val started = runCatching { context.startActivity(intent) }.isSuccess
                if (started) return true
            }
        }
        return false
    }

    /**
     * Scans internal storage (Downloads, Documents, SendFilesToTV, root) and any mounted
     * USB flash drives under /storage/ for readable .pdf files.
     */
    suspend fun scanDevicePdfs(): List<DiscoveredPdf> = withContext(Dispatchers.IO) {
        val discovered = linkedMapOf<String, DiscoveredPdf>()
        val roots = linkedSetOf<Pair<File, String>>()

        val primaryRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
        if (primaryRoot != null && primaryRoot.exists() && primaryRoot.canRead()) {
            roots.add(primaryRoot to "Internal")
        }

        // Discover mounted USB drives / SD cards on Android TV (/storage/<UUID>)
        val storageDir = File("/storage")
        storageDir.listFiles()?.forEach { child ->
            if (
                child.isDirectory &&
                child.canRead() &&
                child.name != "emulated" &&
                child.name != "self"
            ) {
                roots.add(child to "USB (${child.name})")
            }
        }

        for ((root, rootLabel) in roots) {
            scanDirectory(
                dir = root,
                rootPath = root.absolutePath,
                rootLabel = rootLabel,
                depth = 0,
                results = discovered
            )
        }

        discovered.values.sortedByDescending { it.lastModified }
    }

    private fun scanDirectory(
        dir: File,
        rootPath: String,
        rootLabel: String,
        depth: Int,
        results: MutableMap<String, DiscoveredPdf>
    ) {
        if (depth > MAX_SCAN_DEPTH || results.size >= MAX_RESULTS) return
        val name = dir.name
        if (depth > 0 && (name.startsWith(".") || name.equals("Android", ignoreCase = true))) {
            return
        }

        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (results.size >= MAX_RESULTS) return
            if (child.isDirectory) {
                scanDirectory(child, rootPath, rootLabel, depth + 1, results)
            } else if (child.isFile && child.name.endsWith(".pdf", ignoreCase = true) && child.length() > 0L) {
                val canonical = runCatching { child.canonicalPath }.getOrDefault(child.absolutePath)
                if (!results.containsKey(canonical)) {
                    val parentRel = child.parentFile?.absolutePath
                        ?.removePrefix(rootPath)
                        ?.trimStart('/')
                        .orEmpty()
                    val folderLabel = if (parentRel.isBlank()) rootLabel else "$rootLabel/$parentRel"
                    val title = child.name.removeSuffix(".pdf").removeSuffix(".PDF")
                    results[canonical] = DiscoveredPdf(
                        file = child,
                        title = title.ifBlank { child.name },
                        folderLabel = folderLabel,
                        sizeBytes = child.length(),
                        lastModified = child.lastModified()
                    )
                }
            }
        }
    }

    private const val MAX_SCAN_DEPTH = 5
    private const val MAX_RESULTS = 250
}
