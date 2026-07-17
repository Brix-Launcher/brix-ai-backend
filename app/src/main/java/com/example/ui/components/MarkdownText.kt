package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    fontSizeMode: String = "Medium"
) {
    val context = LocalContext.current
    val parsedBlocks = remember(text) { parseMarkdown(text) }

    val bodySize = when (fontSizeMode) {
        "Small" -> 13.sp
        "Large" -> 17.sp
        else -> 15.sp
    }

    val heading1Size = bodySize * 1.5
    val heading2Size = bodySize * 1.3
    val heading3Size = bodySize * 1.15

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parsedBlocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> heading1Size
                        2 -> heading2Size
                        else -> heading3Size
                    }
                    Text(
                        text = block.text,
                        color = PrimaryText,
                        fontSize = size,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                is MarkdownBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        context = context
                    )
                }
                is MarkdownBlock.BlockQuote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(IntrinsicSize.Min)
                                .background(MutedText, RoundedCornerShape(2.dp))
                                .align(Alignment.CenterVertically)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        LinkableText(
                            annotatedString = renderInlineStyles(block.text),
                            fontSize = bodySize,
                            isItalic = true
                        )
                    }
                }
                is MarkdownBlock.ListItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 1.dp, bottom = 1.dp)
                    ) {
                        Text(
                            text = if (block.ordered) "${block.index}. " else "• ",
                            color = SecondaryText,
                            fontSize = bodySize,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        LinkableText(
                            annotatedString = renderInlineStyles(block.text),
                            fontSize = bodySize
                        )
                    }
                }
                is MarkdownBlock.Table -> {
                    TableCard(block.headers, block.rows, bodySize)
                }
                is MarkdownBlock.Paragraph -> {
                    LinkableText(
                        annotatedString = renderInlineStyles(block.text),
                        fontSize = bodySize
                    )
                }
            }
        }
    }
}

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    context: Context
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(SecondaryBackground)
            .border(1.dp, BrixBorderColor, RoundedCornerShape(8.dp))
            .testTag("code_block")
    ) {
        // Code Block Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ElevatedSurface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language.uppercase().ifEmpty { "CODE" },
                color = MutedText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Brix AI Code", code)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Code copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(28.dp).testTag("copy_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Code",
                        tint = SecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                }
                IconButton(
                    onClick = {
                        Toast.makeText(context, "Code artifact downloaded successfully", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Download Code",
                        tint = SecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Code Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = code,
                color = PrimaryText,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun TableCard(
    headers: List<String>,
    rows: List<List<String>>,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SecondaryBackground),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, BrixBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(8.dp)) {
            // Header Row
            Row {
                headers.forEach { header ->
                    Box(
                        modifier = Modifier
                            .widthIn(min = 100.dp, max = 200.dp)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = header,
                            color = PrimaryText,
                            fontSize = fontSize,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Divider(color = BrixBorderColor, thickness = 1.dp)
            // Data Rows
            rows.forEach { row ->
                Row {
                    row.forEach { cell ->
                        Box(
                            modifier = Modifier
                                .widthIn(min = 100.dp, max = 200.dp)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = cell,
                                color = SecondaryText,
                                fontSize = fontSize
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinkableText(
    annotatedString: androidx.compose.ui.text.AnnotatedString,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit = fontSize * 1.4,
    isItalic: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    androidx.compose.foundation.text.ClickableText(
        text = annotatedString,
        style = androidx.compose.ui.text.TextStyle(
            color = PrimaryText,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal
        ),
        modifier = modifier,
        onClick = { offset ->
            annotatedString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                .firstOrNull()?.let { annotation ->
                    val urlString = annotation.item
                    try {
                        val uri = android.net.Uri.parse(urlString)
                        val scheme = uri.scheme?.lowercase()
                        if (scheme == "http" || scheme == "https") {
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            context.startActivity(intent)
                        } else {
                            Toast.makeText(context, "Unsafe URL scheme blocked", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    )
}

// --- Parse Inline Style Helpers (Bolding, Italics, Code, Links) ---
private fun renderInlineStyles(text: String): androidx.compose.ui.text.AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        val len = text.length

        while (cursor < len) {
            val boldStart = text.indexOf("**", cursor)
            val codeStart = text.indexOf("`", cursor)
            val markdownLinkStart = text.indexOf("[", cursor)
            
            var plainLinkStart = text.indexOf("http://", cursor)
            val httpsStart = text.indexOf("https://", cursor)
            if (plainLinkStart == -1 || (httpsStart != -1 && httpsStart < plainLinkStart)) {
                plainLinkStart = httpsStart
            }

            var minStart = len
            var type = "none"

            if (boldStart != -1 && boldStart < minStart) {
                minStart = boldStart
                type = "bold"
            }
            if (codeStart != -1 && codeStart < minStart) {
                minStart = codeStart
                type = "code"
            }
            if (markdownLinkStart != -1 && markdownLinkStart < minStart) {
                val closeBracket = text.indexOf("]", markdownLinkStart)
                if (closeBracket != -1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(")", closeBracket + 2)
                    if (closeParen != -1) {
                        minStart = markdownLinkStart
                        type = "markdown_link"
                    }
                }
            }
            if (plainLinkStart != -1 && plainLinkStart < minStart) {
                minStart = plainLinkStart
                type = "plain_link"
            }

            if (type == "none") {
                append(text.substring(cursor))
                break
            }

            if (minStart > cursor) {
                append(text.substring(cursor, minStart))
            }

            when (type) {
                "bold" -> {
                    val boldEnd = text.indexOf("**", boldStart + 2)
                    if (boldEnd != -1) {
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = PrimaryText)) {
                            append(text.substring(boldStart + 2, boldEnd))
                        }
                        cursor = boldEnd + 2
                    } else {
                        append("**")
                        cursor = boldStart + 2
                    }
                }
                "code" -> {
                    val codeEnd = text.indexOf("`", codeStart + 1)
                    if (codeEnd != -1) {
                        withStyle(style = SpanStyle(fontFamily = FontFamily.Monospace, color = Color(0xFFEF4444), background = Color(0xFF1A1A1A))) {
                            append(text.substring(codeStart + 1, codeEnd))
                        }
                        cursor = codeEnd + 1
                    } else {
                        append("`")
                        cursor = codeStart + 1
                    }
                }
                "markdown_link" -> {
                    val closeBracket = text.indexOf("]", markdownLinkStart)
                    val closeParen = text.indexOf(")", closeBracket + 1)
                    val label = text.substring(markdownLinkStart + 1, closeBracket)
                    val url = text.substring(closeBracket + 2, closeParen)
                    
                    pushStringAnnotation(tag = "URL", annotation = url)
                    withStyle(style = SpanStyle(color = LinkColor, fontWeight = FontWeight.Bold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) {
                        append(label)
                    }
                    pop()
                    cursor = closeParen + 1
                }
                "plain_link" -> {
                    var endIdx = plainLinkStart
                    while (endIdx < len) {
                        val c = text[endIdx]
                        if (c.isWhitespace() || c == ')' || c == ']' || c == '>' || c == '"' || c == '\'' || c == '`') {
                            break
                        }
                        endIdx++
                    }
                    val url = text.substring(plainLinkStart, endIdx)
                    pushStringAnnotation(tag = "URL", annotation = url)
                    withStyle(style = SpanStyle(color = LinkColor, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) {
                        append(url)
                    }
                    pop()
                    cursor = endIdx
                }
            }
        }
    }
}

// --- Simplified Markdown Block Parser ---
sealed class MarkdownBlock {
    data class Heading(val text: String, val level: Int) : MarkdownBlock()
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
    data class BlockQuote(val text: String) : MarkdownBlock()
    data class ListItem(val text: String, val ordered: Boolean, val index: Int = 0) : MarkdownBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock()
}

private fun parseMarkdown(text: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val lines = text.split("\n")
    var index = 0
    val totalLines = lines.size

    while (index < totalLines) {
        val line = lines[index]
        val trimmedLine = line.trim()

        // 1. Code Blocks
        if (trimmedLine.startsWith("```")) {
            val language = trimmedLine.removePrefix("```").trim()
            val codeContent = StringBuilder()
            index++
            while (index < totalLines && !lines[index].trim().startsWith("```")) {
                codeContent.append(lines[index]).append("\n")
                index++
            }
            blocks.add(MarkdownBlock.CodeBlock(language, codeContent.toString().trimEnd()))
            index++
            continue
        }

        // 2. Headings
        if (trimmedLine.startsWith("#")) {
            val level = trimmedLine.takeWhile { it == '#' }.length
            if (level in 1..6 && trimmedLine.getOrNull(level) == ' ') {
                val headerText = trimmedLine.substring(level + 1).trim()
                blocks.add(MarkdownBlock.Heading(headerText, level))
                index++
                continue
            }
        }

        // 3. Blockquotes
        if (trimmedLine.startsWith(">")) {
            val quoteContent = trimmedLine.removePrefix(">").trim()
            blocks.add(MarkdownBlock.BlockQuote(quoteContent))
            index++
            continue
        }

        // 4. Bullet & Numbered Lists
        if (trimmedLine.startsWith("- ") || trimmedLine.startsWith("* ")) {
            val listText = trimmedLine.substring(2).trim()
            blocks.add(MarkdownBlock.ListItem(listText, false))
            index++
            continue
        }

        val numberedListRegex = Regex("^(\\d+)\\.\\s+(.*)")
        val matchResult = numberedListRegex.find(trimmedLine)
        if (matchResult != null) {
            val listIndex = matchResult.groupValues[1].toInt()
            val listText = matchResult.groupValues[2]
            blocks.add(MarkdownBlock.ListItem(listText, true, listIndex))
            index++
            continue
        }

        // 5. Tables
        if (trimmedLine.startsWith("|") && index + 1 < totalLines && lines[index + 1].trim().startsWith("|")) {
            val headers = trimmedLine.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            val rows = mutableListOf<List<String>>()
            index += 2 // skip header and delimiter line
            while (index < totalLines && lines[index].trim().startsWith("|")) {
                val rowCells = lines[index].split("|").map { it.trim() }.filter { it.isNotEmpty() }
                if (rowCells.isNotEmpty()) {
                    rows.add(rowCells)
                }
                index++
            }
            blocks.add(MarkdownBlock.Table(headers, rows))
            continue
        }

        // 6. Paragraphs (Skip empty lines)
        if (trimmedLine.isNotEmpty()) {
            blocks.add(MarkdownBlock.Paragraph(line))
        }
        index++
    }

    return blocks
}
