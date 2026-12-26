package app.muzik.data

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import app.kit.ui.LicenseEntry
import app.muzik.R

enum class LicenseKind(val title: String, val short: String, @RawRes val text: Int, @StringRes val summary: Int) {
    APACHE_2("Apache License 2.0", "Apache 2.0", R.raw.license_apache_2_0, R.string.license_apache_2_0_summary),
    GPL_3("GNU GPL 3.0", "GPL 3.0", R.raw.license_gpl_3_0, R.string.license_gpl_3_0_summary),
    LGPL_2_1("GNU LGPL 2.1", "LGPL 2.1", R.raw.license_lgpl_2_1, R.string.license_lgpl_2_1_summary),
    GPL_2_CE("GNU GPL 2.0 with Classpath Exception", "GPL 2.0 CE", R.raw.license_gpl_2_0_ce, R.string.license_gpl_2_0_ce_summary),
    MPL_2("Mozilla Public License 2.0", "MPL 2.0", R.raw.license_mpl_2_0, R.string.license_mpl_2_0_summary),
    BSD_3("BSD 3-Clause License", "BSD 3-Clause", R.raw.license_bsd_3_clause, R.string.license_bsd_3_clause_summary),
    MIT("MIT License", "MIT", R.raw.license_mit, R.string.license_mit_summary),
    OFL("SIL Open Font License 1.1", "OFL 1.1", R.raw.license_ofl_1_1, R.string.license_ofl_1_1_summary),
}

val OPEN_SOURCE: Map<LicenseKind, List<LicenseEntry>> = linkedMapOf(
    LicenseKind.APACHE_2 to listOf(
        LicenseEntry("Accompanist Drawable Painter", "0.37.3"),
        LicenseEntry("AndroidX Activity", "1.13.0"),
        LicenseEntry("AndroidX Annotation", "1.10.0"),
        LicenseEntry("AndroidX AppCompat Resources", "1.7.1"),
        LicenseEntry("AndroidX Arch Core", "2.2.0"),
        LicenseEntry("AndroidX Autofill", "1.0.0"),
        LicenseEntry("AndroidX Collection", "1.6.0"),
        LicenseEntry("AndroidX Concurrent", "1.2.0"),
        LicenseEntry("AndroidX Core", "1.19.1"),
        LicenseEntry("AndroidX CustomView", "1.0.0"),
        LicenseEntry("AndroidX Emoji2", "1.7.0"),
        LicenseEntry("AndroidX ExifInterface", "1.4.2"),
        LicenseEntry("AndroidX Graphics", "Shapes 1.0.1 · Path 1.1.0"),
        LicenseEntry("AndroidX Interpolator", "1.0.0"),
        LicenseEntry("AndroidX Lifecycle", "2.11.1"),
        LicenseEntry("AndroidX Media", "1.7.0"),
        LicenseEntry("AndroidX NavigationEvent", "1.1.1"),
        LicenseEntry("AndroidX ProfileInstaller", "1.4.1"),
        LicenseEntry("AndroidX SavedState", "1.5.0"),
        LicenseEntry("AndroidX SQLite", "2.6.2"),
        LicenseEntry("AndroidX Startup", "1.2.0"),
        LicenseEntry("AndroidX Tracing", "1.2.0"),
        LicenseEntry("AndroidX VectorDrawable", "1.1.0"),
        LicenseEntry("AndroidX VersionedParcelable", "1.1.1"),
        LicenseEntry("AndroidX WindowManager", "1.5.0"),
        LicenseEntry("Coil", "3.7.0"),
        LicenseEntry("Compose Multiplatform", "1.12.0 · Lifecycle 2.9.6 · SavedState 1.3.6"),
        LicenseEntry("Error Prone annotations", "2.52.0"),
        LicenseEntry("Guava", "33.8.0"),
        LicenseEntry("J2ObjC annotations", "3.1"),
        LicenseEntry("JetBrains Java annotations", "23.0.0"),
        LicenseEntry("Jetpack Compose and Material 3", "BOM 2026.12.00"),
        LicenseEntry("JSpecify", "1.0.1"),
        LicenseEntry("JSR 305 annotations", "3.0.2"),
        LicenseEntry("Kotlin coroutines", "1.11.0"),
        LicenseEntry("Kotlin standard library", "2.5.0"),
        LicenseEntry("kotlinx.serialization", "1.13.0"),
        LicenseEntry("Media3", "1.11.1"),
        LicenseEntry("nanojson (NewPipe fork)", "e9d656d"),
        LicenseEntry("Navigation 3", "1.2.2"),
        LicenseEntry("OkHttp", "5.5.1"),
        LicenseEntry("Okio", "3.18.1"),
        LicenseEntry("Room", "2.8.5"),
        LicenseEntry("WorkManager", "2.12.0"),
    ),
    LicenseKind.GPL_3 to listOf(LicenseEntry("NewPipe Extractor", "v0.27.1")),
    LicenseKind.LGPL_2_1 to listOf(LicenseEntry("jaudiotagger", "3.0.1")),
    LicenseKind.GPL_2_CE to listOf(LicenseEntry("Java library desugaring", "2.1.5")),
    LicenseKind.MPL_2 to listOf(LicenseEntry("Rhino", "1.8.1")),
    LicenseKind.BSD_3 to listOf(
        LicenseEntry("Protocol Buffers", "Java Lite 4.36.2"),
        LicenseEntry("Rhino number conversion, from V8", "1.8.1"),
    ),
    LicenseKind.MIT to listOf(
        LicenseEntry("jsoup", "1.24.1"),
        LicenseEntry("Rhino number-to-string code", "1.8.1"),
    ),
    LicenseKind.OFL to listOf(LicenseEntry("Allo typeface", "1.204")),
)
