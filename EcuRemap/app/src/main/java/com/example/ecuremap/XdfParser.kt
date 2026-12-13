package com.example.ecuremap

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream

/**
 * Parser sederhana untuk file .xdf.
 *
 * CATATAN PENTING:
 * Format XDF di dunia nyata (TunerPro dkk) punya banyak variasi tag/atribut tergantung
 * ECU dan tool pembuatnya. Parser ini menangani struktur paling umum:
 *
 *   <XDFTABLE uniqueid="...">
 *     <title>Nama Tabel</title>
 *     <XDFAXIS id="z" ...>
 *       <EMBEDDEDDATA mmedaddress="0x1234" mmedelementsizebits="8" mmedrowcount="16" mmedcolcount="16" mmedmajorstridebits="..." />
 *       <MATH equation="X*0.75" />
 *     </XDFAXIS>
 *   </XDFTABLE>
 *
 * Jika file .xdf kamu memakai struktur yang agak berbeda, sesuaikan fungsi parseTable()
 * di bawah ini — logikanya tetap sama: cari alamat, ukuran elemen, baris/kolom, dan rumus.
 */
object XdfParser {

    fun parse(input: InputStream): List<XdfTable> {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(input, "UTF-8")

        val tables = mutableListOf<XdfTable>()

        var eventType = parser.eventType
        var currentTitle = ""
        var address = 0L
        var rows = 1
        var cols = 1
        var elementSizeBytes = 2
        var bigEndian = true
        var scale = 1.0
        var offset = 0.0
        var units = ""
        var insideTable = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.uppercase()) {
                        "XDFTABLE" -> {
                            insideTable = true
                            currentTitle = ""
                            address = 0L; rows = 1; cols = 1
                            elementSizeBytes = 2; bigEndian = true
                            scale = 1.0; offset = 0.0; units = ""
                        }
                        "TITLE" -> if (insideTable) {
                            currentTitle = safeNextText(parser)
                        }
                        "EMBEDDEDDATA" -> if (insideTable) {
                            address = parseHexOrDec(parser.getAttributeValue(null, "mmedaddress"))
                                ?: address
                            rows = parser.getAttributeValue(null, "mmedrowcount")?.toIntOrNull() ?: rows
                            cols = parser.getAttributeValue(null, "mmedcolcount")?.toIntOrNull() ?: cols
                            val bits = parser.getAttributeValue(null, "mmedelementsizebits")?.toIntOrNull()
                            if (bits != null) elementSizeBytes = (bits / 8).coerceAtLeast(1)
                            val endian = parser.getAttributeValue(null, "mmedmsb")
                            bigEndian = endian == null || endian == "1" || endian.equals("true", true)
                        }
                        "MATH" -> if (insideTable) {
                            val eq = parser.getAttributeValue(null, "equation") ?: "X"
                            val (s, o) = parseLinearEquation(eq)
                            scale = s; offset = o
                        }
                        "UNITS" -> if (insideTable) {
                            units = safeNextText(parser)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("XDFTABLE", ignoreCase = true) && insideTable) {
                        tables.add(
                            XdfTable(
                                title = currentTitle.ifBlank { "Tabel tanpa nama" },
                                addressHex = address,
                                rows = rows.coerceAtLeast(1),
                                cols = cols.coerceAtLeast(1),
                                elementSizeBytes = elementSizeBytes,
                                bigEndian = bigEndian,
                                scale = scale,
                                offset = offset,
                                units = units
                            )
                        )
                        insideTable = false
                    }
                }
            }
            eventType = parser.next()
        }
        return tables
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try { parser.nextText().trim() } catch (e: Exception) { "" }
    }

    private fun parseHexOrDec(value: String?): Long? {
        if (value == null) return null
        return try {
            if (value.startsWith("0x", ignoreCase = true)) {
                value.substring(2).toLong(16)
            } else {
                value.toLong()
            }
        } catch (e: Exception) { null }
    }

    /**
     * Mengurai rumus linear sederhana seperti "X*0.75+10" menjadi (scale=0.75, offset=10).
     * Rumus yang lebih rumit (non-linear) tidak didukung oleh parser sederhana ini —
     * tambahkan sendiri jika .xdf kamu memakainya.
     */
    private fun parseLinearEquation(eq: String): Pair<Double, Double> {
        val cleaned = eq.replace(" ", "")
        if (cleaned == "X") return 1.0 to 0.0
        val mulMatch = Regex("""X\*([\d.]+)""").find(cleaned)
        val addMatch = Regex("""\+([\d.]+)$""").find(cleaned)
        val subMatch = Regex("""-([\d.]+)$""").find(cleaned)
        val scale = mulMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 1.0
        val offset = when {
            addMatch != null -> addMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            subMatch != null -> -(subMatch.groupValues[1].toDoubleOrNull() ?: 0.0)
            else -> 0.0
        }
        return scale to offset
    }
}
