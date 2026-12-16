package ohi.andre.consolelauncher.terminal

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import ohi.andre.consolelauncher.theming.LookColors

/** Commands describe their output with Android's text spans; this turns them into Compose's, and back from escape codes. */
object TerminalText {
    /** [text] with its escape codes replaced by spans. [foreground] and [background] are the terminal's own colours. */
    @JvmStatic
    fun fromAnsi(text: String, palette: List<Int>, foreground: Int, background: Int): CharSequence {
        if (!Ansi.needed(text)) return text
        val out = SpannableStringBuilder()
        for (run in Ansi.parse(text, palette)) {
            val start = out.length
            out.append(run.text)
            fun span(what: Any) = out.setSpan(what, start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            val s = run.style
            val front = if (s.inverse) s.background ?: background else s.foreground
            val back = if (s.inverse) s.foreground ?: foreground else s.background
            if (s.dim) span(ForegroundColorSpan(LookColors.dim(front ?: foreground, back ?: background)))
            else if (front != null) span(ForegroundColorSpan(front))
            if (back != null) span(BackgroundColorSpan(back))
            if (s.bold || s.italic) span(StyleSpan((if (s.bold) Typeface.BOLD else 0) or (if (s.italic) Typeface.ITALIC else 0)))
            if (s.underline) span(UnderlineSpan())
            if (s.strike) span(StrikethroughSpan())
        }
        return out
    }

    /** [recolor] gets each of the text's colours and returns the one to show. */
    fun annotate(text: CharSequence, density: Density, recolor: (Int) -> Int): AnnotatedString {
        if (text !is Spanned) return AnnotatedString(text.toString())
        val builder = AnnotatedString.Builder(text.toString())
        for (span in text.getSpans(0, text.length, Any::class.java)) {
            val style = when (span) {
                is ForegroundColorSpan -> SpanStyle(color = Color(recolor(span.foregroundColor)))
                is BackgroundColorSpan -> SpanStyle(background = Color(recolor(span.backgroundColor)))
                is AbsoluteSizeSpan -> SpanStyle(fontSize = with(density) { if (span.dip) (span.size * this.density).toSp() else span.size.toFloat().toSp() })
                is StyleSpan -> SpanStyle(
                    fontWeight = if (span.style and Typeface.BOLD != 0) FontWeight.Bold else null,
                    fontStyle = if (span.style and Typeface.ITALIC != 0) FontStyle.Italic else null,
                )
                is UnderlineSpan -> SpanStyle(textDecoration = TextDecoration.Underline)
                is StrikethroughSpan -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                else -> continue
            }
            val start = text.getSpanStart(span)
            val end = text.getSpanEnd(span)
            if (end > start) builder.addStyle(style, start, end)
        }
        return builder.toAnnotatedString()
    }

    @JvmStatic
    fun clickableAt(text: CharSequence, offset: Int): ClickableSpan? =
        (text as? Spanned)?.getSpans(offset, offset, ClickableSpan::class.java)?.firstOrNull()
}
