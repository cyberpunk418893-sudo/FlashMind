package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/**
 * Converts raw AI / Markdown responses into clean, executive typography with zero
 * distracting syntax characters (`**`, `###`, `*`, `__`, `` ` ``, `~~`, `---`, etc.).
 */
object AiResponseFormatter {

    private val FENCE_LINE_REGEX = Regex("""^\s*```[a-zA-Z0-9_-]*\s*$""")
    private val HEADING_REGEX = Regex("""^\s*#{1,6}\s*(.+?)\s*#*\s*$""")
    private val BULLET_REGEX = Regex("""^(\s*)[*\-+•]+\s+(.*)$""")
    private val NUMBERED_REGEX = Regex("""^(\s*)(\d+\.)\s+(.*)$""")
    private val QUOTE_REGEX = Regex("""^\s*>\s?(.*)$""")
    private val HRULE_REGEX = Regex("""^\s*[-*_]{3,}\s*$""")
    private val TABLE_DIVIDER_REGEX = Regex("""^\s*\|?[\s:\-]+\|[\s:\-|]*$""")
    private val MD_LINK_REGEX = Regex("""\[([^\]]+)]\(([^)]+)\)""")

    private val BOLD_DOUBLE_STAR_REGEX = Regex("""\*\*(.+?)\*\*""")
    private val BOLD_DOUBLE_UNDER_REGEX = Regex("""__(.+?)__""")
    private val STRIKE_REGEX = Regex("""~~(.+?)~~""")
    private val INLINE_CODE_REGEX = Regex("""`([^`]+)`""")
    private val ITALIC_STAR_REGEX = Regex("""(?<!\*)\*([^*\n]+)\*(?!\*)""")
    private val INLINE_TOKEN_REGEX = Regex(
        """(`[^`\n]+`|\*\*[^*\n]+\*\*|__[^_\n]+__|\[[^\]]+]\([^)]+\)|(?<!\*)\*[^*\n]+\*(?!\*)|~~[^~\n]+~~)"""
    )

    /**
     * Produces clean, professional plain text (for clipboard copy, TTS, and plain text views)
     * with all raw markdown characters removed cleanly.
     */
    fun formatProfessionalPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        val normalized = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        val outputLines = mutableListOf<String>()
        var inCodeFence = false

        for (rawLine in normalized.lines()) {
            val line = rawLine.trimEnd()
            if (FENCE_LINE_REGEX.matches(line)) {
                inCodeFence = !inCodeFence
                continue
            }
            if (inCodeFence) {
                outputLines += line
                continue
            }
            if (HRULE_REGEX.matches(line) || TABLE_DIVIDER_REGEX.matches(line)) {
                if (outputLines.lastOrNull()?.isNotBlank() == true) {
                    outputLines += ""
                }
                continue
            }
            val headingMatch = HEADING_REGEX.matchEntire(line)
            val quoteMatch = if (headingMatch == null) QUOTE_REGEX.matchEntire(line) else null
            val bulletMatch = if (headingMatch == null && quoteMatch == null) BULLET_REGEX.matchEntire(line) else null
            val numberedMatch = if (headingMatch == null && quoteMatch == null && bulletMatch == null) {
                NUMBERED_REGEX.matchEntire(line)
            } else {
                null
            }
            val cleanedLine = when {
                headingMatch != null -> {
                    val title = headingMatch.groupValues[1]
                    stripInlineMarkup(title).uppercase()
                }
                quoteMatch != null -> {
                    val body = quoteMatch.groupValues[1]
                    "\"${stripInlineMarkup(body)}\""
                }
                bulletMatch != null -> {
                    val indent = if (bulletMatch.groupValues[1].length >= 2) "    " else ""
                    "$indent• ${stripInlineMarkup(bulletMatch.groupValues[2])}"
                }
                numberedMatch != null -> {
                    val indent = if (numberedMatch.groupValues[1].length >= 2) "   " else ""
                    "$indent${numberedMatch.groupValues[2]} ${stripInlineMarkup(numberedMatch.groupValues[3])}"
                }
                line.trimStart().startsWith("|") && line.trimEnd().endsWith("|") -> {
                    line.trim().trim('|')
                        .split('|')
                        .joinToString("  •  ") { cell -> stripInlineMarkup(cell.trim()) }
                }
                else -> stripInlineMarkup(line)
            }
            outputLines += cleanedLine
        }

        return outputLines
            .joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    /**
     * Produces a rich Compose [AnnotatedString] where markdown syntax (`**`, `###`, `*`, `` ` ``, etc.)
     * is converted into styled executive typography (bold highlights, accent section headings,
     * clean bullet points, numbered points, monospace inline code) with zero raw syntax visible.
     */
    fun formatProfessionalAnnotatedReply(
        raw: String,
        headingColor: Color = Color(0xFF00E5FF),
        bulletColor: Color = Color(0xFF00E5FF),
        boldColor: Color = Color.White,
        codeTextColor: Color = Color(0xFFA5F3FC),
        codeBgColor: Color = Color(0x2E00E5FF),
        quoteColor: Color = Color(0xFFCBD5E1)
    ): AnnotatedString {
        if (raw.isBlank()) return AnnotatedString("")
        val normalized = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        val lines = normalized.lines()
        return buildAnnotatedString {
            var inCodeFence = false
            var consecutiveBlank = 0

            lines.forEachIndexed { index, rawLine ->
                val line = rawLine.trimEnd()

                if (FENCE_LINE_REGEX.matches(line)) {
                    inCodeFence = !inCodeFence
                    return@forEachIndexed
                }

                if (HRULE_REGEX.matches(line) || TABLE_DIVIDER_REGEX.matches(line)) {
                    if (length > 0 && consecutiveBlank == 0) {
                        append('\n')
                        consecutiveBlank = 1
                    }
                    return@forEachIndexed
                }

                if (line.isBlank()) {
                    if (length > 0 && consecutiveBlank == 0) {
                        append('\n')
                        consecutiveBlank = 1
                    }
                    return@forEachIndexed
                }

                if (length > 0 && consecutiveBlank == 0) {
                    append('\n')
                }
                consecutiveBlank = 0

                if (inCodeFence) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            color = codeTextColor,
                            background = codeBgColor
                        )
                    ) {
                        append("  $line")
                    }
                    return@forEachIndexed
                }

                val headingMatch = HEADING_REGEX.matchEntire(line)
                val bulletMatch = BULLET_REGEX.matchEntire(line)
                val numberedMatch = NUMBERED_REGEX.matchEntire(line)
                val quoteMatch = QUOTE_REGEX.matchEntire(line)

                when {
                    headingMatch != null -> {
                        if (length > 0 && index > 0) {
                            // Subtle breathing room before headings
                            val currentText = toAnnotatedString().text
                            if (!currentText.endsWith("\n\n")) {
                                append('\n')
                            }
                        }
                        val headingText = stripInlineMarkup(headingMatch.groupValues[1])
                        withStyle(
                            SpanStyle(
                                color = headingColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.2.sp
                            )
                        ) {
                            append(headingText)
                        }
                    }

                    quoteMatch != null -> {
                        withStyle(SpanStyle(color = bulletColor, fontWeight = FontWeight.Bold)) {
                            append("│ ")
                        }
                        withStyle(SpanStyle(color = quoteColor, fontStyle = FontStyle.Italic)) {
                            appendInlineFormatted(
                                text = quoteMatch.groupValues[1],
                                boldColor = boldColor,
                                linkColor = bulletColor,
                                codeTextColor = codeTextColor,
                                codeBgColor = codeBgColor
                            )
                        }
                    }

                    bulletMatch != null -> {
                        val indent = if (bulletMatch.groupValues[1].length >= 2) "    " else ""
                        withStyle(SpanStyle(color = bulletColor, fontWeight = FontWeight.ExtraBold)) {
                            append("$indent•  ")
                        }
                        appendInlineFormatted(
                            text = bulletMatch.groupValues[2],
                            boldColor = boldColor,
                            linkColor = bulletColor,
                            codeTextColor = codeTextColor,
                            codeBgColor = codeBgColor
                        )
                    }

                    numberedMatch != null -> {
                        val indent = if (numberedMatch.groupValues[1].length >= 2) "   " else ""
                        withStyle(SpanStyle(color = bulletColor, fontWeight = FontWeight.Bold)) {
                            append("$indent${numberedMatch.groupValues[2]} ")
                        }
                        appendInlineFormatted(
                            text = numberedMatch.groupValues[3],
                            boldColor = boldColor,
                            linkColor = bulletColor,
                            codeTextColor = codeTextColor,
                            codeBgColor = codeBgColor
                        )
                    }

                    line.trimStart().startsWith("|") && line.trimEnd().endsWith("|") -> {
                        val cells = line.trim().trim('|').split('|').map { it.trim() }.filter { it.isNotEmpty() }
                        cells.forEachIndexed { cellIdx, cell ->
                            if (cellIdx > 0) {
                                withStyle(SpanStyle(color = bulletColor)) { append("  •  ") }
                            }
                            appendInlineFormatted(
                                text = cell,
                                boldColor = boldColor,
                                linkColor = bulletColor,
                                codeTextColor = codeTextColor,
                                codeBgColor = codeBgColor
                            )
                        }
                    }

                    else -> {
                        appendInlineFormatted(
                            text = line,
                            boldColor = boldColor,
                            linkColor = bulletColor,
                            codeTextColor = codeTextColor,
                            codeBgColor = codeBgColor
                        )
                    }
                }
            }
        }
    }

    private fun AnnotatedString.Builder.appendInlineFormatted(
        text: String,
        boldColor: Color,
        linkColor: Color,
        codeTextColor: Color,
        codeBgColor: Color
    ) {
        var cursor = 0
        for (match in INLINE_TOKEN_REGEX.findAll(text)) {
            if (match.range.first > cursor) {
                append(scrubStraySyntax(text.substring(cursor, match.range.first)))
            }
            val token = match.value
            when {
                token.startsWith("`") && token.endsWith("`") && token.length >= 2 -> {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            color = codeTextColor,
                            background = codeBgColor,
                            fontSize = 13.sp
                        )
                    ) {
                        append(" ${token.substring(1, token.length - 1)} ")
                    }
                }
                token.startsWith("**") && token.endsWith("**") && token.length >= 4 -> {
                    val inner = token.substring(2, token.length - 2)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                        append(scrubStraySyntax(inner))
                    }
                }
                token.startsWith("__") && token.endsWith("__") && token.length >= 4 -> {
                    val inner = token.substring(2, token.length - 2)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                        append(scrubStraySyntax(inner))
                    }
                }
                token.startsWith("*") && token.endsWith("*") && token.length >= 2 -> {
                    val inner = token.substring(1, token.length - 1)
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(scrubStraySyntax(inner))
                    }
                }
                token.startsWith("~~") && token.endsWith("~~") && token.length >= 4 -> {
                    val inner = token.substring(2, token.length - 2)
                    append(scrubStraySyntax(inner))
                }
                token.startsWith("[") && token.contains("](") && token.endsWith(")") -> {
                    val label = token.substringAfter("[").substringBefore("](")
                    withStyle(
                        SpanStyle(
                            color = linkColor,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(scrubStraySyntax(label))
                    }
                }
                else -> append(scrubStraySyntax(token))
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(scrubStraySyntax(text.substring(cursor)))
        }
    }

    private fun stripInlineMarkup(text: String): String {
        var out = MD_LINK_REGEX.replace(text) { m -> m.groupValues[1] }
        out = INLINE_CODE_REGEX.replace(out) { m -> m.groupValues[1] }
        out = BOLD_DOUBLE_STAR_REGEX.replace(out) { m -> m.groupValues[1] }
        out = BOLD_DOUBLE_UNDER_REGEX.replace(out) { m -> m.groupValues[1] }
        out = STRIKE_REGEX.replace(out) { m -> m.groupValues[1] }
        out = ITALIC_STAR_REGEX.replace(out) { m -> m.groupValues[1] }
        return scrubStraySyntax(out)
    }

    private fun scrubStraySyntax(text: String): String {
        return text
            .replace("**", "")
            .replace("__", "")
            .replace("~~", "")
            .replace("`", "")
            .replace(Regex("""^\s*#{1,6}\s*"""), "")
            .replace(Regex("""(?<!\w)\*(?!\w)"""), "")
            .replace("*", "")
    }
}
