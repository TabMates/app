package de.tabmates.androidapp

import android.app.Application
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [Build.VERSION_CODES.TIRAMISU])
class MainActivityNotificationPermissionTest {
    @Test
    fun onCreate_doesNotAskForNotificationPermission() {
        val activity =
            Robolectric
                .buildActivity(MainActivity::class.java)
                .create()
                .get()

        // Asking is tied to a signed-in session, see App(signedInContent).
        assertNull(shadowOf(activity).lastRequestedPermission)
    }
}
