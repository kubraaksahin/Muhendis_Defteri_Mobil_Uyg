package com.kubra.basemaster.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ScannedPdfDocument(
    val id: String,
    val fileName: String,
    val filePath: String,
    val pageCount: Int,
    val createdAt: String,
    val extractedText: String = "",
    val detectedNumbers: List<String> = emptyList()
)

object PdfScannerEngine {

    private const val PREFS_NAME = "scanned_pdfs_storage"
    private const val KEY_DOCS_JSON = "saved_scanned_docs_json"

    /**
     * Kamera + galeri destekli, hem JPEG hem çok sayfalı PDF çıktısı üreten
     * ML Kit Document Scanner istemcisini yapılandırır.
     */
    fun createScannerClient(maxPages: Int = 10): GmsDocumentScanner {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(maxPages)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        return GmsDocumentScanning.getClient(options)
    }

    /**
     * Tarayıcıdan dönen geçici PDF Uri'sini uygulamanın kalıcı klasörüne kaydeder.
     */
    fun savePdfToAppStorage(context: Context, sourcePdfUri: Uri): File {
        val scansDir = File(context.filesDir, "scanned_pdfs").apply {
            if (!exists()) mkdirs()
        }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val targetFile = File(scansDir, "MuhendisDefteri_$timestamp.pdf")

        context.contentResolver.openInputStream(sourcePdfUri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }
        return targetFile
    }

    /**
     * Taranan PDF listesini (isim, dosya yolu, OCR metni ve sayılar dahil) kalıcı olarak kaydeder.
     */
    fun saveScannedDocs(context: Context, docs: List<ScannedPdfDocument>) {
        val arr = JSONArray()
        docs.forEach { doc ->
            val numbersArr = JSONArray().apply {
                doc.detectedNumbers.forEach { put(it) }
            }
            val obj = JSONObject().apply {
                put("id", doc.id)
                put("fileName", doc.fileName)
                put("filePath", doc.filePath)
                put("pageCount", doc.pageCount)
                put("createdAt", doc.createdAt)
                put("extractedText", doc.extractedText)
                put("detectedNumbers", numbersArr)
            }
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DOCS_JSON, arr.toString())
            .apply()
    }

    /**
     * Uygulama açıldığında kaydedilmiş PDF belgelerini geri yükler ve silinmiş dosyaları ayıklar.
     */
    fun loadScannedDocs(context: Context): List<ScannedPdfDocument> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DOCS_JSON, null) ?: return emptyList()

        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val path = obj.optString("filePath", "")
                if (path.isBlank() || !File(path).exists()) return@mapNotNull null

                val numsJson = obj.optJSONArray("detectedNumbers")
                val nums = if (numsJson != null) {
                    (0 until numsJson.length()).mapNotNull { idx -> numsJson.optString(idx) }
                } else {
                    emptyList()
                }

                ScannedPdfDocument(
                    id = obj.optString("id", ""),
                    fileName = obj.optString("fileName", File(path).name),
                    filePath = path,
                    pageCount = obj.optInt("pageCount", 1),
                    createdAt = obj.optString("createdAt", ""),
                    extractedText = obj.optString("extractedText", ""),
                    detectedNumbers = nums
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Diskteki PDF dosyasının adını güvenli şekilde değiştirir ve güncel belge nesnesini döndürür.
     */
    fun renameScannedPdf(doc: ScannedPdfDocument, rawNewName: String): ScannedPdfDocument? {
        val sanitized = rawNewName
            .trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .trim()

        if (sanitized.isEmpty()) return null

        val finalName = "$sanitized.pdf"
        val oldFile = File(doc.filePath)
        if (!oldFile.exists()) return null

        val parentDir = oldFile.parentFile ?: return null
        val newFile = File(parentDir, finalName)

        if (oldFile.absolutePath == newFile.absolutePath) {
            return doc.copy(fileName = finalName)
        }

        if (newFile.exists()) {
            return null
        }

        return if (oldFile.renameTo(newFile)) {
            doc.copy(
                fileName = newFile.name,
                filePath = newFile.absolutePath
            )
        } else {
            null
        }
    }

    /**
     * Diskteki PDF dosyasını siler.
     */
    fun deleteScannedPdf(doc: ScannedPdfDocument) {
        val file = File(doc.filePath)
        if (file.exists()) {
            file.delete()
        }
    }

    /**
     * Taranan sayfa görselinden AI OCR ile metin ve sayısal değerleri (Hex, Binary, Float, Decimal) ayıklar.
     */
    fun extractTextAndNumbersFromImage(
        context: Context,
        imageUri: Uri,
        onResult: (fullText: String, detectedNumbers: List<String>) -> Unit
    ) {
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val rawText = visionText.text
                    val numberRegex = Regex("""(0x[0-9A-Fa-f]+|-?\d+(\.\d+)?|[01]{4,})""")
                    val matches = numberRegex.findAll(rawText)
                        .map { it.value }
                        .distinct()
                        .take(15)
                        .toList()
                    onResult(rawText, matches)
                }
                .addOnFailureListener {
                    onResult("", emptyList())
                }
        } catch (_: Exception) {
            onResult("", emptyList())
        }
    }

    /**
     * PDF kartına tıklandığında dosyayı cihazdaki PDF görüntüleyici uygulamada açar.
     */
    fun createOpenPdfIntent(context: Context, pdfFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
        }
    }

    /**
     * Kaydedilen PDF dosyasını WhatsApp, Drive, E-posta vb. uygulamalarda paylaşmak için Intent oluşturur.
     */
    fun createSharePdfIntent(context: Context, pdfFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, pdfFile.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri(pdfFile.name, contentUri)
        }
    }
}