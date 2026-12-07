package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.maya.engine.OfflineCommandRouter
import com.example.maya.export.AndroidProjectZipExporter
import com.example.maya.model.MayaAction
import com.example.maya.model.MayaSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Maya AI", appName)
    }

    @Test
    fun `offline command router handles Hindi call and app launch with shopkeeper reply`() {
        val router = OfflineCommandRouter()
        val settings = MayaSettings()

        val callResult = router.route("पापा जी को कॉल लगाओ", settings)
        assertTrue(callResult.spokenReply.contains("अक्षय बॉस"))
        assertTrue(callResult.action is MayaAction.MakeCall)
        assertEquals("+919876543210", (callResult.action as MayaAction.MakeCall).phoneNumber)

        val appResult = router.route("WhatsApp खोलो", settings)
        assertTrue(appResult.spokenReply.contains("WhatsApp"))
        assertTrue(appResult.action is MayaAction.OpenApp)
        assertEquals("com.whatsapp", (appResult.action as MayaAction.OpenApp).packageName)

        val torchResult = router.route("टॉर्च जलाओ", settings)
        assertEquals(MayaAction.ToggleFlashlight(true), torchResult.action)
    }

    @Test
    fun `zip exporter bundles all required native Android and GitHub Actions files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exporter = AndroidProjectZipExporter(context)
        val baos = ByteArrayOutputStream()
        exporter.writeZipToStream(baos)

        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                entry = zis.nextEntry
            }
        }

        val requiredFiles = listOf(
            ".github/workflows/build.yml",
            "settings.gradle",
            "build.gradle",
            "gradle.properties",
            "app/build.gradle",
            "app/src/main/AndroidManifest.xml",
            "app/src/main/java/com/akshay/maya/MainActivity.kt",
            "app/src/main/java/com/akshay/maya/OverlayService.kt",
            "app/src/main/java/com/akshay/maya/MayaAssistService.kt",
            "app/src/main/res/xml/assist_service.xml",
            "app/src/main/assets/index.html",
            "app/src/main/assets/maya_default_avatar.png"
        )
        requiredFiles.forEach { path ->
            assertTrue("Missing ZIP entry: $path", entries.contains(path))
        }
    }
}
