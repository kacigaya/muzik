package app.muzik.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.kit.theme.Space
import app.kit.ui.AboutDeveloperRow
import app.kit.ui.AboutLinkRow
import app.kit.ui.AboutScreen
import app.kit.ui.LicenseGroup
import app.kit.ui.LicenseTextScreen
import app.kit.ui.LicensesScreen
import app.kit.ui.SettingsGroup as KitSettingsGroup
import app.muzik.BuildConfig
import app.muzik.R
import app.muzik.data.LicenseKind
import app.muzik.data.OPEN_SOURCE

private const val SOURCE_URL = "https://github.com/kacigaya/muzik"
private const val DEVELOPER_URL = "https://github.com/kacigaya"

private val GROUPS = OPEN_SOURCE.map { (kind, entries) -> LicenseGroup(kind.title, entries) }
private val COMPONENTS = OPEN_SOURCE.values.sumOf { it.size }

@Composable
private fun kitPage() = Modifier.consumeWindowInsets(PaddingValues(bottom = LocalMiniPlayerInset.current))

@Composable
private fun kitPadding() = PaddingValues(
    start = Space.ScreenMargin,
    top = Space.S8,
    end = Space.ScreenMargin,
    bottom = Space.S8 + LocalMiniPlayerInset.current,
)

private fun UriHandler.openLink(url: String) {
    try {
        openUri(url)
    } catch (_: IllegalArgumentException) {
    }
}

@Composable
internal fun AboutPage(onBack: () -> Unit, openText: (LicenseTextKey) -> Unit, openLicenses: () -> Unit) {
    val uri = LocalUriHandler.current
    val open = painterResource(R.drawable.ic_open_in_new)
    val chevron = painterResource(R.drawable.ic_chevron_right)
    val appLicense = stringResource(R.string.about_app_license, stringResource(R.string.app_name))
    AboutScreen(
        title = stringResource(R.string.about),
        appName = stringResource(R.string.app_name),
        version = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        modifier = kitPage(),
        contentPadding = kitPadding(),
    ) {
        item(key = "developer") {
            KitSettingsGroup(title = stringResource(R.string.about_developer)) {
                AboutDeveloperRow(stringResource(R.string.developer_name), stringResource(R.string.developer_profile), open, { uri.openLink(DEVELOPER_URL) })
            }
        }
        item(key = "credits") {
            KitSettingsGroup(title = stringResource(R.string.about_credits)) {
                AboutLinkRow(stringResource(R.string.about_source_code), stringResource(R.string.about_source_code_summary), open, { uri.openLink(SOURCE_URL) }, icon = painterResource(R.drawable.ic_code), index = 0, count = 3)
                AboutLinkRow(appLicense, LicenseKind.GPL_3.title, chevron, { openText(LicenseTextKey(appLicense, LicenseKind.GPL_3)) }, icon = painterResource(R.drawable.ic_license), index = 1, count = 3)
                AboutLinkRow(
                    stringResource(R.string.about_open_source),
                    stringResource(
                        R.string.about_open_source_summary,
                        pluralStringResource(R.plurals.components, COMPONENTS, COMPONENTS),
                        OPEN_SOURCE.keys.joinToString { it.short },
                    ),
                    chevron,
                    openLicenses,
                    icon = painterResource(R.drawable.ic_description),
                    index = 2,
                    count = 3,
                )
            }
        }
    }
}

@Composable
internal fun LicensesPage(onBack: () -> Unit, openText: (LicenseTextKey) -> Unit) {
    LicensesScreen(
        title = stringResource(R.string.licenses),
        subtitle = pluralStringResource(R.plurals.open_source_components, COMPONENTS, COMPONENTS),
        groups = GROUPS,
        onOpen = { group, entry -> openText(LicenseTextKey(entry.name, LicenseKind.entries.first { it.title == group.license })) },
        openIcon = painterResource(R.drawable.ic_chevron_right),
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        modifier = kitPage(),
        contentPadding = kitPadding(),
    )
}

@Composable
internal fun LicenseTextPage(key: LicenseTextKey, onBack: () -> Unit) {
    val resources = LocalContext.current.resources
    val paragraphs = remember(key.kind) {
        resources.openRawResource(key.kind.text).bufferedReader().use { it.readText() }
            .split(Regex("\\n\\s*\\n"))
            .map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() }.trim() }
            .filter { it.isNotEmpty() }
    }
    LicenseTextScreen(
        title = key.title,
        subtitle = key.kind.title,
        paragraphs = paragraphs,
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        modifier = kitPage(),
        contentPadding = kitPadding(),
    )
}
