package com.example.domain

import com.example.data.local.SyllabusTopicEntity
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.InputStream

data class ParsedSyllabusResult(
    val extractedRawText: String,
    val topics: List<SyllabusTopicEntity>,
    val isScannedOrEmpty: Boolean
)

object PdfSyllabusExtractor {

    /**
     * Reads text from an official RBSE syllabus/textbook PDF InputStream and structures
     * actual lines into Subject -> Chapter -> Topic -> Subtopic without inventing any topics.
     */
    fun extractFromPdfStream(
        inputStream: InputStream,
        subjectKey: String
    ): ParsedSyllabusResult {
        return try {
            PDDocument.load(inputStream).use { document ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                val text = stripper.getText(document).orEmpty()
                if (text.isBlank() || text.trim().length < 20) {
                    ParsedSyllabusResult(
                        extractedRawText = text,
                        topics = emptyList(),
                        isScannedOrEmpty = true
                    )
                } else {
                    val topics = parseStructuredText(text, subjectKey)
                    ParsedSyllabusResult(
                        extractedRawText = text,
                        topics = topics,
                        isScannedOrEmpty = topics.isEmpty()
                    )
                }
            }
        } catch (e: Exception) {
            ParsedSyllabusResult(
                extractedRawText = "",
                topics = emptyList(),
                isScannedOrEmpty = true
            )
        }
    }

    /**
     * Parses raw text lines (from PDF or pasted official syllabus text) into
     * Subject -> Chapter -> Topic -> Subtopic records.
     */
    fun parseStructuredText(
        rawText: String,
        subjectKey: String
    ): List<SyllabusTopicEntity> {
        val lines = rawText
            .lineSequence()
            .map { it.replace("\u00A0", " ").trim() }
            .filter { it.length >= 2 }
            .filterNot { isHeaderFooterNoise(it) }
            .toList()

        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<SyllabusTopicEntity>()
        var currentChapter = "इकाई / अध्याय 1"
        var currentTopic = ""

        val chapterRegex = Regex(
            """^(अध्याय|इकाई|पाठ|Chapter|Unit|Lesson|MODULE)\s*[-:.]?\s*([0-9०-९IVX]+)?.*""",
            RegexOption.IGNORE_CASE
        )
        val numberedChapterRegex = Regex("""^([0-9०-९]{1,2})\.\s+(.{3,90})$""")
        val subtopicBulletRegex = Regex("""^([-•*●▪◦]|\([a-zA-Z0-9क-ह]+\)|[0-9]+\.[0-9]+(\.[0-9]+)?)\s*(.+)$""")

        for (line in lines) {
            when {
                chapterRegex.matches(line) -> {
                    currentChapter = line.take(120)
                    currentTopic = ""
                }
                numberedChapterRegex.matches(line) && line.length <= 75 -> {
                    currentChapter = line.take(120)
                    currentTopic = ""
                }
                subtopicBulletRegex.matches(line) -> {
                    val match = subtopicBulletRegex.find(line)
                    val cleanText = match?.groupValues?.lastOrNull()?.trim().orEmpty().ifBlank { line }
                    val topicTitle = currentTopic.ifBlank { cleanText.take(60) }
                    result.add(
                        SyllabusTopicEntity(
                            subjectKey = subjectKey,
                            chapterName = currentChapter,
                            topicName = topicTitle,
                            subtopicName = cleanText.take(140),
                            estimatedMinutes = estimateMinutesForLine(cleanText),
                            difficulty = "मध्यम",
                            priority = "उच्च"
                        )
                    )
                }
                line.contains(":") || line.contains("–") || line.contains("-") -> {
                    val sep = when {
                        ":" in line -> ":"
                        "–" in line -> "–"
                        else -> "-"
                    }
                    val parts = line.split(sep, limit = 2)
                    val head = parts[0].trim()
                    val tail = parts.getOrNull(1)?.trim().orEmpty()
                    if (head.length in 2..80 && tail.isNotBlank()) {
                        currentTopic = head
                        val subtopics = tail.split(",", "।", ";")
                            .map { it.trim() }
                            .filter { it.length >= 2 }
                        if (subtopics.isEmpty()) {
                            result.add(
                                SyllabusTopicEntity(
                                    subjectKey = subjectKey,
                                    chapterName = currentChapter,
                                    topicName = currentTopic,
                                    subtopicName = tail.take(140),
                                    estimatedMinutes = estimateMinutesForLine(tail)
                                )
                            )
                        } else {
                            for (sub in subtopics) {
                                result.add(
                                    SyllabusTopicEntity(
                                        subjectKey = subjectKey,
                                        chapterName = currentChapter,
                                        topicName = currentTopic,
                                        subtopicName = sub.take(140),
                                        estimatedMinutes = estimateMinutesForLine(sub)
                                    )
                                )
                            }
                        }
                    } else {
                        currentTopic = line.take(80)
                    }
                }
                else -> {
                    // Treat standalone meaningful line as a topic & subtopic entry if we already have a chapter or it's concise
                    if (line.length <= 120) {
                        val parts = line.split(",", ";").map { it.trim() }.filter { it.length >= 2 }
                        if (parts.size > 1) {
                            val t = currentTopic.ifBlank { parts.first() }
                            for (p in parts) {
                                result.add(
                                    SyllabusTopicEntity(
                                        subjectKey = subjectKey,
                                        chapterName = currentChapter,
                                        topicName = t.take(80),
                                        subtopicName = p.take(140),
                                        estimatedMinutes = estimateMinutesForLine(p)
                                    )
                                )
                            }
                        } else {
                            currentTopic = line.take(80)
                            result.add(
                                SyllabusTopicEntity(
                                    subjectKey = subjectKey,
                                    chapterName = currentChapter,
                                    topicName = currentTopic,
                                    subtopicName = line.take(140),
                                    estimatedMinutes = estimateMinutesForLine(line)
                                )
                            )
                        }
                    }
                }
            }
        }

        return result.distinctBy { "${it.chapterName}::${it.topicName}::${it.subtopicName}" }
    }

    private fun estimateMinutesForLine(text: String): Int {
        return when {
            text.length > 70 -> 50
            text.length > 35 -> 40
            else -> 30
        }
    }

    private fun isHeaderFooterNoise(line: String): Boolean {
        val lower = line.lowercase()
        return lower.matches(Regex("""^(page|पृष्ठ)?\s*[0-9०-९]+\s*(of\s*[0-9]+)?$""")) ||
            lower == "board of secondary education rajasthan" ||
            lower == "माध्यमिक शिक्षा बोर्ड राजस्थान" ||
            lower.startsWith("http") ||
            line.length <= 2
    }
}
