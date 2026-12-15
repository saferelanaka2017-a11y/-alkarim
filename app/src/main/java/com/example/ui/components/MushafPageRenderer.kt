package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.window.DialogWindowProvider

object QuranTextFormatter {

    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val divineHighlightTokens = setOf(
        "الله", "لله", "بالله", "تالله", "والله", "فالله", "اللهم", "ولله", "فلله", "ابالله",
        "رب", "ربك", "ربكما", "ربكم", "ربنا", "ربي", "ربه", "ربها", "ربهم",
        "لربك", "لربه", "لربهم", "برب", "بربك", "بربكم", "وربك"
    )

    private val diacriticRegex = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun toArabicIndicDigits(number: Int): String {
        val safe = number.coerceAtLeast(0)
        return buildString {
            safe.toString().forEach { ch ->
                val idx = ch.digitToIntOrNull()
                if (idx != null) append(arabicIndicDigits[idx]) else append(ch)
            }
        }
    }

    internal fun normalizeForDivineCheck(word: String): String {
        val stripped = diacriticRegex.replace(word, "")
        return stripped
            .replace('ٱ', 'ا')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .trim()
    }

    fun normalizeArabicForSearch(text: String): String {
        if (text.isEmpty()) return ""
        val stripped = diacriticRegex.replace(text, "")
        return stripped
            .replace('ٱ', 'ا')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace('٠', '0')
            .replace('١', '1')
            .replace('٢', '2')
            .replace('٣', '3')
            .replace('٤', '4')
            .replace('٥', '5')
            .replace('٦', '6')
            .replace('٧', '7')
            .replace('٨', '8')
            .replace('٩', '9')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    internal fun isDivineToken(word: String): Boolean {
        val cleaned = word.trim(' ', '\u00A0', '،', '؛', '.', '؟', '!', '﴿', '﴾', '(', ')')
        if (cleaned.isEmpty()) return false
        return normalizeForDivineCheck(cleaned) in divineHighlightTokens
    }

    /**
     * Strips leading Bismillah returned inline with Ayah 1 for surahs != 1 && != 9
     * so we can render the ornamental Surah banner + centered Bismillah cleanly.
     */
    fun stripLeadingBismillah(
        rawText: String,
        surahNumber: Int,
        ayahNumber: Int
    ): Pair<Boolean, String> {
        if (ayahNumber != 1 || surahNumber == 1 || surahNumber == 9) {
            return false to rawText.trim()
        }
        val words = rawText.trim().split(Regex("\\s+"))
        if (words.size >= 4) {
            val w0 = normalizeForDivineCheck(words[0])
            val w1 = normalizeForDivineCheck(words[1])
            val w2 = normalizeForDivineCheck(words[2])
            val w3 = normalizeForDivineCheck(words[3])
            if (w0 == "بسم" && w1 == "الله" && w2 == "الرحمن" && w3 == "الرحيم") {
                val remainder = words.drop(4).joinToString(" ").trim()
                return true to remainder
            }
        }
        return true to rawText.trim()
    }

    fun buildHighlightedSpan(
        text: String,
        baseColor: Color,
        highlightColor: Color
    ): AnnotatedString = buildAnnotatedString {
        appendHighlightedTokens(text, baseColor, highlightColor)
    }

    internal fun AnnotatedString.Builder.appendHighlightedTokens(
        text: String,
        baseColor: Color,
        highlightColor: Color
    ) {
        val tokens = text.split(Regex("(?<=\\s)|(?=\\s)"))
        tokens.forEach { token ->
            if (token.isNotBlank() && isDivineToken(token)) {
                withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Normal)) {
                    append(token)
                }
            } else {
                withStyle(SpanStyle(color = baseColor)) {
                    append(token)
                }
            }
        }
    }

    fun buildVerseFlowAnnotatedString(
        verses: List<Pair<Int, String>>,
        surahKey: Int,
        baseColor: Color,
        highlightColor: Color
    ): AnnotatedString = buildAnnotatedString {
        verses.forEachIndexed { idx, (ayahNum, text) ->
            appendHighlightedTokens(text, baseColor, highlightColor)
            append(" ")
            appendInlineContent(inlineId(surahKey, ayahNum), "﴿$ayahNum﴾")
            if (idx < verses.lastIndex) {
                append(" ")
            }
        }
    }

    fun inlineId(surahKey: Int, ayahNum: Int): String = "ayah_${surahKey}_$ayahNum"
}

/**
 * Multi-touch pinch gesture detector that ONLY intercepts events when 2+ pointers are down,
 * preserving single-finger HorizontalPager swipes and vertical scrolling cleanly.
 */
fun Modifier.twoFingerPinchZoom(onZoomFactor: (Float) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2) {
                val zoom = event.calculateZoom()
                if (zoom != 1f) {
                    onZoomFactor(zoom)
                    event.changes.forEach { it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Keeps the device screen lit while reading the Mushaf (both Activity window and Dialog windows),
 * and cleanly releases the wake/screen flag when disabled or disposed.
 */
@Composable
fun KeepScreenOnEffect(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        val dialogWindow = generateSequence(view.parent) { it.parent }
            .filterIsInstance<DialogWindowProvider>()
            .firstOrNull()
            ?.window
        val targetWindow = dialogWindow ?: view.context.findHostActivity()?.window
        if (enabled) {
            view.keepScreenOn = true
            targetWindow?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            view.keepScreenOn = false
            targetWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            view.keepScreenOn = false
            targetWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
