<div align="center">

# MyLog

**A tiny Android logger that tells you where every log came from.**

Time, thread, class and method, aligned in neat columns, right in Logcat.

[![Android Arsenal](https://img.shields.io/badge/Android%20Arsenal-MyLog-brightgreen.svg?style=flat)](https://android-arsenal.com/details/1/6422)
[![](https://jitpack.io/v/Pulimet/MyLogLibrary.svg)](https://jitpack.io/#Pulimet/MyLogLibrary)
[![License](https://img.shields.io/badge/license-Apache%202-green.svg)](https://www.apache.org/licenses/LICENSE-2.0)

[Quick start](#quick-start) | [Usage](#usage) | [Configuration](#configuration) | [Release builds](#release-builds) | [Logcat setup](#logcat-setup) | [Java version](#java-version-deprecated) | [Changelog](#changelog)

</div>

<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/6.PNG">

## Why MyLog

- **Zero boilerplate.** `logD("hello")` prints `MainActivity # onCreate() => hello`. No tag constants.
- **Readable columns.** Class, method and thread names are padded and truncated (with `…`) so lines align.
- **Safe by default.** Logs are off until you turn them on, so a release build never leaks data by accident.
- **Cheap when disabled.** Lazy `logD { ... }` (and `debug { ... }`) overloads skip building the message entirely.
- **Release safe.** Optional `onlyWhenDebuggable` mode and R8-friendly rules.
- **Testable.** Immutable config, atomic updates, and a replaceable output sink.
- **Small.** Pure Kotlin, no dependencies besides the Android SDK. minSdk 21.

## Quick start

**1. Add the dependency** via [JitPack](https://jitpack.io/#Pulimet/MyLogLibrary).

In `settings.gradle(.kts)`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

In your app module:

```kotlin
dependencies {
    implementation("com.github.Pulimet.MyLogLibrary:mylogkt:2.1.0")
}
```

**2. Enable logging** once, for example in your `Application` class:

```kotlin
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MyLogKt.isLogsShown = BuildConfig.DEBUG // logs are OFF by default
    }
}
```

Register it in `AndroidManifest.xml`:

```xml
<application android:name=".MyApplication" ... />
```

**3. Log:**

```kotlin
logD("Hello")
```

```
D/MyLog: 06:48:48.873 - MainActivity    # onCreate()       => Hello
```

## Usage

```kotlin
// Levels
logV("verbose")
logD("debug")
logI("info")
logW("warning")
logE("error")
logA("assert")

// Readable aliases
verbose("..."); debug("..."); info("..."); warn("...")

// Lazy message: the lambda runs only when logs are enabled.
// Prefer it over string templates: logD("x $obj") builds the string even when logs are off.
logD { "Expensive " + computeSomething() }
debug { "Same for the readable aliases" }

// Custom tag
logD("Custom tag example", "CustomTag")

// Exceptions
logE("Something failed", t = NullPointerException())
```

> `error()` is intentionally not provided, it would shadow `kotlin.error()`. Use `logE`.

### Custom tag modes

| Mode | Logcat tag for `logD("m", "Net")` | Use it for |
|---|---|---|
| `APPEND` (default) | `MyLog>Net` | Keeping the base tag visible |
| `REPLACE` | `Net` | Exact `tag:Net` filters in Logcat |

```kotlin
MyLogKt.customTagMode = CustomTagMode.REPLACE
```

## Configuration

Every setting is optional. Change them one by one:

```kotlin
MyLogKt.tag = "MyApp"
MyLogKt.isThreadNameVisible = true
```

or replace several at once, atomically and thread safe:

```kotlin
MyLogKt.configure {
    copy(
        tag = "MyApp",
        isLogsShown = BuildConfig.DEBUG,
        isThreadNameVisible = true,
        timeFormat = "HH:mm:ss"
    )
}
```

| Setting | Default | Description |
|---|---|---|
| `isLogsShown` | `false` | Master switch |
| `onlyWhenDebuggable` | `false` | Print only if the app is debuggable (call `MyLogKt.init(context)` first, otherwise logs stay off) |
| `tag` | `"MyLog"` | Logcat tag |
| `customTagMode` | `APPEND` | How a custom tag combines with `tag` |
| `isTimeVisible` | `true` | Prefix with time |
| `timeFormat` | `"HH:mm:ss.SSS"` | `SimpleDateFormat` pattern |
| `isThreadNameVisible` | `false` | Show `T:<thread>` |
| `isClassNameVisible` | `true` | Show the calling class |
| `isMethodNameVisible` | `true` | Show the calling method |
| `isPackageNameVisible` | `false` | Show the package path instead of the bare class name |
| `packageName` | `""` | Your app package, stripped from the path (set to `packageName` when package names are visible) |
| `isSpacingEnabled` | `true` | Pad columns so lines align |
| `isLengthShouldWrap` | `true` | Truncate names that exceed their column width |
| `truncationMarker` | `"…"` | Suffix of a truncated name |
| `classNameLength` | `15` | Class column width |
| `packageAndClassNameLength` | `35` | Class column width when the package is visible |
| `methodNameLength` | `15` | Method column width |
| `threadNameLength` | `6` | Thread column width (padding only) |

### Visual examples

Package name visible:

```kotlin
MyLogKt.isPackageNameVisible = true
```
<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/7.PNG">

Time hidden:

```kotlin
MyLogKt.isTimeVisible = false
```
<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/8.PNG">

Thread name visible:

```kotlin
MyLogKt.isThreadNameVisible = true
```
<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/9.PNG">

### Redirecting output

Logs go to Logcat by default. Replace the sink to capture or forward them (for example in tests). Every message passes through it, so only assign trusted code:

```kotlin
MyLogKt.printer = LogPrinter { level, tag, message ->
    // level is an android.util.Log priority
}
```

Each property setter copies the whole config. For several changes prefer one `configure { }` call.

### Performance notes

Caller class and method names come from a stack trace captured on every enabled call. If you do not need them, hide both and the capture is skipped:

```kotlin
MyLogKt.configure { copy(isClassNameVisible = false, isMethodNameVisible = false) }
```

The default printer splits messages longer than about 4000 characters (for example long stack traces) into several Logcat lines, preferring line boundaries, so nothing is cut off.

## Release builds

Logs are disabled by default, so nothing prints unless you enable them. For extra safety, call `MyLogKt.init(this)` and set `MyLogKt.onlyWhenDebuggable = true`: logs then print only in debuggable builds, even if `isLogsShown` is `true`.

The library ships consumer R8 rules that keep the `MyLogKt` class names, which caller detection relies on. To also remove the calls from your release bytecode, add ProGuard/R8 rules to your app:

```proguard
# Remove every MyLog call
-assumenosideeffects class net.alexandroid.utils.mylogkt.MyLogKtKt { *; }

# Or remove only specific ones
-assumenosideeffects class net.alexandroid.utils.mylogkt.MyLogKtKt {
    public static *** logD$default(...);
    public static *** logV$default(...);
}
```

## Logcat setup

Make Logcat show only what MyLog prints.

<details>
<summary>Remove the Logcat header</summary>

Usually logs look like this:

<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/1.PNG">

Open Configure Logcat Header:

<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/2.PNG">

Uncheck all options and press OK:

<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/3.PNG">

Now your logs look like this:

<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/4.PNG">

MyLog already prints a time stamp, so hiding the Logcat one avoids duplicates. From a terminal, `adb logcat -v brief` does the same.

</details>

<details>
<summary>Customize the color scheme</summary>

File -> Settings -> Editor -> Colors & Fonts -> Android Logcat

<img src="https://raw.githubusercontent.com/Pulimet/MyLogLibrary/master/art/5.PNG">

</details>

## Sample app

The `app` module demonstrates every option, in both Kotlin and Java. Open the project in Android Studio and run it, then tap the floating button to print the demo logs.

## Development

Requires JDK 21 and the Android SDK (compileSdk 36). Continuous integration runs tests, lint and the sample build on every push.

```sh
./gradlew testDebugUnitTest                  # unit tests (JVM)
./gradlew :mylogkt:connectedDebugAndroidTest # Logcat test on a device or emulator
./gradlew assembleDebug                      # build the sample app
./gradlew publishToMavenLocal                # publish both libraries locally
```

## Java version (deprecated)

The original Java logger is kept for existing users and receives no new features. It is planned for removal in the next major release. New projects should use the Kotlin version above.

```groovy
dependencies {
    implementation 'com.github.Pulimet.MyLogLibrary:mylog:2.1.0'
}
```

```java
public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        MyLog.init(this, "MyLog", BuildConfig.DEBUG); // Context, tag, show logs?
    }
}
```

```java
MyLog.setTag("STATIC CUSTOM TAG");
MyLog.d("Empty 1");
MyLog.d("CustomTag", "Custom tag example message");
MyLog.e("Show Exception", new NullPointerException());

MyLog.setPackageNameVisibility(true);
MyLog.setIsTimeVisible(false);
MyLog.setThreadIdVisibility(true);
```

## Changelog

| Version | Notes |
|---|---|
| 2.1.0 | Consumer R8 rules keep the class names used for caller detection (fixes wrong class and method names in obfuscated apps). Lazy `verbose {}`, `debug {}`, `info {}`, `warn {}` overloads. `onlyWhenDebuggable` and `MyLogKt.init(context)`. `MyLogKt.isEnabled`. Default printer splits long messages so Logcat does not truncate them. Cheaper time formatting. CI also builds the minified release sample. Java artifact `mylog` 1.6.1 (version bump only) |
| 2.0.0 | Distributed through JitPack (jCenter is closed), new coordinates `com.github.Pulimet.MyLogLibrary:mylogkt`; the deprecated Java artifact `mylog` ships under the same tag. Immutable `LogConfig` with atomic `MyLogKt.configure {}`. `customTagMode`, `truncationMarker`, lazy `logX {}` overloads, replaceable `printer`. **Breaking:** logs are off by default, the `error` alias is removed. Fixed a crash on short stack traces, exact caller class matching, thread safe settings, cached time formatter. Built with AGP 9 and Kotlin 2.5 |
| 1.13 (Kotlin) | Added `debug`, `info`, `warn`, `error`, `verbose` functions |
| 1.12 (Kotlin) | More configuration options |
| 1.11 (Kotlin) | Refactoring, class and method name wrapping |
| 1.9 (Kotlin) | Allow logging functions with an empty message |
| 1.8 (Kotlin) | Removed `init`, thread name instead of thread id |
| 1.7 (Kotlin) | Bug fixes |
| 1.5 | Bug fix, Kotlin version |
| 1.4 | Custom tag support |
| 1.3 | AndroidX migration, target 29 |
| 1.2 | `MyLog.e(String msg, Throwable t)` (by @davidHarush), 2 new constructors |

## More

[Medium article about this library](https://bit.ly/2Noc2SO)

## License

```
Copyright 2017 Alexey Korolev

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
