package net.alexandroid.utils.mylogkt

import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pure formatting logic, free of Android dependencies so it can be unit tested on the JVM. */
internal object LogFormatter {
    // Derived from the class itself so the names stay correct if the class is ever renamed or moved
    private val OBJECT_CLASS: String = MyLogKt::class.java.name
    private val FILE_CLASS: String = OBJECT_CLASS + "Kt"

    /** Logcat drops everything above roughly 4000 bytes per entry. */
    const val MAX_CHUNK_LENGTH = 4000

    private class CachedFormat(val pattern: String, val format: SimpleDateFormat, val date: Date = Date())

    private val timeFormatter = ThreadLocal<CachedFormat?>()

    fun findCaller(stackTrace: Array<StackTraceElement>?): StackTraceElement? =
        stackTrace?.firstOrNull { it.className != OBJECT_CLASS && it.className != FILE_CLASS }

    fun resolveTag(config: LogConfig, customTag: String?): String = when {
        customTag == null -> config.tag
        config.customTagMode == CustomTagMode.REPLACE -> customTag
        else -> "${config.tag}>$customTag"
    }

    fun format(
        config: LogConfig,
        element: StackTraceElement?,
        msg: String,
        t: Throwable?,
        nowMillis: Long,
        threadName: String
    ): String {
        val result = StringBuilder()

        if (config.isTimeVisible) result.append(formatTime(config.timeFormat, nowMillis)).append(" - ")
        if (config.isThreadNameVisible) {
            result.append("T:")
            appendPadded(result, config, threadName, config.threadNameLength, truncate = false)
            result.append(" | ")
        }
        if (element != null) {
            if (config.isClassNameVisible) appendClassName(config, element, result)
            if (config.isMethodNameVisible) appendMethodName(config, element, result)
        }

        if (msg.isNotEmpty()) result.append("=> ").append(msg)
        if (t != null) result.append("\n Throwable: ").append(stackTraceToString(t))
        return result.toString()
    }

    /** Splits [text] into pieces of at most [maxLength] chars, preferring line boundaries. */
    fun chunk(text: String, maxLength: Int = MAX_CHUNK_LENGTH): List<String> {
        require(maxLength > 0) { "maxLength must be positive" }
        if (text.length <= maxLength) return listOf(text)
        val chunks = ArrayList<String>()
        var start = 0
        while (start < text.length) {
            var end = minOf(start + maxLength, text.length)
            if (end < text.length) {
                val newline = text.lastIndexOf('\n', end - 1)
                if (newline > start) end = newline + 1
            }
            chunks.add(text.substring(start, end))
            start = end
        }
        return chunks
    }

    fun truncate(text: String, maxLength: Int, marker: String): String {
        if (text.length <= maxLength) return text
        if (maxLength <= marker.length) return text.substring(0, maxLength.coerceAtLeast(0))
        return text.substring(0, maxLength - marker.length) + marker
    }

    private fun appendClassName(config: LogConfig, element: StackTraceElement, result: StringBuilder) {
        val fullName = element.className
        val maxLength = if (config.isPackageNameVisible) config.packageAndClassNameLength else config.classNameLength
        val name = if (config.isPackageNameVisible) {
            fullName.replace(config.packageName, "")
        } else {
            fullName.substring(fullName.lastIndexOf('.') + 1)
        }
        appendPadded(result, config, name, maxLength)
        result.append(" # ")
    }

    private fun appendMethodName(config: LogConfig, element: StackTraceElement, result: StringBuilder) {
        val name = if (config.isLengthShouldWrap) {
            truncate(element.methodName, config.methodNameLength, config.truncationMarker)
        } else {
            element.methodName
        }
        result.append(name).append("()")
        pad(result, config, config.methodNameLength - name.length)
    }

    private fun appendPadded(
        result: StringBuilder,
        config: LogConfig,
        text: String,
        maxLength: Int,
        truncate: Boolean = true
    ) {
        val shown = if (truncate && config.isLengthShouldWrap) truncate(text, maxLength, config.truncationMarker) else text
        result.append(shown)
        pad(result, config, maxLength - shown.length)
    }

    private fun pad(result: StringBuilder, config: LogConfig, spaces: Int) {
        if (!config.isSpacingEnabled) return
        for (i in 0 until spaces) result.append(' ')
    }

    private fun formatTime(pattern: String, nowMillis: Long): String {
        var cached = timeFormatter.get()
        if (cached == null || cached.pattern != pattern) {
            cached = CachedFormat(pattern, SimpleDateFormat(pattern, Locale.getDefault()))
            timeFormatter.set(cached)
        }
        cached.date.time = nowMillis
        return cached.format.format(cached.date)
    }

    private fun stackTraceToString(t: Throwable): String {
        val sw = StringWriter()
        PrintWriter(sw).use { t.printStackTrace(it) }
        return sw.toString()
    }
}
