package dev.personal.expensetracker

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrivacyTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `app never asks for network access`() {
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toList()

        assertFalse(requested.toString(), "android.permission.INTERNET" in requested)
        assertFalse(requested.toString(), "android.permission.ACCESS_NETWORK_STATE" in requested)
    }

    @Test
    fun `cloud backup is off`() {
        assertEquals(0, context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
