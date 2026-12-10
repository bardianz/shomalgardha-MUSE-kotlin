package ir.shomalgardha.android.data.model

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.SeaTeal
import ir.shomalgardha.android.ui.theme.Vazir
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** Structured blocks parsed natively from WordPress `content.rendered` HTML. */
sealed interface ContentBlock {
    data class Heading(val text: AnnotatedString, val level: Int) : ContentBlock
    data class Paragraph(val text: AnnotatedString) : ContentBlock
    data class Image(val url: String, val alt: String, val width: Int = 0, val height: Int = 0) : ContentBlock
    data class Quote(val text: AnnotatedString) : ContentBlock
    data class ListBlock(val items: List<AnnotatedString>, val ordered: Boolean) : ContentBlock
    data object Divider : ContentBlock
}

object HtmlParser {
    fun parse(html: String): List<ContentBlock> {
        if (html.isBlank()) return emptyList()
        // Never let malformed WP HTML crash a detail screen.
        return runCatching {
            val doc = Jsoup.parseBodyFragment(html)
            val out = mutableListOf<ContentBlock>()
            doc.body().childNodes().forEach { node -> runCatching { collect(node, out) } }
            out
        }.getOrDefault(emptyList())
    }

    private fun imageBlock(img: Element): ContentBlock.Image? {
        val src = bestImg(img).takeIf { it.isNotBlank() } ?: return null
        return ContentBlock.Image(
            url = src, alt = img.attr("alt"),
            width = img.attr("width").toIntOrNull() ?: 0,
            height = img.attr("height").toIntOrNull() ?: 0,
        )
    }

    private fun collect(node: Node, out: MutableList<ContentBlock>) {
        if (node !is Element) {
            if (node is TextNode && node.text().isNotBlank()) out += ContentBlock.Paragraph(annotated(node))
            return
        }
        when (node.tagName().lowercase()) {
            "h1", "h2", "h3", "h4", "h5", "h6" -> {
                val t = annotated(node)
                if (t.isNotEmpty()) out += ContentBlock.Heading(t, node.tagName().drop(1).toIntOrNull() ?: 2)
            }
            "p" -> {
                node.selectFirst("img")?.let { img -> imageBlock(img)?.let { out += it } }
                val t = annotated(node)
                // re-worded: element text excluding img alt artifacts
                if (t.text.isNotBlank()) out += ContentBlock.Paragraph(t)
            }
            "figure" -> {
                node.selectFirst("img")?.let { img -> imageBlock(img)?.let { out += it } }
                node.selectFirst("figcaption")?.text()?.takeIf { it.isNotBlank() }
                    ?.let { out += ContentBlock.Paragraph(AnnotatedString(it)) }
            }
            "img" -> imageBlock(node)?.let { out += it }
            "blockquote" -> annotated(node).text.takeIf { it.isNotBlank() }
                ?.let { out += ContentBlock.Quote(annotated(node)) }
            "ul", "ol" -> {
                val items = node.children().filter { it.tagName().equals("li", true) }
                    .map { li -> annotated(li) }.filter { it.isNotEmpty() }
                if (items.isNotEmpty()) out += ContentBlock.ListBlock(items, node.tagName().equals("ol", true))
            }
            "hr" -> out += ContentBlock.Divider
            "div", "section", "article" -> node.childNodes().forEach { collect(it, out) }
            "table" -> node.select("tr").forEach { tr ->
                val cells = tr.select("th,td").map { it.text() }.filter { it.isNotBlank() }
                if (cells.isNotEmpty()) out += ContentBlock.Paragraph(AnnotatedString(cells.joinToString("  ·  ")))
            }
            else -> {
                // inline wrappers (strong/a/span at top level) & unknown blocks
                val t = annotated(node)
                if (t.text.isNotBlank()) out += ContentBlock.Paragraph(t)
                else node.childNodes().forEach { collect(it, out) }
            }
        }
    }

    private fun bestImg(img: Element): String {
        img.attr("data-src").takeIf { it.isNotBlank() }?.let { return it }
        val srcset = img.attr("srcset")
        if (srcset.isNotBlank()) {
            // prefer data-src/src (already handled); srcset pick below
            val best = srcset.split(",").map { it.trim() }
                .maxByOrNull { part -> part.split(" ").lastOrNull()?.trimEnd('w')?.toIntOrNull() ?: 0 }
            best?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return img.attr("src")
    }

    /** Walks inline nodes building spans for strong/em/a/code. Links keep URL tag. */
    fun annotated(root: Node): AnnotatedString = buildAnnotatedString {
        fun walk(n: Node, bold: Boolean, italic: Boolean, link: String?) {
            when (n) {
                is TextNode -> {
                    val txt = n.text().replace(Regex("\\s+"), " ")
                    if (txt.isNotBlank()) {
                        val start = length
                        append(txt)
                        if (length > start && (bold || italic || link != null)) {
                            addStyle(
                                SpanStyle(
                                    fontFamily = Vazir,
                                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                                    color = when { link != null -> SeaTeal; else -> androidx.compose.ui.graphics.Color.Unspecified },
                                    textDecoration = if (link != null) TextDecoration.Underline else TextDecoration.None,
                                ), start, length,
                            )
                        }
                        if (link != null && length > start) addStringAnnotation(tag = "URL", annotation = link, start = start, end = length)
                    }
                }
                is Element -> {
                    val tag = n.tagName().lowercase()
                    val href = if (tag == "a") n.attr("href").takeIf { it.startsWith("http") } else null
                    val isBold = bold || tag in setOf("strong", "b")
                    val isItalic = italic || tag in setOf("em", "i")
                    if (tag == "br") append("\n")
                    n.childNodes().forEach { walk(it, isBold, isItalic, href ?: link) }
                }
                else -> n.childNodes().forEach { walk(it, bold, italic, link) }
            }
        }
        root.childNodes().forEach { walk(it, false, false, null) }
        // also handle root itself being an inline element with text children already covered
        if (length == 0 && root is Element) {
            val t = root.text().trim()
            if (t.isNotBlank()) append(t)
        }
    }

    @Suppress("unused") private val accent = AmberSun
}
