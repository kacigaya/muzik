package app.muzik.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccessibilityChecksTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun checksCatchASmallUnnamedButton() {
        compose.enableAccessibilityChecks()
        compose.setContent { Box(Modifier.size(20.dp).clickable {}) }
        assertThrows(RuntimeException::class.java) { compose.onRoot().tryPerformAccessibilityChecks() }
    }
}
