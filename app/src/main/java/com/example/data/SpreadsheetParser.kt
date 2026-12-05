package com.example.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale
import java.util.zip.ZipInputStream

data class ParsedRow(
    val colA: String,
    val colB: String,
    val colC: String
)

data class ParsedFileResult(
    val fileName: String,
    val fileSizeBytes: Long,
    val rows: List<ParsedRow>
)

data class DeduplicationOutcome(
    val newRecords: List<StoredRecord>,
    val totalRows: Int,
    val acceptedCount: Int,
    val duplicateCount: Int,
    val invalidCount: Int
)

object SpreadsheetParser {

    fun parseUri(contentResolver: ContentResolver, uri: Uri): Result<ParsedFileResult> = runCatching {
        val (name, size) = queryFileMeta(contentResolver, uri)
        val lowerName = name.lowercase(Locale.US)
        val inputStream = contentResolver.openInputStream(uri)
            ?: error("ফাইলটি পড়া সম্ভব হয়নি।")

        val rows = inputStream.use { stream ->
            when {
                lowerName.endsWith(".xlsx") -> parseXlsx(stream)
                else -> parseDelimitedText(stream)
            }
        }
        ParsedFileResult(fileName = name, fileSizeBytes = size, rows = rows)
    }

    fun parseRawTextLines(rawText: String): List<ParsedRow> {
        return rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { parseCsvLine(it) }
            .filter { cols -> !isLikelyHeader(cols) }
            .map { cols ->
                ParsedRow(
                    colA = cols.getOrElse(0) { "" }.trim(),
                    colB = cols.getOrElse(1) { "" }.trim(),
                    colC = cols.getOrElse(2) { "" }.trim()
                )
            }
            .toList()
    }

    fun deduplicate(
        rows: List<ParsedRow>,
        existingKeys: Set<String>,
        categoryName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): DeduplicationOutcome {
        val seenKeys = existingKeys.map { normalizeKey(it) }.toMutableSet()
        val newRecords = mutableListOf<StoredRecord>()
        var duplicates = 0
        var invalid = 0

        for (row in rows) {
            val cleanKey = row.colA.trim()
            if (cleanKey.isBlank()) {
                invalid++
                continue
            }
            val normalized = normalizeKey(cleanKey)
            if (normalized in seenKeys) {
                duplicates++
            } else {
                seenKeys.add(normalized)
                newRecords.add(
                    StoredRecord(
                        key = cleanKey,
                        colB = row.colB.trim(),
                        colC = row.colC.trim(),
                        categoryName = categoryName,
                        submittedAt = nowMillis
                    )
                )
            }
        }

        return DeduplicationOutcome(
            newRecords = newRecords,
            totalRows = rows.size,
            acceptedCount = newRecords.size,
            duplicateCount = duplicates,
            invalidCount = invalid
        )
    }

    fun exportRecordsToCsv(records: List<StoredRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Title_or_Name,Note,Category")
        for (rec in records) {
            sb.append(escapeCsv(rec.key)).append(',')
            sb.append(escapeCsv(rec.colB)).append(',')
            sb.append(escapeCsv(rec.colC)).append(',')
            sb.appendLine(escapeCsv(rec.categoryName))
        }
        return sb.toString()
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "CSV/TXT"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.US, "%.1f KB", kb)
        } else {
            String.format(Locale.US, "%.2f MB", kb / 1024.0)
        }
    }

    private fun normalizeKey(key: String): String = key.trim().lowercase(Locale.US)

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun queryFileMeta(contentResolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = "submitted_file.csv"
        var size = 0L
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        return name to size
    }

    private fun parseDelimitedText(inputStream: InputStream): List<ParsedRow> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val allLines = reader.readLines().map { it.removePrefix("\uFEFF").trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<ParsedRow>()
        allLines.forEachIndexed { idx, line ->
            val cols = parseCsvLine(line)
            if (idx == 0 && isLikelyHeader(cols)) return@forEachIndexed
            result.add(
                ParsedRow(
                    colA = cols.getOrElse(0) { "" }.trim(),
                    colB = cols.getOrElse(1) { "" }.trim(),
                    colC = cols.getOrElse(2) { "" }.trim()
                )
            )
        }
        return result
    }

    private fun parseCsvLine(line: String): List<String> {
        val delimiter = when {
            line.contains('\t') && !line.contains(',') -> '\t'
            line.contains(';') && !line.contains(',') -> ';'
            line.contains('|') && !line.contains(',') -> '|'
            else -> ','
        }
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    fields.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        fields.add(current.toString())
        return fields
    }

    private fun isLikelyHeader(cols: List<String>): Boolean {
        val first = cols.firstOrNull()?.trim()?.lowercase(Locale.US) ?: return false
        return first in setOf("id", "record_id", "item_id", "sku", "code", "sl", "serial", "key")
    }

    /**
     * Lightweight pure-Kotlin .xlsx reader (OOXML Zip + sharedStrings + first worksheet XML).
     * Avoids bundling heavy Apache POI dependencies while supporting standard Excel files.
     */
    private fun parseXlsx(inputStream: InputStream): List<ParsedRow> {
        var sharedStringsXml: ByteArray? = null
        var sheetXml: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val entryName = entry.name.lowercase(Locale.US)
                when {
                    entryName == "xl/sharedstrings.xml" -> sharedStringsXml = zip.readBytes()
                    entryName == "xl/worksheets/sheet1.xml" -> sheetXml = zip.readBytes()
                    sheetXml == null && entryName.startsWith("xl/worksheets/sheet") && entryName.endsWith(".xml") -> {
                        sheetXml = zip.readBytes()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val worksheetBytes = sheetXml ?: error("Excel ফাইলে কোনো worksheet পাওয়া যায়নি।")
        val sharedStrings = sharedStringsXml?.let { parseSharedStrings(it) } ?: emptyList()
        val rawRows = parseWorksheetRows(worksheetBytes, sharedStrings)

        val result = mutableListOf<ParsedRow>()
        rawRows.forEachIndexed { idx, cols ->
            if (cols.all { it.isBlank() }) return@forEachIndexed
            if (idx == 0 && isLikelyHeader(cols)) return@forEachIndexed
            result.add(
                ParsedRow(
                    colA = cols.getOrElse(0) { "" }.trim(),
                    colB = cols.getOrElse(1) { "" }.trim(),
                    colC = cols.getOrElse(2) { "" }.trim()
                )
            )
        }
        return result
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var event = parser.eventType
        var inSi = false
        val buffer = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            buffer.clear()
                        }
                        "t" -> if (inSi) {
                            buffer.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si" && inSi) {
                        strings.add(buffer.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetRows(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var event = parser.eventType
        var currentRow = mutableListOf<String>()
        var currentColIdx = 0
        var cellType: String? = null
        var inRow = false

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableListOf("", "", "")
                            currentColIdx = 0
                        }
                        "c" -> if (inRow) {
                            cellType = parser.getAttributeValue(null, "t")
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIdx = ref?.let { columnIndexFromRef(it) } ?: currentColIdx
                        }
                        "v" -> if (inRow && currentColIdx in 0..2) {
                            val rawVal = parser.nextText()
                            val decoded = if (cellType == "s") {
                                rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            } else {
                                rawVal
                            }
                            currentRow[currentColIdx] = decoded
                            currentColIdx++
                        }
                        "t" -> if (inRow && cellType == "inlineStr" && currentColIdx in 0..2) {
                            currentRow[currentColIdx] = parser.nextText()
                            currentColIdx++
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "row" && inRow) {
                        rows.add(currentRow)
                        inRow = false
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(cellRef: String): Int {
        var result = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                result = result * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                result = result * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (result - 1).coerceAtLeast(0)
    }
}
