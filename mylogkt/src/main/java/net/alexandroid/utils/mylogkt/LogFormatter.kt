package net.alexandroid.utils.mylogkt

import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pure formatting logic, free of Android dependencies so it can be unit tested on the JVM. */
internal object LogFormatter {
    private const val OBJECT_CLASS = "net.alexandroid.utils.mylogkt.MyLogKt"
    private const val FILE_CLASS = "net.alexandroid.utils.mylogkt.MyLogKtKt"

    private class CachedFormat(val pattern: String, val format: SimpleDateFormat)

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
        return cached.format.format(Date(nowMillis))
    }

    private fun stackTraceToString(t: Throwable): String {
        val sw = StringWriter()
        PrintWriter(sw).use { t.printStackTrace(it) }
        return sw.toString()
    }
}
