package com.kefanlee.hongguoqingtiao

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Only contact GitHub when the user requests an update or opens the release history. */
internal class UpdateChecker(private val activity: AppCompatActivity) {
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
            runTask(R.string.update_checking, R.string.update_failed, { GitHubReleases.latest() }) { release ->
                when {
                    release == null -> toast(activity.getString(R.string.update_none))
                    GitHubReleases.isNewer(release.version, BuildConfig.VERSION_NAME) -> confirm(release)
                    else -> toast(activity.getString(R.string.update_current, BuildConfig.VERSION_NAME))
                }
            }
        }
    }

    private fun <T> runTask(label: Int, error: Int, task: suspend () -> T, done: (T) -> Unit) {
        button.isEnabled = false
        button.setText(label)
        activity.lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { task() }
                activity.lifecycle.withResumed { done(result) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                activity.lifecycle.withResumed { failure(error) }
            } finally {
                button.setText(R.string.btn_check_update)
                button.isEnabled = true
            }
        }
    }

    private fun confirm(release: GitHubReleases.Release) {
        val detail = activity.getString(R.string.update_detail, BuildConfig.VERSION_NAME)
        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.update_available_fmt, release.version))
            .setMessage(listOf(detail, release.notes).filter { it.isNotBlank() }.joinToString("\n\n"))
            .setNegativeButton(R.string.update_later, null)
            .setPositiveButton(R.string.update_confirm) { _, _ ->
                runTask(R.string.update_downloading, R.string.update_invalid, {
                    GitHubReleases.download(activity.applicationContext, release)
                }, ::install)
            }
            .show()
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
