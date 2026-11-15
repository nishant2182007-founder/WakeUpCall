package com.example

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name and version metadata from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Wake Up Call", appName)

        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.1.0", BuildConfig.VERSION_NAME)

        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        assertEquals("com.aistudio.rise500.s26kxp", packageInfo.packageName)
        assertEquals("1.1.0", packageInfo.versionName)
        @Suppress("DEPRECATION")
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode.toInt()
        } else {
            packageInfo.versionCode
        }
        assertEquals(2, versionCode)
    }
}
