package io.appfactory.verdantpulse.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.export.ExportedArtifact

object ExternalIntentHelper {
    const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
    const val GITHUB_REPO_URL = "https://github.com/maansinghsidhu/verdant-pulse"
    const val GITHUB_ISSUES_URL = "https://github.com/maansinghsidhu/verdant-pulse/issues"
    const val STUDIO_PRIVACY_POLICY_URL =
        "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#verdant-pulse"
    const val STUDIO_DELETE_ACCOUNT_URL =
        "https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#verdant-pulse"

    fun shareArtifact(context: Context, artifact: ExportedArtifact, title: String): Boolean {
        val uri =
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", artifact.file)
            }.getOrNull() ?: return false
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = artifact.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        return launchChooser(context, intent, title)
    }

    fun shareApp(context: Context, shareText: String): Boolean {
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
        return launchChooser(context, intent, context.getString(R.string.external_share_app_chooser))
    }

    fun openUrl(context: Context, url: String): Boolean {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return startSafe(context, intent)
    }

    fun openPlayStoreListing(context: Context, isFoss: Boolean): Boolean {
        val primaryUrl =
            if (isFoss) GITHUB_REPO_URL else "market://details?id=${context.packageName}"
        val openedPrimary = openUrl(context, primaryUrl)
        return if (openedPrimary || isFoss) {
            openedPrimary
        } else {
            openUrl(context, "https://play.google.com/store/apps/details?id=${context.packageName}")
        }
    }

    private fun launchChooser(context: Context, intent: Intent, title: String): Boolean {
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(context, chooser)
    }

    private fun startSafe(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
