package com.uad.android.data.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecurityPolicyTest {

    @Test
    fun `allowlists safe package manager commands`() {
        assertEquals(
            listOf("pm", "uninstall", "--user", "0", "com.heytap.browser"),
            PackageCommandPolicy.parseAllowedCommand("pm uninstall --user 0 com.heytap.browser")
        )
        assertEquals(
            listOf("pm", "disable-user", "--user", "0", "com.vivo.appstore"),
            PackageCommandPolicy.parseAllowedCommand("pm disable-user --user 0 com.vivo.appstore")
        )
        assertEquals(
            listOf("pm", "enable", "com.heytap.browser"),
            PackageCommandPolicy.parseAllowedCommand("pm enable com.heytap.browser")
        )
        assertEquals(
            listOf("cmd", "package", "install-existing", "com.heytap.browser"),
            PackageCommandPolicy.parseAllowedCommand("cmd package install-existing com.heytap.browser")
        )
    }

    @Test
    fun `blocks shell injection arbitrary commands and hard protected packages`() {
        assertNull(PackageCommandPolicy.parseAllowedCommand("pm uninstall --user 0 com.foo; rm -rf /"))
        assertNull(PackageCommandPolicy.parseAllowedCommand("pm uninstall --user 0 com.foo && id"))
        assertNull(PackageCommandPolicy.parseAllowedCommand("pm uninstall --user 0 -f"))
        assertNull(PackageCommandPolicy.parseAllowedCommand("rm -rf /data"))
        assertNull(PackageCommandPolicy.parseAllowedCommand("pm uninstall --user 0 com.android.systemui"))
        assertNull(PackageCommandPolicy.parseAllowedCommand("pm disable-user --user 0 com.uad.android"))
    }
}
