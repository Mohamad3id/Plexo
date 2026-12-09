package com.example.update

import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.sync.QrSyncManager
import com.example.model.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile

sealed class InAppUpdateState {
    data object Idle : InAppUpdateState()
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : InAppUpdateState()

    data object Verifying : InAppUpdateState()
    data class NeedsInstallPermission(
        val apkFile: File,
        val versionName: String,
        val versionCode: Long,
    ) : InAppUpdateState()

    data object Installing : InAppUpdateState()
    data object WaitingUserConfirmation : InAppUpdateState()
    data class SignatureConflict(
        val apkFile: File,
        val message: String,
        val exportedFileName: String?,
    ) : InAppUpdateState()

    data class Success(val message: String) : InAppUpdateState()
    data class Error(
        val message: String,
        val apkFile: File? = null,
        val canTryFileProvider: Boolean = false,
    ) : InAppUpdateState()
}

data class ApkCompatibilityResult(
    val isValid: Boolean,
    val errorReasonAr: String = "",
    val errorReasonEn: String = "",
    val isSignatureMismatch: Boolean = false,
    val archiveVersionName: String = "",
    val archiveVersionCode: Long = 0L,
)

object InAppUpdateManager {
    private val _state = MutableStateFlow<InAppUpdateState>(InAppUpdateState.Idle)
    val state: StateFlow<InAppUpdateState> = _state.asStateFlow()

    @Volatile
    private var activeIsArabic: Boolean = true

    @Volatile
    private var activeApkFile: File? = null

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun reset() {
        _state.value = InAppUpdateState.Idle
    }

    fun isZipMagicValid(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && // 'P'
            bytes[1] == 0x4B.toByte() && // 'K'
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    fun evaluateArchiveMetadata(
        expectedPackageName: String,
        archivePackageName: String?,
        currentVersionCode: Long,
        archiveVersionCode: Long,
        archiveVersionName: String?,
        installedCertDigests: Set<String>,
        archiveCertDigests: Set<String>,
        archiveAbis: Set<String>,
        deviceAbis: List<String>,
    ): ApkCompatibilityResult {
        if (archivePackageName.isNullOrBlank()) {
            return ApkCompatibilityResult(
                isValid = false,
                errorReasonAr = "تعذر قراءة بيانات الحزمة؛ قد يكون الملف غير مكتمل أو تالفاً.",
                errorReasonEn = "Could not parse APK manifest; file may be incomplete or corrupted.",
            )
        }
        if (archivePackageName != expectedPackageName) {
            return ApkCompatibilityResult(
                isValid = false,
                errorReasonAr = "معرّف الحزمة ($archivePackageName) لا يطابق تطبيق Plexo المثبت.",
                errorReasonEn = "Package ID ($archivePackageName) does not match installed Plexo.",
            )
        }
        if (currentVersionCode > 0 && archiveVersionCode > 0 && archiveVersionCode < currentVersionCode) {
            return ApkCompatibilityResult(
                isValid = false,
                errorReasonAr = "لا يمكن تثبيت إصدار أقدم (Build $archiveVersionCode) فوق الإصدار المثبت حالياً (Build $currentVersionCode).",
                errorReasonEn = "Cannot downgrade from Build $currentVersionCode to Build $archiveVersionCode.",
                archiveVersionName = archiveVersionName.orEmpty(),
                archiveVersionCode = archiveVersionCode,
            )
        }
        if (archiveAbis.isNotEmpty() && deviceAbis.isNotEmpty() && archiveAbis.none { it in deviceAbis }) {
            return ApkCompatibilityResult(
                isValid = false,
                errorReasonAr = "ملف التحديث مخصص لمعمارية (${archiveAbis.joinToString()}) ولا يدعم معمارية جهازك (${deviceAbis.firstOrNull().orEmpty()}).",
                errorReasonEn = "Update ABI (${archiveAbis.joinToString()}) does not match device ABIs (${deviceAbis.joinToString()}).",
                archiveVersionName = archiveVersionName.orEmpty(),
                archiveVersionCode = archiveVersionCode,
            )
        }
        val certMismatch = installedCertDigests.isNotEmpty() &&
            archiveCertDigests.isNotEmpty() &&
            installedCertDigests.none { it in archiveCertDigests }
        if (certMismatch) {
            return ApkCompatibilityResult(
                isValid = false,
                isSignatureMismatch = true,
                errorReasonAr = "التوقيع الرقمي للتحديث يختلف عن توقيع النسخة المثبتة حالياً، ولذلك يرفض النظام تثبيته مباشرة (لا يمكن تثبيت الحزمة).",
                errorReasonEn = "Signing certificate differs from currently installed build (package conflict).",
                archiveVersionName = archiveVersionName.orEmpty(),
                archiveVersionCode = archiveVersionCode,
            )
        }
        return ApkCompatibilityResult(
            isValid = true,
            archiveVersionName = archiveVersionName.orEmpty(),
            archiveVersionCode = archiveVersionCode,
        )
    }

    suspend fun downloadAndInstall(
        context: Context,
        updateInfo: AppUpdateInfo,
        isArabic: Boolean,
    ) = withContext(Dispatchers.IO) {
        activeIsArabic = isArabic
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetApk = File(updatesDir, "plexo-update.apk")
        val tempApk = File(updatesDir, "plexo-update.apk.tmp")

        val urlsToTry = listOfNotNull(
            updateInfo.downloadUrl.takeIf { it.startsWith("http") },
            QrSyncManager.OFFICIAL_APP_DOWNLOAD_URL.takeIf { it != updateInfo.downloadUrl },
        ).distinct()

        var downloadedFile: File? = null
        var lastError: String? = null

        for (url in urlsToTry) {
            _state.value = InAppUpdateState.Downloading(progress = 0f, downloadedBytes = 0L, totalBytes = 0L)
            val attempt = streamApkToFile(url, tempApk, targetApk)
            if (attempt.isSuccess) {
                downloadedFile = attempt.getOrNull()
                if (downloadedFile != null) {
                    val quickAbis = extractArchiveAbis(downloadedFile)
                    val deviceAbis = runCatching { Build.SUPPORTED_ABIS?.toList() }.getOrNull().orEmpty()
                    if (quickAbis.isNotEmpty() && deviceAbis.isNotEmpty() && quickAbis.none { it in deviceAbis } &&
                        url != QrSyncManager.OFFICIAL_APP_DOWNLOAD_URL
                    ) {
                        lastError = if (isArabic) "معمارية الملف غير متطابقة، جارٍ تجربة الملف الشامل..." else "ABI mismatch, trying universal APK..."
                        downloadedFile = null
                        continue
                    }
                    break
                }
            } else {
                lastError = attempt.exceptionOrNull()?.localizedMessage
            }
        }

        val apkFile = downloadedFile
        if (apkFile == null || !apkFile.exists()) {
            _state.value = InAppUpdateState.Error(
                message = lastError ?: if (isArabic) {
                    "تعذر تحميل ملف التحديث من الخادم. تأكد من الاتصال بالإنترنت وحاول مجدداً."
                } else {
                    "Failed to download update package. Please check your connection and retry."
                },
            )
            return@withContext
        }

        _state.value = InAppUpdateState.Verifying
        val validation = verifyApkFileOnDevice(context, apkFile)
        if (!validation.isValid) {
            if (validation.isSignatureMismatch) {
                val exportedName = exportApkToDownloads(context, apkFile)
                activeApkFile = apkFile
                _state.value = InAppUpdateState.SignatureConflict(
                    apkFile = apkFile,
                    message = validation.errorReasonAr.takeIf { isArabic } ?: validation.errorReasonEn,
                    exportedFileName = exportedName,
                )
            } else {
                _state.value = InAppUpdateState.Error(
                    message = if (isArabic) validation.errorReasonAr else validation.errorReasonEn,
                    apkFile = apkFile,
                    canTryFileProvider = false,
                )
            }
            return@withContext
        }

        activeApkFile = apkFile
        installVerifiedApk(
            context = context,
            apkFile = apkFile,
            versionName = validation.archiveVersionName.ifBlank { updateInfo.latestVersionName },
            versionCode = validation.archiveVersionCode,
            isArabic = isArabic,
        )
    }

    private fun streamApkToFile(
        url: String,
        tempApk: File,
        targetApk: File,
    ): Result<File> = runCatching {
        if (tempApk.exists()) tempApk.delete()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Plexo-Android-App")
            .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            .get()
            .build()

        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty response body")
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                throw IllegalStateException("Server returned HTML page instead of APK")
            }
            val totalBytes = body.contentLength().coerceAtLeast(0L)
            var downloadedBytes = 0L
            val headerBytes = ByteArray(4)
            var headerLen = 0

            body.byteStream().use { input ->
                FileOutputStream(tempApk).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var lastEmitMs = 0L
                    while (input.read(buffer).also { read = it } != -1) {
                        if (headerLen < 4) {
                            val toCopy = minOf(4 - headerLen, read)
                            System.arraycopy(buffer, 0, headerBytes, headerLen, toCopy)
                            headerLen += toCopy
                            if (headerLen == 4 && !isZipMagicValid(headerBytes)) {
                                throw IllegalStateException("Downloaded file is not a valid Android APK")
                            }
                        }
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 100L) {
                            lastEmitMs = now
                            val progress = if (totalBytes > 0L) {
                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            _state.value = InAppUpdateState.Downloading(progress, downloadedBytes, totalBytes)
                        }
                    }
                    output.fd.sync()
                }
            }

            if (downloadedBytes < 500_000L || !isZipMagicValid(headerBytes)) {
                tempApk.delete()
                throw IllegalStateException("Downloaded APK is incomplete ($downloadedBytes bytes)")
            }
            if (totalBytes > 0L && downloadedBytes < totalBytes) {
                tempApk.delete()
                throw IllegalStateException("Download interrupted ($downloadedBytes / $totalBytes bytes)")
            }
            if (targetApk.exists()) targetApk.delete()
            if (!tempApk.renameTo(targetApk)) {
                tempApk.copyTo(targetApk, overwrite = true)
                tempApk.delete()
            }
            _state.value = InAppUpdateState.Downloading(1f, downloadedBytes, maxOf(totalBytes, downloadedBytes))
            targetApk
        }
    }

    private fun verifyApkFileOnDevice(context: Context, apkFile: File): ApkCompatibilityResult {
        val header = ByteArray(4)
        val headerRead = runCatching {
            apkFile.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        if (headerRead < 4 || !isZipMagicValid(header)) {
            return ApkCompatibilityResult(
                isValid = false,
                errorReasonAr = "ملف التحديث المحمّل غير صالح أو غير مكتمل.",
                errorReasonEn = "Downloaded APK header is invalid.",
            )
        }

        val pm = context.packageManager
        val archiveInfo = readPackageArchiveInfo(pm, apkFile.absolutePath)
        val installedInfo = readInstalledPackageInfo(pm, context.packageName)

        val currentVersionCode = installedInfo?.let { extractVersionCode(it) } ?: 0L
        val archiveVersionCode = archiveInfo?.let { extractVersionCode(it) } ?: 0L
        val installedCerts = installedInfo?.let { extractCertSha256Set(it) }.orEmpty()
        val archiveCerts = archiveInfo?.let { extractCertSha256Set(it) }.orEmpty()
        val archiveAbis = extractArchiveAbis(apkFile)
        val deviceAbis = runCatching { Build.SUPPORTED_ABIS?.toList() }.getOrNull().orEmpty()

        return evaluateArchiveMetadata(
            expectedPackageName = context.packageName,
            archivePackageName = archiveInfo?.packageName,
            currentVersionCode = currentVersionCode,
            archiveVersionCode = archiveVersionCode,
            archiveVersionName = archiveInfo?.versionName,
            installedCertDigests = installedCerts,
            archiveCertDigests = archiveCerts,
            archiveAbis = archiveAbis,
            deviceAbis = deviceAbis,
        )
    }

    fun installVerifiedApk(
        context: Context,
        apkFile: File,
        versionName: String = "",
        versionCode: Long = 0L,
        isArabic: Boolean = activeIsArabic,
    ) {
        activeIsArabic = isArabic
        activeApkFile = apkFile

        if (!apkFile.exists()) {
            _state.value = InAppUpdateState.Error(
                message = if (isArabic) "لم يتم العثور على ملف التحديث المحمّل." else "Downloaded APK file not found.",
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _state.value = InAppUpdateState.NeedsInstallPermission(
                apkFile = apkFile,
                versionName = versionName,
                versionCode = versionCode,
            )
            return
        }

        _state.value = InAppUpdateState.Installing
        runCatching {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)
            session.use { s ->
                apkFile.inputStream().use { input ->
                    s.openWrite("plexo_update.apk", 0, apkFile.length()).use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                        s.fsync(output)
                    }
                }
                val callbackIntent = Intent(context, AppUpdateInstallReceiver::class.java).apply {
                    action = AppUpdateInstallReceiver.ACTION_INSTALL_RESULT
                }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
                s.commit(pendingIntent.intentSender)
            }
        }.onFailure { err ->
            if (err is SecurityException && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                _state.value = InAppUpdateState.NeedsInstallPermission(
                    apkFile = apkFile,
                    versionName = versionName,
                    versionCode = versionCode,
                )
            } else {
                // Fallback automatically to FileProvider ACTION_VIEW if PackageInstaller session threw
                val launched = launchFileProviderInstall(context, apkFile)
                if (launched) {
                    _state.value = InAppUpdateState.WaitingUserConfirmation
                } else {
                    _state.value = InAppUpdateState.Error(
                        message = if (isArabic) {
                            "تعذر تشغيل مثبت النظام: ${err.localizedMessage.orEmpty()}"
                        } else {
                            "System installer error: ${err.localizedMessage.orEmpty()}"
                        },
                        apkFile = apkFile,
                        canTryFileProvider = true,
                    )
                }
            }
        }
    }

    fun onResumeCheckPermission(context: Context) {
        val current = _state.value
        if (current is InAppUpdateState.NeedsInstallPermission) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
                installVerifiedApk(
                    context = context,
                    apkFile = current.apkFile,
                    versionName = current.versionName,
                    versionCode = current.versionCode,
                    isArabic = activeIsArabic,
                )
            }
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchFileProviderInstall(context: Context, apkFile: File? = activeApkFile): Boolean {
        val target = apkFile ?: return false
        if (!target.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            _state.value = InAppUpdateState.WaitingUserConfirmation
            true
        }.getOrDefault(false)
    }

    fun requestUninstallConflictingApp(context: Context) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun exportApkToDownloads(context: Context, apkFile: File): String? {
        if (!apkFile.exists()) return null
        val fileName = "Plexo-latest-update.apk"
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                resolver.openOutputStream(itemUri)?.use { out ->
                    apkFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                "Downloads/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (dlDir != null && (dlDir.exists() || dlDir.mkdirs())) {
                    val out = File(dlDir, fileName)
                    apkFile.copyTo(out, overwrite = true)
                    out.absolutePath
                } else null
            }
        }.getOrNull()
    }

    internal fun notifyPendingUserAction() {
        _state.value = InAppUpdateState.WaitingUserConfirmation
    }

    internal fun notifyInstallSuccess() {
        _state.value = InAppUpdateState.Success(
            message = if (activeIsArabic) "تم تثبيت التحديث بنجاح!" else "Update installed successfully!",
        )
    }

    internal fun notifyInstallFailure(status: Int, rawMessage: String) {
        val isAr = activeIsArabic
        val apk = activeApkFile
        val lowerMsg = rawMessage.lowercase()

        if (status == PackageInstaller.STATUS_FAILURE_CONFLICT ||
            lowerMsg.contains("incompatible") ||
            lowerMsg.contains("signature") ||
            lowerMsg.contains("signatures do not match")
        ) {
            _state.value = if (apk != null) {
                InAppUpdateState.SignatureConflict(
                    apkFile = apk,
                    message = if (isAr) {
                        "تعارض في توقيع الحزمة مع النسخة المثبتة حالياً. احفظ الملف في التنزيلات ثم أزل النسخة القديمة وثبّت التحديث."
                    } else {
                        "Package signature conflicts with the installed version. Uninstall the old build, then install the saved update."
                    },
                    exportedFileName = null,
                )
            } else {
                InAppUpdateState.Error(
                    message = if (isAr) "تعارض في توقيع الحزمة ($rawMessage)." else "Package signature conflict ($rawMessage).",
                )
            }
            return
        }

        val friendlyMsg = when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> if (isAr) {
                "تم إلغاء تثبيت التحديث من قبل المستخدم."
            } else {
                "Update installation was cancelled."
            }
            PackageInstaller.STATUS_FAILURE_STORAGE -> if (isAr) {
                "مساحة التخزين غير كافية لتثبيت التحديث."
            } else {
                "Insufficient storage space to install the update."
            }
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> if (isAr) {
                "الحزمة غير متوافقة مع الجهاز أو الإصدار المثبت حالياً أقدم/أحدث ($rawMessage)."
            } else {
                "Package is incompatible with this device or version ($rawMessage)."
            }
            PackageInstaller.STATUS_FAILURE_INVALID -> if (isAr) {
                "ملف التحديث تالف أو غير مكتمل ($rawMessage)."
            } else {
                "Update APK is invalid or corrupted ($rawMessage)."
            }
            else -> if (isAr) {
                "تعذر تثبيت التحديث (${rawMessage.ifBlank { "رمز $status" }})."
            } else {
                "Failed to install update (${rawMessage.ifBlank { "status $status" }})."
            }
        }

        _state.value = InAppUpdateState.Error(
            message = friendlyMsg,
            apkFile = apk,
            canTryFileProvider = apk != null && status != PackageInstaller.STATUS_FAILURE_ABORTED,
        )
    }

    @Suppress("DEPRECATION")
    private fun readPackageArchiveInfo(pm: PackageManager, path: String): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageArchiveInfo(path, PackageManager.GET_SIGNING_CERTIFICATES)
                ?: pm.getPackageArchiveInfo(path, PackageManager.GET_SIGNATURES)
        } else {
            pm.getPackageArchiveInfo(path, PackageManager.GET_SIGNATURES)
        }
    }

    @Suppress("DEPRECATION")
    private fun readInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
        }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun extractVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractCertSha256Set(info: PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners ?: info.signatures
        } else {
            info.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return sigs.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun extractArchiveAbis(apkFile: File): Set<String> = runCatching {
        ZipFile(apkFile).use { zip ->
            val abis = linkedSetOf<String>()
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val name = entries.nextElement().name
                if (name.startsWith("lib/") && name.endsWith(".so")) {
                    val parts = name.split('/')
                    if (parts.size >= 3 && parts[1].isNotBlank()) {
                        abis += parts[1]
                    }
                }
            }
            abis
        }
    }.getOrDefault(emptySet())
}
