package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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
  fun `application is PlexoApplication and main activity uses singleTask launch mode`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(context is PlexoApplication)
    val component = android.content.ComponentName(context, MainActivity::class.java)
    val activityInfo = context.packageManager.getActivityInfo(component, 0)
    assertEquals(ActivityInfo.LAUNCH_SINGLE_TASK, activityInfo.launchMode)
    assertTrue(activityInfo.exported)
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
    val mainIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val firstController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, mainIntent)
      .create()
      .start()
      .resume()
    val firstLoader = Coil.imageLoader(firstController.get().applicationContext)

    // Warm relaunch via launcher icon after backgrounding
    firstController.pause().stop()
    firstController.newIntent(mainIntent).start().resume()
    assertSame(firstLoader, Coil.imageLoader(firstController.get().applicationContext))
    firstController.pause().stop().destroy()

    // Cold relaunch after full destruction
    val secondController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, mainIntent)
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

  @Test
  fun `tv channel publisher checks provider availability safely without throwing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.tv.PlexoTvChannelPublisher.resetProviderAvailabilityCacheForTest()
    val available = com.example.tv.PlexoTvChannelPublisher.isTvProviderAvailable(context)
    assertEquals(false, available)
    assertEquals(null, com.example.tv.PlexoTvChannelPublisher.ensureDefaultChannelExists(context, true))
  }

  @Test
  fun `google tv banner and notification monochrome icon are configured`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val component = android.content.ComponentName(context, MainActivity::class.java)
    val info = context.packageManager.getActivityInfo(component, 0)
    assertEquals(R.drawable.tv_banner, info.banner)
    assertNotNull(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.tv_banner))
    assertNotNull(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_stat_plexo))
  }

  @Test
  fun `crash report helper reads formats and clears persisted crash diagnostics`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    PlexoApplication.clearLastCrashReport(context)
    assertEquals(null, PlexoApplication.readLastCrashReport(context))

    context.getSharedPreferences(PlexoApplication.CRASH_PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putLong(PlexoApplication.KEY_LAST_CRASH_TIME_MS, 123456L)
      .putString(PlexoApplication.KEY_LAST_CRASH_THREAD, "main")
      .putString(PlexoApplication.KEY_LAST_CRASH_MESSAGE, "Test crash boom")
      .putString(PlexoApplication.KEY_LAST_CRASH_TRACE, "java.lang.IllegalStateException: Test")
      .commit()

    val report = PlexoApplication.readLastCrashReport(context)
    assertNotNull(report)
    assertEquals("main", report?.threadName)
    assertEquals("Test crash boom", report?.message)
    assertTrue(report?.toCopyableText()?.contains("Test crash boom") == true)

    PlexoApplication.clearLastCrashReport(context)
    assertEquals(null, PlexoApplication.readLastCrashReport(context))
  }

  @Test
  fun `control panel network type detection never throws`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val result = com.example.data.sync.ControlPanelService.detectNetworkType(context)
    assertTrue(result.isNotBlank())
  }

  @Test
  fun `both mobile and leanback launchers resolve to main activity cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager

    val mobileIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val mobileMatches = pm.queryIntentActivities(mobileIntent, 0)
    assertTrue(mobileMatches.any { it.activityInfo.name == MainActivity::class.java.name })

    val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
    val leanbackMatches = pm.queryIntentActivities(leanbackIntent, 0)
    assertTrue(leanbackMatches.any { it.activityInfo.name == MainActivity::class.java.name })
  }

  @Test
  fun `main activity handles leanback relaunch and finishAndRemoveTask cleanly`() {
    val leanbackIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
    }
    val firstController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, leanbackIntent)
      .create()
      .start()
      .resume()
    val firstLoader = Coil.imageLoader(firstController.get().applicationContext)

    firstController.pause().stop()
    firstController.newIntent(leanbackIntent).start().resume()
    firstController.get().finishAndRemoveTask()
    firstController.pause().stop().destroy()

    val secondController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, leanbackIntent)
      .create()
      .start()
      .resume()
    assertSame(firstLoader, Coil.imageLoader(secondController.get().applicationContext))
    secondController.pause().stop().destroy()
  }

  @Test
  fun `recordCrashReport persists throwable details for next launch diagnostics`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    PlexoApplication.clearLastCrashReport(context)
    PlexoApplication.recordCrashReport(context, "main", IllegalStateException("Launch error test"))

    val report = PlexoApplication.readLastCrashReport(context)
    assertNotNull(report)
    assertEquals("main", report?.threadName)
    assertEquals("Launch error test", report?.message)
    assertTrue(report?.stackTrace?.contains("IllegalStateException") == true)
    PlexoApplication.clearLastCrashReport(context)
  }
}
