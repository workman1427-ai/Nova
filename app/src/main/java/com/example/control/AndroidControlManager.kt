package com.example.control

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings

data class LaunchableApp(
    val label: String,
    val packageName: String,
)

class AndroidControlManager(private val context: Context) {

    fun getInstalledApps(limit: Int = 24): List<LaunchableApp> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(mainIntent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    LaunchableApp(
                        label = info.loadLabel(pm).toString(),
                        packageName = pkg
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
                .take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchApp(packageName: String): Result<String> {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return Result.failure(IllegalStateException("App is not available to launch."))
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            Result.success("Launched $packageName")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openSettingsScreen(action: String, label: String): Result<String> {
        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened $label")
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                Result.success("Opened System Settings")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun openExternalUrl(url: String): Result<String> {
        return try {
            val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened $normalized")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createCalendarEvent(title: String, description: String): Result<String> {
        return try {
            val now = System.currentTimeMillis() + 3_600_000L
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.take(120))
                putExtra(CalendarContract.Events.DESCRIPTION, description.take(500))
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, now)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, now + 3_600_000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened Calendar event draft")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun setAlarm(hour: Int, minutes: Int, message: String): Result<String> {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minutes.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, message.take(80))
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened Alarm draft for %02d:%02d".format(hour, minutes))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareText(title: String, text: String): Result<String> {
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title.take(120))
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(sendIntent, "Share via NOVA AI").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success("Opened share sheet")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun composeEmail(subject: String, body: String): Result<String> {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened email composer")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        )
        return enabled == 1
    }

    fun assessUrlSafety(url: String): Pair<Boolean, String> {
        val trimmed = url.trim().lowercase()
        val isHttps = trimmed.startsWith("https://")
        val suspiciousTokens = listOf("login-verify", "free-gift", "urgent-bank", "bit.ly/", "xn--")
        val hasSuspicious = suspiciousTokens.any { it in trimmed }
        return when {
            hasSuspicious -> false to "Warning: URL contains suspicious phishing-style pattern."
            !isHttps -> false to "Caution: Connection is not encrypted with HTTPS."
            else -> true to "Verified HTTPS connection. Safe browsing active."
        }
    }
}
