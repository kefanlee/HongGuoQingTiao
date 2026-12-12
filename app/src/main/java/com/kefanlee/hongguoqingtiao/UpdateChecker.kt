package com.kefanlee.hongguoqingtiao

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Automatic checks run in the foreground. Manual checks always bypass reminder limits. */
internal class UpdateReminders(context: Context) {
    private val prefs = context.getSharedPreferences("update_reminders", Context.MODE_PRIVATE)

    fun due(now: Long) = now - prefs.getLong("checked", 0L) !in 0L until 60 * 60_000L

    fun checked(now: Long) {
        prefs.edit().putLong("checked", now).apply()
    }

    fun shouldPrompt(version: String, now: Long) =
        prefs.getString("promptedVersion", null) != version ||
            now - prefs.getLong("promptedAt", 0L) !in 0L until 24 * 60 * 60_000L

    fun prompted(version: String, now: Long) {
        prefs.edit().putString("promptedVersion", version).putLong("promptedAt", now).apply()
    }
}

internal class UpdateChecker(private val activity: AppCompatActivity) {
    private val reminders = UpdateReminders(activity)
    private var busy = false
    private var manual = false
    private var dialogVisible = false
    private val button = activity.findViewById<Button>(R.id.btnCheckUpdate)
    private val permission = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = File(activity.cacheDir, GitHubReleases.APK_PATH)
        if (apk.isFile && canInstall()) install(apk) else failure(R.string.update_install_failed)
    }

    fun bind() {
        activity.findViewById<Button>(R.id.btnReleases).setOnClickListener { openReleases() }
        button.setOnClickListener {
            manual = true
            button.isEnabled = false
            button.setText(R.string.update_checking)
            if (!busy) check()
        }
    }

    fun checkOnOpen() {
        if (!busy && !dialogVisible && reminders.due(System.currentTimeMillis())) check()
    }

    private fun check() {
        busy = true
        activity.lifecycleScope.launch {
            try {
                val release = withContext(Dispatchers.IO) { GitHubReleases.latest() }
                activity.lifecycle.withResumed { onChecked(release, manual) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (manual) activity.lifecycle.withResumed { failure(R.string.update_failed) }
            } finally {
                manual = false
                busy = false
                button.setText(R.string.btn_check_update)
                button.isEnabled = true
            }
        }
    }

    internal fun onChecked(release: GitHubReleases.Release?, requested: Boolean) {
        val now = System.currentTimeMillis()
        reminders.checked(now)
        if (release == null) {
            if (requested) toast(activity.getString(R.string.update_none))
        } else if (!GitHubReleases.isNewer(release.version, BuildConfig.VERSION_NAME)) {
            if (requested) toast(activity.getString(R.string.update_current, BuildConfig.VERSION_NAME))
        } else if (!dialogVisible && (requested || reminders.shouldPrompt(release.version, now))) {
            confirm(release)
            reminders.prompted(release.version, now)
        }
    }

    private fun confirm(release: GitHubReleases.Release) {
        val detail = activity.getString(R.string.update_detail, BuildConfig.VERSION_NAME)
        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.update_available_fmt, release.version))
            .setMessage(listOf(detail, release.notes).filter { it.isNotBlank() }.joinToString("\n\n"))
            .setNegativeButton(R.string.update_later, null)
            .setPositiveButton(R.string.update_confirm) { _, _ -> download(release) }
            .setOnDismissListener { dialogVisible = false }
            .show()
        dialogVisible = true
    }

    private fun download(release: GitHubReleases.Release) {
        busy = true
        button.isEnabled = false
        var job: Job? = null
        val progress = MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.update_downloading, release.version))
            .setView(ProgressBar(activity))
            .setCancelable(false)
            .setNegativeButton(android.R.string.cancel) { _, _ -> job?.cancel() }
            .show()
        job = activity.lifecycleScope.launch {
            try {
                val apk = withContext(Dispatchers.IO) {
                    GitHubReleases.download(activity.applicationContext, release)
                }
                activity.lifecycle.withResumed { install(apk) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                activity.lifecycle.withResumed { failure(R.string.update_invalid) }
            } finally {
                progress.dismiss()
                button.isEnabled = true
                busy = false
            }
        }
    }

    private fun canInstall() = Build.VERSION.SDK_INT < 26 || activity.packageManager.canRequestPackageInstalls()

    private fun install(apk: File) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !canInstall()) {
                toast(activity.getString(R.string.update_permission))
                permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}")))
                return
            }
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apk)
            activity.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (_: Exception) {
            failure(R.string.update_install_failed)
        }
    }

    private fun failure(message: Int) {
        MaterialAlertDialogBuilder(activity)
            .setMessage(message)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.update_open) { _, _ -> openReleases() }
            .show()
    }

    private fun openReleases() {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubReleases.PAGE)))
        } catch (_: Exception) {
            toast(activity.getString(R.string.update_no_browser))
        }
    }

    private fun toast(message: String) = Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
}
