package xdm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import xdm.app.update.GithubAsset
import xdm.app.update.UpdateChecker
import xdm.app.update.UpdateInstaller
import java.io.File

class UpdateTest {
    private val hex = "ab".repeat(32)

    @Test
    fun parsesGithubDigest() {
        assertEquals(hex, UpdateChecker.parseSha256("sha256:" + hex.uppercase()))
        assertNull(UpdateChecker.parseSha256(null))
        assertNull(UpdateChecker.parseSha256("sha1:$hex"))
        assertNull(UpdateChecker.parseSha256("sha256:1234"))
        assertNull(UpdateChecker.parseSha256("sha256:" + "zz".repeat(32)))
    }

    @Test
    fun picksOnlyTheNakhlaInstallerWithADigest() {
        val setup = GithubAsset("NakhlaGet-Setup-1.4.0.exe", "https://github.com/x/NakhlaGet-Setup-1.4.0.exe", 10, "sha256:$hex")
        val portable = GithubAsset("NakhlaGet-Portable-1.4.0.zip", "https://github.com/x/p.zip", 10, "sha256:$hex")
        val old = GithubAsset("BlazmaGet-Setup-1.3.1.exe", "https://github.com/x/b.exe", 10, "sha256:$hex")
        val picked = UpdateChecker.pickInstaller(listOf(portable, old, setup))
        assertNotNull(picked)
        assertEquals("NakhlaGet-Setup-1.4.0.exe", picked!!.name)
        assertEquals(hex, picked.sha256)
        assertNull(UpdateChecker.pickInstaller(listOf(setup.copy(digest = null))))
        assertNull(UpdateChecker.pickInstaller(listOf(setup.copy(browser_download_url = "http://x/a.exe"))))
        assertNull(UpdateChecker.pickInstaller(listOf(old, portable)))
    }

    @Test
    fun parsesReleaseJsonWithAssets() {
        val body = """{"tag_name":"v1.4.0","html_url":"https://github.com/r","assets":[
            {"name":"NakhlaGet-Setup-1.4.0.exe","browser_download_url":"https://github.com/a.exe",
             "size":5,"digest":"sha256:$hex","extra":1}],"other":true}"""
        val release = UpdateChecker.parseRelease(body)
        assertEquals("v1.4.0", release.tag_name)
        assertNotNull(UpdateChecker.pickInstaller(release.assets))
    }

    @Test
    fun verifiesSizeAndSha256() {
        val f = File.createTempFile("nakhla-update", ".bin").apply { writeText("abc"); deleteOnExit() }
        val abc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(abc, UpdateInstaller.sha256(f))
        assertTrue(UpdateInstaller.verify(f, abc.uppercase(), 3))
        assertFalse(UpdateInstaller.verify(f, abc, 4))
        assertFalse(UpdateInstaller.verify(f, hex))
        assertFalse(UpdateInstaller.canInstallInPlace())
    }
}
