package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.widget.MiqatWidgetReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
        assertEquals("alkarim", appName)
    }

    @Test
    fun `miqat widget receiver is declared in manifest with provider metadata`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName)
        @Suppress("DEPRECATION")
        val receivers = context.packageManager.queryBroadcastReceivers(
            intent,
            PackageManager.GET_META_DATA
        )
        val widgetReceiver = receivers.firstOrNull {
            it.activityInfo.name == MiqatWidgetReceiver::class.java.name
        }
        assertNotNull("MiqatWidgetReceiver should be declared in AndroidManifest", widgetReceiver)
        val providerResId = widgetReceiver?.activityInfo?.metaData?.getInt("android.appwidget.provider")
        assertEquals(R.xml.miqat_widget_info, providerResId)
    }
}
