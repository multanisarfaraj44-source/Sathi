package com.example.device

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.data.InstalledAppInfo
import java.net.URLEncoder

private const val TAG = "PhoneControlManager"

data class ControlResult(
    val success: Boolean,
    val messageHindi: String,
    val needsPermission: String? = null
)

class PhoneControlManager(private val context: Context) {

    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    var torchEnabled: Boolean = false
        private set

    fun isOnline(): Boolean {
        return try {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            true
        }
    }

    private var torchCallback: CameraManager.TorchCallback? = null

    fun observeTorchState(onChanged: (Boolean) -> Unit) {
        if (torchCallback != null || cameraManager == null) return
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                torchEnabled = enabled
                onChanged(enabled)
            }
        }
        torchCallback = cb
        try {
            cameraManager.registerTorchCallback(cb, null)
        } catch (_: Exception) {
            torchCallback = null
        }
    }

    fun releaseCallbacks() {
        torchCallback?.let { cb ->
            try {
                cameraManager?.unregisterTorchCallback(cb)
            } catch (_: Exception) {
            }
            torchCallback = null
        }
    }

    fun getLaunchableApps(): List<InstalledAppInfo> {
        return try {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            // Use flags = 0 so apps without CATEGORY_DEFAULT are still listed
            val resolveInfos = pm.queryIntentActivities(intent, 0)
            resolveInfos
                .map {
                    InstalledAppInfo(
                        label = it.loadLabel(pm).toString(),
                        packageName = it.activityInfo.packageName
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query installed apps", e)
            emptyList()
        }
    }

    private val appAliases = mapOf(
        "यूट्यूब" to "youtube",
        "યુટ્યુબ" to "youtube",
        "व्हाट्सएप" to "whatsapp",
        "વોટ્સએપ" to "whatsapp",
        "कैमरा" to "camera",
        "કેમેરા" to "camera",
        "मैप्स" to "maps",
        "મેપ્સ" to "maps",
        "क्रोम" to "chrome",
        "सेटिंग्स" to "settings",
        "સેટિંગ્સ" to "settings",
        "कैलकुलेटर" to "calculator",
        "केलकुलेटर" to "calculator",
        "गैलरी" to "gallery",
        "फोटो" to "photos",
        "म्यूजिक" to "music",
        "फोन" to "phone",
        "मैसेज" to "messages",
        "इंस्टाग्राम" to "instagram",
        "फेसबुक" to "facebook",
        "टेलीग्राम" to "telegram"
    )

    fun openAppByName(rawName: String): ControlResult {
        val query = appAliases[rawName.trim().lowercase()] ?: rawName.trim().lowercase()
        val apps = getLaunchableApps()
        val match = apps.firstOrNull { it.label.lowercase() == query }
            ?: apps.firstOrNull { it.label.lowercase().contains(query) || it.packageName.lowercase().contains(query) }
            ?: return ControlResult(
                false,
                "'$rawName' नाम का ऐप फ़ोन में नहीं मिला। कृपया ऐप का सही नाम बताएँ।"
            )
        return launchPackage(match.packageName, match.label)
    }

    fun launchPackage(packageName: String, label: String): ControlResult {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return ControlResult(false, "$label ऐप खुल नहीं सका।")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ControlResult(true, "$label खोल दिया है।")
        } catch (e: Exception) {
            Log.e(TAG, "Failed launching $packageName", e)
            ControlResult(false, "$label खोलने में दिक्कत आई।")
        }
    }

    fun setTorch(on: Boolean): ControlResult {
        return try {
            val hasFlash = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
            if (!hasFlash || cameraManager == null) {
                return ControlResult(false, "इस डिवाइस में फ्लैशलाइट (Torch) उपलब्ध नहीं है।")
            }
            val camId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return ControlResult(false, "कैमरा फ्लैश नहीं मिला।")
            cameraManager.setTorchMode(camId, on)
            torchEnabled = on
            ControlResult(true, if (on) "टॉर्च चालू कर दी है।" else "टॉर्च बंद कर दी है।")
        } catch (e: Exception) {
            Log.e(TAG, "Torch error", e)
            ControlResult(false, "टॉर्च बदलने में दिक्कत आई (शायद कैमरा किसी और ऐप में खुला है)।")
        }
    }

    fun adjustVolume(direction: String): ControlResult {
        val am = audioManager ?: return ControlResult(false, "वॉल्यूम कंट्रोल उपलब्ध नहीं है।")
        return try {
            when (direction) {
                "up" -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    ControlResult(true, "आवाज़ बढ़ा दी है।")
                }
                "down" -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    ControlResult(true, "आवाज़ कम कर दी है।")
                }
                "mute" -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                    ControlResult(true, "आवाज़ म्यूट कर दी है।")
                }
                "unmute" -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
                    ControlResult(true, "आवाज़ वापस चालू कर दी है।")
                }
                else -> ControlResult(false, "वॉल्यूम निर्देश समझ नहीं आया।")
            }
        } catch (e: SecurityException) {
            ControlResult(false, "डू नॉट डिस्टर्ब (DND) चालू होने के कारण आवाज़ बदली नहीं जा सकी।")
        } catch (e: Exception) {
            ControlResult(false, "वॉल्यूम बदलने में दिक्कत आई।")
        }
    }

    fun getCurrentVolumePercent(): Int {
        val am = audioManager ?: return 50
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (current * 100) / max
    }

    fun setVolumePercent(percent: Int) {
        val am = audioManager ?: return
        try {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {
        }
    }

    fun setBrightness(percent: Int, activity: Activity? = null): ControlResult {
        val clamped = percent.coerceIn(10, 100)
        // Always adjust in-app window brightness immediately for responsive feel
        activity?.window?.let { win ->
            val attrs = win.attributes
            attrs.screenBrightness = clamped / 100f
            win.attributes = attrs
        }
        return if (Settings.System.canWrite(context)) {
            try {
                val value = ((clamped / 100f) * 255).toInt().coerceIn(15, 255)
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
                ControlResult(true, "स्क्रीन ब्राइटनेस $clamped% कर दी है।")
            } catch (e: Exception) {
                ControlResult(false, "सिस्टम ब्राइटनेस नहीं बदली जा सकी, केवल ऐप में बदली है।")
            }
        } else {
            openWriteSettingsPermission()
            ControlResult(
                false,
                "पूरे फ़ोन की ब्राइटनेस बदलने के लिए 'Modify System Settings' अनुमति दें। अभी ऐप में ब्राइटनेस $clamped% की है।"
            )
        }
    }

    fun openWriteSettingsPermission() {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun isDndAccessGranted(): Boolean =
        notificationManager?.isNotificationPolicyAccessGranted ?: false

    fun toggleDnd(): ControlResult {
        val nm = notificationManager ?: return ControlResult(false, "DND कंट्रोल उपलब्ध नहीं है।")
        if (!nm.isNotificationPolicyAccessGranted) {
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
            return ControlResult(
                false,
                "डू नॉट डिस्टर्ब (DND) बदलने के लिए कृपया सेटिंग्स में साथी को अनुमति दें।"
            )
        }
        return try {
            val isOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            nm.setInterruptionFilter(
                if (isOn) NotificationManager.INTERRUPTION_FILTER_ALL
                else NotificationManager.INTERRUPTION_FILTER_PRIORITY
            )
            ControlResult(
                true,
                if (isOn) "डू नॉट डिस्टर्ब (DND) बंद कर दिया है।" else "डू नॉट डिस्टर्ब (DND) चालू कर दिया है।"
            )
        } catch (e: Exception) {
            ControlResult(false, "DND बदलने में दिक्कत आई।")
        }
    }

    fun resolveContactPhone(nameOrNumber: String): String? {
        val trimmed = nameOrNumber.trim()
        if (trimmed.isBlank()) return null
        val digitsOnly = trimmed.filter { it.isDigit() || it == '+' }
        if (digitsOnly.length >= 6 && digitsOnly.count { it.isDigit() } >= 6) {
            return digitsOnly
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$trimmed%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    it.getString(1)?.filter { ch -> ch.isDigit() || ch == '+' }
                } else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Contact lookup failed", e)
            null
        }
    }

    fun openDialer(target: String): ControlResult {
        val phone = resolveContactPhone(target) ?: target.filter { it.isDigit() || it == '+' }
        return try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                if (phone.isNotBlank()) data = "tel:$phone".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "डायलर खोल दिया है।")
        } catch (e: Exception) {
            ControlResult(false, "डायलर नहीं खुल सका।")
        }
    }

    fun callPhone(target: String): ControlResult {
        val phone = resolveContactPhone(target)
        if (phone.isNullOrBlank()) {
            return openDialer(target).copy(
                messageHindi = "'$target' का नंबर नहीं मिला (या कॉन्टैक्ट्स अनुमति बंद है)। डायलर खोल दिया है।"
            )
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            openDialer(phone)
            return ControlResult(
                false,
                "सीधे कॉल करने के लिए कॉल अनुमति दें। अभी नंबर के साथ डायलर खोल दिया है।",
                needsPermission = Manifest.permission.CALL_PHONE
            )
        }
        return try {
            val intent = Intent(Intent.ACTION_CALL, "tel:$phone".toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "$target को कॉल लगाया जा रहा है।")
        } catch (e: Exception) {
            openDialer(phone)
        }
    }

    fun sendSms(target: String, message: String): ControlResult {
        val phone = resolveContactPhone(target)
        if (phone.isNullOrBlank()) {
            return openSmsComposer("", message)
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            return try {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                val parts = smsManager.divideMessage(message)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(phone, null, message, null, null)
                }
                ControlResult(true, "$target को SMS भेज दिया गया है।")
            } catch (e: Exception) {
                Log.e(TAG, "SMS send failed", e)
                openSmsComposer(phone, message)
            }
        }
        return openSmsComposer(phone, message).copy(
            messageHindi = "सीधे SMS भेजने की अनुमति नहीं है, इसलिए SMS ऐप में मैसेज तैयार कर दिया है।",
            needsPermission = Manifest.permission.SEND_SMS
        )
    }

    private fun openSmsComposer(phone: String, message: String): ControlResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = "smsto:$phone".toUri()
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "SMS ऐप में मैसेज लिखकर तैयार कर दिया है।")
        } catch (e: Exception) {
            ControlResult(false, "SMS ऐप नहीं खुल सका।")
        }
    }

    fun openWhatsApp(target: String, message: String): ControlResult {
        return try {
            // Replace '+' with '%20' so WhatsApp doesn't display literal '+' signs on some devices
            val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
            val phone = resolveContactPhone(target)?.filter { it.isDigit() }.orEmpty()
            val url = if (phone.isNotBlank()) {
                val normalized = if (phone.length == 10) "91$phone" else phone
                "https://api.whatsapp.com/send?phone=$normalized&text=$encoded"
            } else {
                "https://api.whatsapp.com/send?text=$encoded"
            }
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "WhatsApp में आपका मैसेज तैयार करके खोल दिया है।")
        } catch (e: Exception) {
            ControlResult(false, "WhatsApp इस फ़ोन में नहीं मिला या खुल नहीं सका।")
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String): ControlResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Saathi Alarm" })
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "$hour:${minute.toString().padStart(2, '0')} का अलार्म खोल दिया है।")
        } catch (e: Exception) {
            ControlResult(false, "अलार्म ऐप नहीं खुल सका।")
        }
    }

    fun setTimer(seconds: Int, label: String): ControlResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(10))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Saathi Timer" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "$seconds सेकंड का टाइमर सेट कर दिया है।")
        } catch (e: Exception) {
            ControlResult(false, "टाइमर ऐप नहीं खुल सका।")
        }
    }

    fun addCalendarEvent(title: String, description: String, minutesFromNow: Int): ControlResult {
        val startMs = System.currentTimeMillis() + (minutesFromNow.coerceAtLeast(5) * 60_000L)
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Saathi Event" })
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + 3_600_000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "कैलेंडर इवेंट तैयार करके खोल दिया है।")
        } catch (e: Exception) {
            ControlResult(false, "कैलेंडर ऐप नहीं खुल सका।")
        }
    }

    fun openSettingsPage(type: String): ControlResult {
        val (action, label) = when (type) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi"
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth"
            "data" -> (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Settings.ACTION_DATA_USAGE_SETTINGS else Settings.ACTION_DATA_ROAMING_SETTINGS) to "मोबाइल डेटा (Mobile Data)"
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS to "Accessibility"
            else -> Settings.ACTION_SETTINGS to "सेटिंग्स"
        }
        return try {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            val honestNote = if (type in listOf("wifi", "bluetooth", "data")) {
                "Android ऐप्स को $label सीधे चालू/बंद करने की अनुमति नहीं देता, इसलिए मैंने $label सेटिंग्स पेज खोल दिया है।"
            } else {
                "$label सेटिंग्स खोल दी हैं।"
            }
            ControlResult(true, honestNote)
        } catch (_: Exception) {
            try {
                val fallback = Intent(
                    if (type == "data") Settings.ACTION_DATA_ROAMING_SETTINGS else Settings.ACTION_SETTINGS
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(fallback)
                ControlResult(true, "$label सेटिंग्स खोल दी हैं।")
            } catch (_: Exception) {
                ControlResult(false, "$label सेटिंग्स नहीं खुल सकीं।")
            }
        }
    }

    fun playMedia(query: String): ControlResult {
        val clean = query.ifBlank { "music" }
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(SearchManager_QUERY_KEY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ControlResult(true, "'$clean' चलाने के लिए म्यूजिक/वीडियो ऐप खोल दिया है।")
        } catch (_: Exception) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            try {
                val ytIntent = Intent(
                    Intent.ACTION_VIEW,
                    "https://www.youtube.com/results?search_query=$encoded".toUri()
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(ytIntent)
                ControlResult(true, "YouTube पर '$clean' खोज दिया है।")
            } catch (_: Exception) {
                ControlResult(false, "म्यूजिक या वीडियो ऐप नहीं मिला।")
            }
        }
    }

    fun openMaps(destination: String): ControlResult {
        val encoded = URLEncoder.encode(destination, "UTF-8")
        return try {
            val navIntent = Intent(
                Intent.ACTION_VIEW,
                "google.navigation:q=$encoded".toUri()
            ).apply {
                setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(navIntent)
            ControlResult(true, "Google Maps में '$destination' का रास्ता खोल दिया है।")
        } catch (_: Exception) {
            try {
                val geoIntent = Intent(
                    Intent.ACTION_VIEW,
                    "geo:0,0?q=$encoded".toUri()
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(geoIntent)
                ControlResult(true, "मैप्स में '$destination' खोल दिया है।")
            } catch (_: Exception) {
                webSearch("$destination directions")
            }
        }
    }

    fun webSearch(query: String): ControlResult {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val intent = Intent(
                Intent.ACTION_VIEW,
                "https://www.google.com/search?q=$encoded".toUri()
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            ControlResult(true, "वेब पर '$query' खोज दिया है।")
        } catch (_: Exception) {
            ControlResult(false, "ब्राउज़र नहीं खुल सका।")
        }
    }

    companion object {
        private const val SearchManager_QUERY_KEY = "query"
    }
}
