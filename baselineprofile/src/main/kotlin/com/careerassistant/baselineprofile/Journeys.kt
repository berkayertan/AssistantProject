package com.careerassistant.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/** The release build's application id. */
const val TARGET_PACKAGE = "com.careerassistant.app"

private val TAB_LABELS = listOf(
    listOf("My CV", "CV'm"),
    listOf("Jobs", "İşler"),
    listOf("Applications", "Başvurular"),
    listOf("Profile", "Profil"),
    listOf("Home", "Ana sayfa"),
)

/** Opens each bottom-bar tab in turn (English or Turkish labels), waiting for the UI to settle. */
fun MacrobenchmarkScope.visitEveryTab() {
    device.wait(Until.hasObject(By.textContains("Home").pkg(TARGET_PACKAGE)), 5_000)
    TAB_LABELS.forEach { labels ->
        val tab = labels.firstNotNullOfOrNull { device.findObject(By.text(it)) } ?: return@forEach
        tab.click()
        device.waitForIdle()
    }
}
