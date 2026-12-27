package com.appzx.manager.ui.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.content.FileProvider
import com.appzx.manager.data.AppListExporter
import com.appzx.manager.data.ExportConfig
import com.appzx.manager.data.ExportFormat
import com.appzx.manager.data.ExportMetadata
import com.appzx.manager.data.ExportResult
import com.appzx.manager.data.InstalledAppInfo
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale

data class CreateExportDocumentRequest(
    val fileName: String,
    val mimeType: String
)

class CreateExportDocumentContract :
    ActivityResultContract<CreateExportDocumentRequest, Uri?>() {

    override fun createIntent(context: Context, input: CreateExportDocumentRequest): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType
            putExtra(Intent.EXTRA_TITLE, input.fileName)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return intent?.data?.takeIf { resultCode == android.app.Activity.RESULT_OK }
    }
}

enum class ShareTextOutcome {
    SHARED_AS_TEXT,
    FALLBACK_TO_FILE,
    FAILED
}

object ExportFileHelper {

    private const val EXPORTS_DIR = "exports"
    private const val MAX_INLINE_TEXT_BYTES = 200_000
    private val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun toUtf8Bytes(result: ExportResult): ByteArray {
        val body = result.content.toByteArray(StandardCharsets.UTF_8)
        if (!result.includeUtf8Bom) return body
        return ByteArray(utf8Bom.size + body.size).also { out ->
            System.arraycopy(utf8Bom, 0, out, 0, utf8Bom.size)
            System.arraycopy(body, 0, out, utf8Bom.size, body.size)
        }
    }

    fun buildExportBytes(
        result: ExportResult,
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata
    ): ByteArray {
        return if (config.format == ExportFormat.PDF) {
            val report = AppListExporter.buildPdfReport(apps, config, metadata)
            PdfExportGenerator.generateBytes(report, config.pdfTheme)
        } else {
            toUtf8Bytes(result)
        }
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> =
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Não foi possível abrir o arquivo de destino.")
            stream.use { output ->
                output.write(bytes)
                output.flush()
            }
        }

    fun writeExportToUri(context: Context, uri: Uri, result: ExportResult): Result<Unit> =
        writeBytesToUri(context, uri, toUtf8Bytes(result))

    fun createShareableFileUri(
        context: Context,
        fileName: String,
        bytes: ByteArray
    ): Result<Uri> =
        runCatching {
            val dir = File(context.cacheDir, EXPORTS_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { old -> runCatching { old.delete() } }
            } else if (!dir.mkdirs()) {
                error("Não foi possível criar a pasta temporária de exportação.")
            }

            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = File(dir, safeName)
            file.outputStream().use { output ->
                output.write(bytes)
                output.flush()
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }

    fun createShareableFileUri(context: Context, result: ExportResult): Result<Uri> =
        createShareableFileUri(context, result.fileName, toUtf8Bytes(result))

    fun shareFileUri(
        context: Context,
        uri: Uri,
        fileName: String,
        mimeType: String
    ): Result<Unit> = runCatching {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartilhar lista de apps").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    fun shareAsFile(context: Context, result: ExportResult): Result<Unit> =
        createShareableFileUri(context, result).mapCatching { uri ->
            shareFileUri(context, uri, result.fileName, result.mimeType).getOrThrow()
        }

    fun shareAsText(context: Context, result: ExportResult): ShareTextOutcome {
        if (result.byteSize > MAX_INLINE_TEXT_BYTES) {
            return if (shareAsFile(context, result).isSuccess) {
                ShareTextOutcome.FALLBACK_TO_FILE
            } else {
                ShareTextOutcome.FAILED
            }
        }

        val shared = runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, result.fileName)
                putExtra(Intent.EXTRA_TEXT, result.content)
            }
            context.startActivity(Intent.createChooser(intent, "Enviar lista como texto"))
        }

        if (shared.isSuccess) return ShareTextOutcome.SHARED_AS_TEXT

        return if (shareAsFile(context, result).isSuccess) {
            ShareTextOutcome.FALLBACK_TO_FILE
        } else {
            ShareTextOutcome.FAILED
        }
    }

    fun copyToClipboard(context: Context, result: ExportResult): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            val clip = ClipData.newPlainText(result.fileName, result.content)
            clipboard.setPrimaryClip(clip)
            true
        }.getOrDefault(false)
    }

    fun deviceDisplayLabel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val prettyManufacturer = manufacturer.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
        val deviceName = when {
            model.isEmpty() -> prettyManufacturer
            manufacturer.isEmpty() -> model
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$prettyManufacturer $model"
        }
        val androidVersion = Build.VERSION.RELEASE.orEmpty().trim()
        return buildString {
            append(deviceName.ifBlank { "Android" })
            if (androidVersion.isNotBlank()) {
                append(" (Android ")
                append(androidVersion)
                append(")")
            }
        }
    }
}
