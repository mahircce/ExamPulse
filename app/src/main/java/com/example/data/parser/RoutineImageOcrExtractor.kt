package com.example.data.parser

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max

data class OcrScanResult(
    val reconstructedText: String,
    val drafts: List<ParsedExamDraft>
)

/**
 * 100% offline on-device OCR extractor powered by bundled ML Kit Text Recognition.
 * Reconstructs tabular exam routine photos row-by-row using bounding-box vertical alignment,
 * then parses subjects, dates, start times, course codes, and rooms with RoutineParser.
 */
object RoutineImageOcrExtractor {

    suspend fun scanFromUri(context: Context, uri: Uri): OcrScanResult = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, uri)
        recognizeAndParse(image)
    }

    suspend fun scanFromFile(context: Context, filePath: String): OcrScanResult = withContext(Dispatchers.IO) {
        val uri = Uri.fromFile(File(filePath))
        val image = InputImage.fromFilePath(context, uri)
        recognizeAndParse(image)
    }

    private suspend fun recognizeAndParse(image: InputImage): OcrScanResult {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val visionText: Text = try {
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                    .addOnFailureListener { error ->
                        if (cont.isActive) cont.resumeWithException(error)
                    }
            }
        } finally {
            recognizer.close()
        }

        val reconstructed = reconstructTableRows(visionText)
        val parsed = RoutineParser.parseText(reconstructed).ifEmpty {
            // Fallback to raw ML Kit block ordering if row clustering missed multi-line cells
            RoutineParser.parseText(visionText.text)
        }
        return OcrScanResult(
            reconstructedText = reconstructed.ifBlank { visionText.text },
            drafts = parsed
        )
    }

    private data class PositionedLine(
        val text: String,
        val left: Int,
        val centerY: Int,
        val height: Int
    )

    /**
     * Groups ML Kit text lines sharing roughly the same horizontal band into single table rows,
     * ordering cells left-to-right so "Date | Time | Course Code | Subject | Room" aligns cleanly.
     */
    private fun reconstructTableRows(visionText: Text): String {
        val lines = mutableListOf<PositionedLine>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox
                val clean = line.text.trim()
                if (clean.isNotEmpty() && box != null) {
                    lines.add(
                        PositionedLine(
                            text = clean,
                            left = box.left,
                            centerY = (box.top + box.bottom) / 2,
                            height = max(12, box.height())
                        )
                    )
                }
            }
        }

        if (lines.isEmpty()) return visionText.text

        lines.sortBy { it.centerY }

        val rows = mutableListOf<MutableList<PositionedLine>>()
        for (line in lines) {
            val matchingRow = rows.lastOrNull()?.let { lastRow ->
                val avgY = lastRow.map { it.centerY }.average()
                val avgH = lastRow.map { it.height }.average()
                val tolerance = max(18.0, avgH * 0.72)
                if (abs(line.centerY - avgY) <= tolerance) lastRow else null
            }
            if (matchingRow != null) {
                matchingRow.add(line)
            } else {
                rows.add(mutableListOf(line))
            }
        }

        return rows.joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString(" | ") { it.text }
        }
    }
}
