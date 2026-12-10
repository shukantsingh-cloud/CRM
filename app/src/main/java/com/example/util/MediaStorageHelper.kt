package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

data class StoredFileResult(
    val absolutePath: String,
    val originalName: String,
    val fileExtension: String,
    val sizeBytes: Long
)

object MediaStorageHelper {
    private const val UPLOADS_DIR = "uploads"
    const val MAX_PHOTO_BYTES = 10L * 1024L * 1024L      // 10 MB
    const val MAX_DOC_BYTES = 25L * 1024L * 1024L        // 25 MB
    const val MAX_VIDEO_BYTES = 50L * 1024L * 1024L      // 50 MB

    fun uploadsDirectory(context: Context): File {
        val dir = File(context.filesDir, UPLOADS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Copies a user-selected document/photo/video/audio URI into app-private uploads/
     * with path confinement validation and size enforcement.
     */
    suspend fun copyUriToUploads(
        context: Context,
        uri: Uri,
        prefix: String,
        fallbackExt: String,
        maxBytes: Long
    ): Result<StoredFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            val originalName = queryDisplayName(context, uri) ?: "${prefix}_${System.currentTimeMillis()}.$fallbackExt"
            val ext = originalName.substringAfterLast('.', fallbackExt)
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .ifBlank { fallbackExt }
            val safeFileName = "${prefix}_${UUID.randomUUID().toString().take(8)}.$ext"
            val baseDir = uploadsDirectory(context)
            val destFile = File(baseDir, safeFileName)
            val canonicalBase = baseDir.canonicalPath + File.separator
            if (!destFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid file destination path.")
            }

            var copiedBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        copiedBytes += read
                        if (copiedBytes > maxBytes) {
                            destFile.delete()
                            throw IllegalArgumentException(
                                "File exceeds limit of ${maxBytes / (1024 * 1024)} MB."
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: throw IllegalStateException("Unable to read selected file.")

            StoredFileResult(
                absolutePath = destFile.absolutePath,
                originalName = originalName,
                fileExtension = ext,
                sizeBytes = copiedBytes
            )
        }
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    fun isConfinedUploadFile(context: Context, path: String?): File? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        val base = uploadsDirectory(context).canonicalPath + File.separator
        return if (file.exists() && file.canonicalPath.startsWith(base)) file else null
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(viewIntent)
        }.onFailure {
            shareFile(context, file, mimeType, "Open or Share ${file.name}")
        }
    }

    fun guessMimeType(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "dwg" -> "application/acad"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "m4a", "aac" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "zip" -> "application/zip"
        else -> "*/*"
    }
}

object LocationHelper {
    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Pair<Double, Double>? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val current = suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
            val cts = CancellationTokenSource()
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (cont.isActive) {
                        cont.resume(loc?.let { it.latitude to it.longitude })
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
            cont.invokeOnCancellation { cts.cancel() }
        }
        if (current != null) return current
        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { loc ->
                    if (cont.isActive) cont.resume(loc?.let { it.latitude to it.longitude })
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }
}

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    fun startRecording(): Result<File> = runCatching {
        stopAndRelease()
        val outFile = File(
            MediaStorageHelper.uploadsDirectory(context),
            "voice_${UUID.randomUUID().toString().take(8)}.m4a"
        )
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(96000)
        mr.setAudioSamplingRate(44100)
        mr.setOutputFile(outFile.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        activeFile = outFile
        outFile
    }

    fun stopRecording(): File? {
        val finished = activeFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
            finished?.delete()
            stopAndRelease()
            return null
        }
        stopAndRelease()
        return finished?.takeIf { it.exists() && it.length() > 0L }
    }

    fun stopAndRelease() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        activeFile = null
    }
}

class AudioPlayerController {
    private var player: MediaPlayer? = null
    var currentPath: String? = null
        private set

    fun togglePlay(path: String, onCompletion: () -> Unit): Boolean {
        if (currentPath == path && player?.isPlaying == true) {
            stop()
            return false
        }
        stop()
        return runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    stop()
                    onCompletion()
                }
                prepare()
                start()
            }
            player = mp
            currentPath = path
            true
        }.getOrElse {
            stop()
            false
        }
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        currentPath = null
    }
}

object ConnectivityObserver {
    fun observeIsOnline(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }
        fun currentState(): Boolean {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        trySend(currentState())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(currentState()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, callback) }
        awaitClose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }
}
