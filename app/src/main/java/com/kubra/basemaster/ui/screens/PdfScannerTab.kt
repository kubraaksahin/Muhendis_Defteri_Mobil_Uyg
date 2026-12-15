package com.kubra.basemaster.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.kubra.basemaster.engine.PdfScannerEngine
import com.kubra.basemaster.engine.ScannedPdfDocument
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun PdfScannerTab(
    onSendNumberToConverter: (String) -> Unit = {},
    onSendNumberToIeee754: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scannedDocs = remember { mutableStateListOf<ScannedPdfDocument>() }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var showNameDialogBeforeScan by remember { mutableStateOf(false) }
    var pdfNameInput by remember { mutableStateOf("") }
    var pendingScanName by remember { mutableStateOf<String?>(null) }

    var renamingDoc by remember { mutableStateOf<ScannedPdfDocument?>(null) }
    var renameInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val saved = PdfScannerEngine.loadScannedDocs(context)
        scannedDocs.clear()
        scannedDocs.addAll(saved)
    }

    fun persistCurrentDocs() {
        PdfScannerEngine.saveScannedDocs(context, scannedDocs.toList())
    }

    fun openPdfDocument(doc: ScannedPdfDocument) {
        val file = File(doc.filePath)
        if (!file.exists()) {
            Toast.makeText(context, "PDF dosyası bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val openIntent = PdfScannerEngine.createOpenPdfIntent(context, file)
            context.startActivity(Intent.createChooser(openIntent, "PDF Görüntüleyici Seç"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Cihazda PDF açabilecek uygulama bulunamadı.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(context, "PDF açılamadı: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun sharePdfDocument(doc: ScannedPdfDocument) {
        val file = File(doc.filePath)
        if (!file.exists()) {
            Toast.makeText(context, "Paylaşılacak PDF dosyası bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val shareIntent = PdfScannerEngine.createSharePdfIntent(context, file)
            context.startActivity(Intent.createChooser(shareIntent, "PDF Paylaş"))
        } catch (e: Exception) {
            Toast.makeText(context, "Paylaşım başlatılamadı: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    val scannerClient = remember { PdfScannerEngine.createScannerClient(maxPages = 15) }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pdfResult = scanResult?.pdf

            if (pdfResult != null) {
                val savedFile = PdfScannerEngine.savePdfToAppStorage(context, pdfResult.uri)
                val now = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
                val docId = UUID.randomUUID().toString()

                val baseDoc = ScannedPdfDocument(
                    id = docId,
                    fileName = savedFile.name,
                    filePath = savedFile.absolutePath,
                    pageCount = pdfResult.pageCount,
                    createdAt = now,
                    extractedText = "",
                    detectedNumbers = emptyList()
                )

                val requestedName = pendingScanName?.trim().orEmpty()
                val finalDoc = if (requestedName.isNotEmpty()) {
                    PdfScannerEngine.renameScannedPdf(baseDoc, requestedName) ?: baseDoc
                } else {
                    baseDoc
                }
                pendingScanName = null

                scannedDocs.add(0, finalDoc)
                persistCurrentDocs()
                statusMessage = "PDF kaydedildi: ${finalDoc.fileName}"
            }
        } else {
            pendingScanName = null
        }
    }

    fun startScanWithOptionalName(customName: String?) {
        val targetActivity = activity ?: return
        pendingScanName = customName?.trim()?.takeIf { it.isNotEmpty() }
        scannerClient.getStartScanIntent(targetActivity)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(
                    IntentSenderRequest.Builder(intentSender).build()
                )
            }
            .addOnFailureListener { e ->
                pendingScanName = null
                statusMessage = "Tarayıcı başlatılamadı: ${e.localizedMessage}"
            }
    }

    if (showNameDialogBeforeScan) {
        val defaultStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        AlertDialog(
            onDismissRequest = { showNameDialogBeforeScan = false },
            title = { Text("PDF Adı Ver") },
            text = {
                OutlinedTextField(
                    value = pdfNameInput,
                    onValueChange = { pdfNameInput = it },
                    label = { Text("Dosya Adı (.pdf otomatik eklenir)") },
                    placeholder = { Text("Tarama_$defaultStamp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = pdfNameInput.trim().ifEmpty { "Tarama_$defaultStamp" }
                        showNameDialogBeforeScan = false
                        startScanWithOptionalName(chosen)
                    }
                ) {
                    Text("Taramaya Başla")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNameDialogBeforeScan = false
                        startScanWithOptionalName(null)
                    }
                ) {
                    Text("Varsayılan Adla Tara")
                }
            }
        )
    }

    renamingDoc?.let { targetDoc ->
        AlertDialog(
            onDismissRequest = { renamingDoc = null },
            title = { Text("PDF Dosya Adını Düzenle") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Yeni Dosya Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedDoc = PdfScannerEngine.renameScannedPdf(targetDoc, renameInput)
                        if (updatedDoc != null) {
                            val idx = scannedDocs.indexOfFirst { it.id == targetDoc.id }
                            if (idx != -1) {
                                scannedDocs[idx] = updatedDoc
                                persistCurrentDocs()
                            }
                            statusMessage = "Dosya adı güncellendi: ${updatedDoc.fileName}"
                            renamingDoc = null
                        } else {
                            Toast.makeText(
                                context,
                                "Geçersiz ad veya bu isimde bir dosya zaten var.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingDoc = null }) {
                    Text("İptal")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Belge Tarayıcı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Notları, devre şemalarını veya sınav sorularını tarayıp çok sayfalı PDF oluşturun.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            if (activity != null) {
                                pdfNameInput = ""
                                showNameDialogBeforeScan = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Belge Tara ve PDF Oluştur")
                    }
                    statusMessage?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        items(scannedDocs, key = { it.id }) { doc ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openPdfDocument(doc) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = "PDF Aç",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.fileName,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.pageCount} Sayfa • ${doc.createdAt} • Açmak için dokun",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                renameInput = doc.fileName.removeSuffix(".pdf").removeSuffix(".PDF")
                                renamingDoc = doc
                            }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Adı Düzenle")
                        }
                        IconButton(
                            onClick = { sharePdfDocument(doc) }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "PDF Paylaş")
                        }
                        IconButton(
                            onClick = {
                                PdfScannerEngine.deleteScannedPdf(doc)
                                scannedDocs.remove(doc)
                                persistCurrentDocs()
                                statusMessage = "PDF silindi: ${doc.fileName}"
                            }
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "PDF Sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}