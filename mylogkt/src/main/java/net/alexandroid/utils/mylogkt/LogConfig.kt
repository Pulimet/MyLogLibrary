package net.alexandroid.utils.mylogkt

/** Where a custom tag (second argument of the log functions) ends up in Logcat. */
enum class CustomTagMode {
    /** Logcat tag becomes "<tag>><customTag>" (default, backward compatible). */
    APPEND,

    /** Logcat tag becomes just "<customTag>", which keeps exact tag filters working. */
    REPLACE
}

/** Immutable snapshot of all logger settings. Replace it atomically with [MyLogKt.configure]. */
data class LogConfig(
    val tag: String = "MyLog",
    val customTagMode: CustomTagMode = CustomTagMode.APPEND,
    val packageName: String = "",
    // Logs are off by default so release builds never leak data unless explicitly enabled
    val isLogsShown: Boolean = false,
    // When true, logs are printed only if the app is debuggable (requires MyLogKt.init(context))
    val onlyWhenDebuggable: Boolean = false,
    val isThreadNameVisible: Boolean = false,
    val isTimeVisible: Boolean = true,
    val isPackageNameVisible: Boolean = false,
    val isClassNameVisible: Boolean = true,
    val isMethodNameVisible: Boolean = true,
    val isSpacingEnabled: Boolean = true,
    val isLengthShouldWrap: Boolean = true,
    val truncationMarker: String = "…",
    val classNameLength: Int = 15,
    val packageAndClassNameLength: Int = 35,
    val methodNameLength: Int = 15,
    val threadNameLength: Int = 6,
    val timeFormat: String = "HH:mm:ss.SSS"
)

/** Output sink. The default one writes to Logcat, replace it to redirect or capture logs. */
fun interface LogPrinter {
    fun print(level: Int, tag: String, message: String)
}
