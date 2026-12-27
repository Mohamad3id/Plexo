package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Plexo", appName)
  }

  @Test
  fun `coil image loader stays single instance across repeated activity launches`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    MainActivity.ensureCoilImageLoader(context)
    val firstLoader = Coil.imageLoader(context)
    MainActivity.ensureCoilImageLoader(context)
    val secondLoader = Coil.imageLoader(context)
    assertSame(firstLoader, secondLoader)
  }

  @Test
  fun `plexo home deep link resolves to main activity for google tv channel header`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("plexo://home")).apply {
      addCategory(Intent.CATEGORY_DEFAULT)
      addCategory(Intent.CATEGORY_BROWSABLE)
    }
    val resolved = context.packageManager.resolveActivity(intent, 0)
    assertNotNull(resolved)
    assertEquals(MainActivity::class.java.name, resolved?.activityInfo?.name)
  }

  @Test
  fun `main activity launches exits and reopens cleanly with single coil loader`() {
    val firstController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java)
      .create()
      .start()
      .resume()
    val firstLoader = Coil.imageLoader(firstController.get().applicationContext)
    firstController.pause().stop().destroy()

    val secondController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java)
      .create()
      .start()
      .resume()
    val secondLoader = Coil.imageLoader(secondController.get().applicationContext)
    assertSame(firstLoader, secondLoader)
    secondController.pause().stop().destroy()
  }

  @Test
  fun `qr sync manager generation check ignores stale stop requests`() {
    val currentGen = com.example.data.sync.QrSyncManager.currentLanServerGen()
    // Calling with older generation must safely no-op without throwing
    com.example.data.sync.QrSyncManager.stopLanPairingServer(ifGenerationAtMost = currentGen - 1L)
    val shareGen = com.example.data.sync.QrSyncManager.currentShareServerGen()
    com.example.data.sync.QrSyncManager.stopAppShareServer(ifGenerationAtMost = shareGen - 1L)
  }
}
