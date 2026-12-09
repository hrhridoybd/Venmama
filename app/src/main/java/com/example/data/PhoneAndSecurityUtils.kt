package com.example.data

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import com.example.BuildConfig
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private val PHONE_REGEX = Regex("^[0-9+\\-\\s]+$")

/**
 * Converts Bengali numerals (০-৯) to ASCII digits (0-9).
 */
fun bengaliToAsciiDigits(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        when (ch) {
            '০' -> append('0')
            '১' -> append('1')
            '২' -> append('2')
            '৩' -> append('3')
            '৪' -> append('4')
            '৫' -> append('5')
            '৬' -> append('6')
            '৭' -> append('7')
            '৮' -> append('8')
            '৯' -> append('9')
            else -> append(ch)
        }
    }
}

fun normalizePhoneNumber(raw: String): String {
    val ascii = bengaliToAsciiDigits(raw.trim())
    val mapped = buildString(ascii.length) {
        for (ch in ascii) {
            if (ch in '0'..'9' || ch == '+' || ch == '-' || ch == ' ') {
                append(ch)
            }
        }
    }
    return mapped.replace(Regex("\\s+"), " ").trim()
}

fun isValidNormalizedPhone(phone: String): Boolean {
    val digitsOnly = phone.count { it in '0'..'9' }
    return phone.length in 6..20 && digitsOnly >= 6 && PHONE_REGEX.matches(phone)
}

/**
 * Validates and detects standard Bangladeshi SIM operators (GP, Robi, Airtel, Banglalink, Teletalk).
 */
fun detectBangladeshiSimOperator(rawPhone: String): SimOperator {
    val digits = bengaliToAsciiDigits(rawPhone).filter { it in '0'..'9' }
    val local = when {
        digits.startsWith("8801") && digits.length >= 6 -> digits.substring(2)
        digits.startsWith("01") -> digits
        else -> return SimOperator.OTHER
    }
    val prefix = local.take(3)
    return when (prefix) {
        "017", "013" -> SimOperator.GP
        "018" -> SimOperator.ROBI
        "016" -> SimOperator.AIRTEL
        "019", "014" -> SimOperator.BANGLALINK
        "015" -> SimOperator.TELETALK
        else -> SimOperator.OTHER
    }
}

fun isStrictBdSimPhone(rawPhone: String): Boolean {
    val digits = bengaliToAsciiDigits(rawPhone).filter { it in '0'..'9' }
    val local = when {
        digits.startsWith("8801") -> digits.substring(2)
        else -> digits
    }
    return local.length == 11 && local.startsWith("01") && local[2] in '3'..'9'
}

fun parseFareBdt(raw: String): Long? {
    val digits = bengaliToAsciiDigits(raw).filter { it in '0'..'9' }
    if (digits.isEmpty()) return null
    return digits.toLongOrNull()
}

fun formatTaka(amount: Long): String {
    if (amount <= 0L) return "আলোচনা"
    val s = amount.toString()
    return "৳$s"
}

fun validateSimProfileDraft(draft: SimProfileDraft): String? {
    val name = draft.name.trim()
    val phone = normalizePhoneNumber(draft.simPhone)
    val area = draft.area.trim()
    return when {
        name.length < 2 -> "আপনার নাম কমপক্ষে ২ অক্ষরের দিন।"
        name.length > 60 -> "নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        !isStrictBdSimPhone(phone) -> "সঠিক ১১ ডিজিটের বাংলাদেশি সিম নাম্বার দিন (যেমন: 01712345678)।"
        area.length < 2 -> "আপনার এলাকার নাম দিন (কমপক্ষে ২ অক্ষর)।"
        area.length > 60 -> "এলাকার নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        else -> null
    }
}

fun validateMamaDraft(draft: MamaDraft): String? {
    val name = draft.name.trim()
    val phone = normalizePhoneNumber(draft.phone)
    val area = draft.area.trim()
    val location = draft.location.trim()
    val note = draft.note.trim()

    return when {
        name.length < 2 -> "মামার নাম কমপক্ষে ২ অক্ষরের দিন।"
        name.length > 60 -> "মামার নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        !isValidNormalizedPhone(phone) -> "সঠিক মোবাইল নাম্বার দিন (যেমন: 01712345678)।"
        area.length < 2 -> "এলাকা / থানার নাম দিন (কমপক্ষে ২ অক্ষর)।"
        area.length > 60 -> "এলাকার নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        location.length < 2 -> "লোকেশন / স্ট্যান্ডের নাম দিন (কমপক্ষে ২ অক্ষর)।"
        location.length > 120 -> "লোকেশন ১২০ অক্ষরের মধ্যে লিখুন।"
        note.length > 200 -> "অতিরিক্ত তথ্য ২০০ অক্ষরের মধ্যে লিখুন।"
        else -> null
    }
}

fun validateTripDraft(draft: TripDraft): String? {
    val name = draft.customerName.trim()
    val phone = normalizePhoneNumber(draft.customerPhone)
    val area = draft.area.trim()
    val pickup = draft.pickupLocation.trim()
    val drop = draft.dropLocation.trim()
    val cargo = draft.cargoType.trim()
    val note = draft.cargoNote.trim()
    val assignedName = draft.assignedMamaName.trim()
    val assignedPhone = normalizePhoneNumber(draft.assignedMamaPhone)

    return when {
        pickup.length < 2 -> "পিকআপ লোকেশন অবশ্যই দিতে হবে (কমপক্ষে ২ অক্ষর)।"
        pickup.length > 140 -> "পিকআপ ঠিকানা ১৪০ অক্ষরের মধ্যে লিখুন।"
        drop.length < 2 -> "ড্রপ লোকেশন অবশ্যই দিতে হবে (কমপক্ষে ২ অক্ষর)।"
        drop.length > 140 -> "ড্রপ ঠিকানা ১৪০ অক্ষরের মধ্যে লিখুন।"
        area.length < 2 -> "এলাকা / থানার নাম অবশ্যই দিন।"
        area.length > 60 -> "এলাকার নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        cargo.length < 2 -> "কি মাল তা লিখুন (কমপক্ষে ২ অক্ষর)।"
        cargo.length > 80 -> "মালের বিবরণ ৮০ অক্ষরের মধ্যে লিখুন।"
        draft.fareBdt < 20L || draft.fareBdt > 500_000L ->
            "কত টাকা ভাড়া তা লিখুন (সর্বনিম্ন ৳২০ - সর্বোচ্চ ৳৫,০০,০০০)।"
        name.length < 2 -> "আপনার নাম কমপক্ষে ২ অক্ষরের দিন।"
        name.length > 60 -> "নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        !isValidNormalizedPhone(phone) -> "সঠিক সিম / মোবাইল নাম্বার দিন (যেমন: 01712345678)।"
        note.length > 240 -> "অতিরিক্ত নোট ২৪০ অক্ষরের মধ্যে লিখুন।"
        assignedName.length > 60 -> "নির্ধারিত মামার নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        assignedPhone.isNotEmpty() && !isValidNormalizedPhone(assignedPhone) ->
            "নির্ধারিত মামার মোবাইল নাম্বার সঠিক নয়।"
        else -> null
    }
}

fun validateSupportContactDraft(draft: SupportContactDraft): String? {
    val title = draft.title.trim()
    val phone = normalizePhoneNumber(draft.phone)
    val hours = draft.serviceHours.trim()
    val note = draft.note.trim()
    return when {
        title.length < 2 -> "সার্ভিসের নাম কমপক্ষে ২ অক্ষরের দিন।"
        title.length > 60 -> "সার্ভিসের নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        !isValidNormalizedPhone(phone) -> "সঠিক সার্ভিস / মোবাইল নাম্বার দিন (যেমন: 01712345678)।"
        hours.length < 2 -> "সার্ভিসের সময় লিখুন (যেমন: ২৪ ঘণ্টা খোলা)।"
        hours.length > 60 -> "সার্ভিস সময় ৬০ অক্ষরের মধ্যে লিখুন।"
        note.length > 200 -> "বিবরণ ২০০ অক্ষরের মধ্যে লিখুন।"
        draft.displayOrder < 0L || draft.displayOrder > 1000L -> "ক্রম সংখ্যা ০ থেকে ১০০০ এর মধ্যে দিন।"
        else -> null
    }
}

/**
 * Fetches device's real GPS/network location using Android LocationManager + reverse Geocoder.
 * Caller MUST confirm ACCESS_COARSE_LOCATION or ACCESS_FINE_LOCATION is granted first.
 */
@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
suspend fun fetchCurrentGpsLocation(context: Context): GpsLocationResult? =
    withContext(Dispatchers.IO) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext null

            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )

            var best: Location? = null
            for (provider in providers) {
                val loc = try {
                    lm.getLastKnownLocation(provider)
                } catch (_: Exception) {
                    null
                }
                if (loc != null && (best == null || loc.time > best.time)) {
                    best = loc
                }
            }

            if (best == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val activeProvider = when {
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    else -> null
                }
                if (activeProvider != null) {
                    best = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                        val signal = android.os.CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            lm.getCurrentLocation(activeProvider, signal, context.mainExecutor) { loc ->
                                if (cont.isActive) cont.resumeWith(Result.success(loc))
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resumeWith(Result.success(null))
                        }
                    }
                }
            }

            val location = best ?: return@withContext null
            var addressText = String.format(
                Locale.US,
                "GPS: %.5f, %.5f",
                location.latitude,
                location.longitude
            )
            var areaHint = ""
            if (Geocoder.isPresent()) {
                try {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    val results = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    val addr = results?.firstOrNull()
                    if (addr != null) {
                        val line = addr.getAddressLine(0)
                        if (!line.isNullOrBlank()) {
                            addressText = line.take(135)
                        }
                        areaHint = (addr.subLocality ?: addr.locality ?: addr.subAdminArea ?: "").take(55)
                    }
                } catch (_: Exception) {
                    // Fallback gracefully to numeric GPS coordinates
                }
            }
            GpsLocationResult(
                latitude = location.latitude,
                longitude = location.longitude,
                addressLine = addressText,
                areaHint = areaHint
            )
        } catch (_: Exception) {
            null
        }
    }

/**
 * Opens Android's zero-permission phone dialer so calls connect directly to button phones.
 */
fun openPhoneDialer(context: Context, rawPhone: String): Boolean {
    val cleaned = normalizePhoneNumber(rawPhone).replace(" ", "")
    if (cleaned.isEmpty()) return false
    return try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * Opens Android's zero-permission SMS app for true offline button-phone messaging.
 */
fun openSmsComposer(context: Context, rawPhone: String, prefillBody: String = ""): Boolean {
    val cleaned = normalizePhoneNumber(rawPhone).replace(" ", "")
    if (cleaned.isEmpty()) return false
    return try {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")).apply {
            if (prefillBody.isNotBlank()) putExtra("sms_body", prefillBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * Opens Google Maps / default map app for the trip's pickup/drop location.
 */
fun openLocationInMaps(
    context: Context,
    queryLabel: String,
    lat: Double? = null,
    lng: Double? = null
): Boolean {
    return try {
        val uri = if (lat != null && lng != null) {
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(queryLabel)})")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(queryLabel)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

fun copyPhoneToClipboard(context: Context, label: String, phone: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, phone))
}

fun generateHexSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
}

fun hashPinWithSalt(pin: String, saltHex: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val input = "$saltHex:${pin.trim()}".toByteArray(Charsets.UTF_8)
    val hashed = digest.digest(input)
    return hashed.joinToString("") { "%02x".format(it) }
}

fun verifyPinConstantTime(pin: String, saltHex: String, expectedHashHex: String): Boolean {
    val actual = hashPinWithSalt(pin, saltHex).toByteArray(Charsets.UTF_8)
    val expected = expectedHashHex.lowercase(Locale.US).toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(actual, expected)
}

fun formatRelativeTimeBn(timestamp: Timestamp?): String {
    if (timestamp == null) return "এইমাত্র"
    val nowMs = System.currentTimeMillis()
    val thenMs = timestamp.toDate().time
    val diffSec = ((nowMs - thenMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "এইমাত্র"
        diffSec < 3600L -> "${diffSec / 60L} মিনিট আগে"
        diffSec < 86400L -> "${diffSec / 3600L} ঘণ্টা আগে"
        diffSec < 7 * 86400L -> "${diffSec / 86400L} দিন আগে"
        else -> {
            val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
            fmt.format(Date(thenMs))
        }
    }
}

fun formatClockTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val fmt = SimpleDateFormat("hh:mm a", Locale.US)
    return fmt.format(timestamp.toDate())
}

// --- NID Validation ---

fun normalizeNidNumber(raw: String): String =
    bengaliToAsciiDigits(raw).filter { it in '0'..'9' }

fun isValidNidNumber(raw: String): Boolean {
    val clean = normalizeNidNumber(raw)
    return clean.length in 8..20
}

fun validateDriverVerificationDraft(draft: DriverVerificationDraft): String? {
    val name = draft.driverName.trim()
    val phone = normalizePhoneNumber(draft.simPhone)
    val area = draft.area.trim()
    val nid = normalizeNidNumber(draft.nidNumber)
    return when {
        name.length < 2 -> "ড্রাইভারের নাম কমপক্ষে ২ অক্ষরের দিন।"
        name.length > 60 -> "নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        !isValidNormalizedPhone(phone) -> "সঠিক সিম নাম্বার দিন (যেমন: 01712345678)।"
        area.length < 2 -> "এলাকার নাম কমপক্ষে ২ অক্ষরের দিন।"
        area.length > 60 -> "এলাকার নাম ৬০ অক্ষরের মধ্যে লিখুন।"
        nid.length !in 8..20 -> "সঠিক NID নাম্বার দিন (৮ থেকে ২০ ডিজিট, যেমন ১০/১৩/১৭ ডিজিট)।"
        draft.profilePhotoBase64.length < 16 -> "অনুগ্রহ করে আপনার নিজের স্পষ্ট ছবি দিন।"
        draft.profilePhotoBase64.length > 240_000 -> "নিজের ছবির সাইজ বড় হয়ে গেছে, অন্য ছবি দিন।"
        draft.nidFrontBase64.length < 16 -> "অনুগ্রহ করে NID কার্ডের সামনের ছবি দিন।"
        draft.nidFrontBase64.length > 280_000 -> "NID সামনের ছবির সাইজ বড় হয়ে গেছে, অন্য ছবি দিন।"
        draft.nidBackBase64.length > 280_000 -> "NID পেছনের ছবির সাইজ বড় হয়ে গেছে, অন্য ছবি দিন।"
        else -> null
    }
}

// --- Zero-Permission Photo Compression & In-Memory Cached Decoding ---

private val decodedPhotoCache = object : LruCache<Int, Bitmap>(24) {}

suspend fun encodeBitmapToSafeBase64(
    source: Bitmap,
    maxDim: Int = 600,
    maxBase64Chars: Int = 150_000
): String? = withContext(Dispatchers.IO) {
    try {
        val largest = max(source.width, source.height).coerceAtLeast(1)
        val scale = if (largest > maxDim) maxDim.toFloat() / largest.toFloat() else 1f
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        var working = if (scale < 1f) {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else {
            source
        }

        val stream = ByteArrayOutputStream()
        val qualities = intArrayOf(78, 64, 52, 40, 30)
        for (attempt in 0..2) {
            for (q in qualities) {
                stream.reset()
                working.compress(Bitmap.CompressFormat.JPEG, q, stream)
                val encoded = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxBase64Chars) {
                    if (working !== source) working.recycle()
                    return@withContext encoded
                }
            }
            val nextW = (working.width * 0.72f).roundToInt().coerceAtLeast(120)
            val nextH = (working.height * 0.72f).roundToInt().coerceAtLeast(120)
            val smaller = Bitmap.createScaledBitmap(working, nextW, nextH, true)
            if (working !== source) working.recycle()
            working = smaller
        }
        stream.reset()
        working.compress(Bitmap.CompressFormat.JPEG, 25, stream)
        val fallback = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        if (working !== source) working.recycle()
        fallback.takeIf { it.length <= maxBase64Chars }
    } catch (_: Exception) {
        null
    }
}

suspend fun compressUriToBase64(
    context: Context,
    uri: Uri,
    maxDim: Int = 640,
    maxBase64Chars: Int = 150_000
): String? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return@withContext null

        var inSample = 1
        while (origW / inSample > maxDim * 2 || origH / inSample > maxDim * 2) {
            inSample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        try {
            encodeBitmapToSafeBase64(bitmap, maxDim = maxDim, maxBase64Chars = maxBase64Chars)
        } finally {
            bitmap.recycle()
        }
    } catch (_: Exception) {
        null
    }
}

suspend fun decodeBase64ToBitmap(base64: String): Bitmap? = withContext(Dispatchers.IO) {
    if (base64.length < 16) return@withContext null
    val cacheKey = base64.hashCode() * 31 + base64.length
    decodedPhotoCache.get(cacheKey)?.let { cached ->
        if (!cached.isRecycled) return@withContext cached
    }
    try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
        decodedPhotoCache.put(cacheKey, bmp)
        bmp
    } catch (_: Exception) {
        null
    }
}

// --- Earnings / Leaderboard Period Keys (Daily resets automatically at midnight!) ---

fun currentDayKey(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

fun currentMonthKey(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(now)

fun currentYearKey(now: Date = Date()): String =
    SimpleDateFormat("yyyy", Locale.US).format(now)

// --- Zero-Permission Video Call Handoff Launchers ---

private fun formatBangladeshiWhatsAppDigits(rawPhone: String): String {
    val digits = bengaliToAsciiDigits(rawPhone).filter { it in '0'..'9' }
    return when {
        digits.startsWith("8801") && digits.length >= 13 -> digits
        digits.startsWith("01") && digits.length == 11 -> "88$digits"
        else -> digits
    }
}

/**
 * Opens Android's zero-permission Phone Dialer requesting bidirectional video call (ViLTE) when supported.
 */
fun openVideoCallCarrier(context: Context, rawPhone: String): Boolean {
    val cleaned = normalizePhoneNumber(rawPhone).replace(" ", "")
    if (cleaned.isEmpty()) return false
    return try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            putExtra("android.telecom.extra.START_CALL_WITH_VIDEO_STATE", 3)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * Opens Google Meet instant video room via HTTPS so Customer & Driver can inspect cargo & negotiate live.
 */
fun openGoogleMeetVideo(context: Context): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://meet.google.com/new")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
} catch (_: Exception) {
    false
}

/**
 * Opens WhatsApp direct chat/video call screen for the Bangladeshi SIM number (zero extra permissions).
 */
fun openWhatsAppVideo(context: Context, rawPhone: String, prefillText: String = ""): Boolean {
    val digits = formatBangladeshiWhatsAppDigits(rawPhone)
    if (digits.length < 6) return false
    return try {
        val encoded = if (prefillText.isNotBlank()) "?text=${Uri.encode(prefillText)}" else ""
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

// --- Optional Secret Panel Passcode Check (Injected via BuildConfig from AI Studio Secrets) ---

fun hasSecretAdminPasscodeConfigured(): Boolean {
    val secret = readSecretAdminPasscode()
    return secret.length >= 4
}

fun matchesSecretAdminPasscode(rawInput: String): Boolean {
    val configured = readSecretAdminPasscode()
    if (configured.length < 4) return false
    val inputBytes = bengaliToAsciiDigits(rawInput.trim()).toByteArray(Charsets.UTF_8)
    val secretBytes = configured.toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(inputBytes, secretBytes)
}

private fun readSecretAdminPasscode(): String = try {
    val field = BuildConfig::class.java.getField("ADMIN_PANEL_PASSCODE")
    val raw = (field.get(null) as? String)?.trim().orEmpty()
    if (raw == "MY_ADMIN_PANEL_PASSCODE" || raw == "CHANGE_ME_OPTIONAL") "" else raw
} catch (_: Exception) {
    ""
}
