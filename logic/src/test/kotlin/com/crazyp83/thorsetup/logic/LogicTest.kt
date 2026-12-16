package com.crazyp83.thorsetup.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionCompareTest {
    @Test
    fun ignoresLeadingVAndOrdersNumbers() {
        assertEquals(0, VersionCompare.compare("v1.0.0", "1.0.0"))
        assertTrue(VersionCompare.compare("1.2.0", "1.1.9") > 0)
        assertTrue(VersionCompare.compare("0.8.1", "0.8.2") < 0)
        assertTrue(VersionCompare.compare("2127.1.1", "2128.0") < 0)
        assertTrue(VersionCompare.compare("v2.2.0.2", "2.2.0.1") > 0)
        assertTrue(VersionCompare.isNewer("1.2", "1.1"))
        assertFalse(VersionCompare.isNewer("1.0.0", "1.0.0"))
    }

    @Test
    fun releaseCandidateSortsBeforeTheRelease() {
        assertTrue(VersionCompare.compare("1.0.0-rc1", "1.0.0") < 0)
        assertTrue(VersionCompare.compare("1.0.0", "1.0.0-beta.2") > 0)
    }

    @Test
    fun versionCodes() {
        assertEquals(1, VersionCompare.compareCodes(5, 4))
        assertNull(VersionCompare.compareCodes(null, 4))
    }
}

class ArgosyMatcherTest {
    private fun asset(name: String) = RemoteAsset(name, "https://github.com/crazyp83/thor-setup/releases/download/v1/$name")

    @Test
    fun singleApkIsTakenAsIs() {
        val selection = ArgosyAssetMatcher.match(listOf(asset(ArgosyAssetMatcher.RELEASE_APK_NAME)))
        assertEquals(SelectionKind.CHOSEN, selection.kind)
        assertEquals("ThorSetup.apk", selection.asset?.name)
        assertTrue(ArgosyAssetMatcher.releaseNameIsSilentMatch())
    }

    @Test
    fun releaseNameHasNoVariantWords() {
        val lower = ArgosyAssetMatcher.RELEASE_APK_NAME.lowercase()
        ArgosyAssetMatcher.variantKeywords.forEach { word ->
            assertFalse(word in lower, word)
        }
    }

    @Test
    fun twoApksAreNotSilent() {
        val selection = ArgosyAssetMatcher.match(listOf(asset("ThorSetup.apk"), asset("ThorSetup-extra.apk")))
        assertEquals(SelectionKind.AMBIGUOUS, selection.kind)
    }

    @Test
    fun deviceTypeKeywordsAskImmediately() {
        val selection = ArgosyAssetMatcher.match(
            listOf(asset("app-legacy.apk"), asset("app-experimental.apk"), asset("app-arm64-v8a.apk")),
        )
        assertEquals(SelectionKind.AMBIGUOUS, selection.kind)
    }

    @Test
    fun prefersArm64ThenUniversal() {
        val abi = ArgosyAssetMatcher.match(
            listOf(asset("app-arm64-v8a.apk"), asset("app-x86_64.apk"), asset("app-universal.apk")),
        )
        assertEquals("app-arm64-v8a.apk", abi.asset?.name)

        val universal = ArgosyAssetMatcher.match(listOf(asset("app-universal.apk"), asset("app-other.apk")))
        assertEquals("app-universal.apk", universal.asset?.name)
    }

    @Test
    fun storedVariantWins() {
        val selection = ArgosyAssetMatcher.match(
            listOf(asset("demo-arm64-v8a.apk"), asset("demo-vanilla.apk")),
            storedVariant = "vanilla",
        )
        assertEquals("demo-vanilla.apk", selection.asset?.name)
    }

    @Test
    fun noApkIsNoMatch() {
        assertEquals(SelectionKind.NONE, ArgosyAssetMatcher.match(listOf(asset("driver.zip"))).kind)
    }
}

class AssetSelectorTest {
    private fun asset(name: String) = RemoteAsset(name, "https://example.invalid/$name")

    @Test
    fun picksTheRealReleaseNames() {
        assertEquals(
            "azahar-android-vanilla-2127.1.1.apk",
            AssetSelector.select(
                listOf(asset("azahar-android-googleplay-2127.1.1.apk"), asset("azahar-android-vanilla-2127.1.1.apk")),
                Catalog.vanilla,
            ).asset?.name,
        )
        assertEquals(
            "jarngreipr-4.5.1.apk",
            AssetSelector.select(
                listOf(asset("jarngreipr-4.5.1.apk"), asset("jarngreipr-4.5.1h.apk")),
                Catalog.jarngreipr,
            ).asset?.name,
        )
        assertEquals(
            "ES-DE-Companion-v1.1.2.apk",
            AssetSelector.select(listOf(asset("ES-DE-Companion-v1.1.2.apk")), Catalog.esdeCompanion).asset?.name,
        )
        assertEquals(
            "app-mainline-release.apk",
            AssetSelector.select(
                listOf(asset("app-mainline-release.apk"), asset("Citron-28560-Android-8.Elite-Lyb.apk")),
                Catalog.citron,
            ).asset?.name,
        )
        assertEquals(
            "Eden-Android-v0.2.1-standard.apk",
            AssetSelector.select(
                listOf(
                    asset("Eden-Android-v0.2.1-chromeos.apk"),
                    asset("Eden-Android-v0.2.1-legacy.apk"),
                    asset("Eden-Android-v0.2.1-optimized.apk"),
                    asset("Eden-Android-v0.2.1-standard.apk"),
                ),
                Catalog.edenStandard,
            ).asset?.name,
        )
        assertEquals(
            "ARMSX2-3.0.3-a13-armv8.2-sdk33.apk",
            AssetSelector.select(
                listOf(
                    asset("ARMSX2-3.0.3-a11-armv8.2-sdk30.apk"),
                    asset("ARMSX2-3.0.3-a13-armv8.2-sdk33.apk"),
                    asset("ARMSX2-3.0.3-legacy-armv8.0-sdk26.apk"),
                ),
                Catalog.armsx2Android13,
            ).asset?.name,
        )
        assertEquals(
            "gamenative-v1.4.2.apk",
            AssetSelector.select(
                listOf(asset("gamenative-v1.4.2-legacy-xr.apk"), asset("gamenative-v1.4.2.apk")),
                Catalog.gamenative,
            ).asset?.name,
        )
        assertEquals(
            "app-nonRoot-release.apk",
            AssetSelector.select(
                listOf(asset("app-nonRoot-release.apk"), asset("app-root-release.apk")),
                Catalog.moonlight,
            ).asset?.name,
        )
        assertEquals(
            "NetherSX2-v2.2n-4248-Turnip-v0.7.apk",
            AssetSelector.select(
                listOf(
                    asset("NetherSX2-Classic-v2.2n-3668-Turnip-v0.7.apk"),
                    asset("NetherSX2-v2.2n-4248-Turnip-v0.7.apk"),
                ),
                Catalog.nethersx2Turnip,
            ).asset?.name,
        )
        val syncthing = ArgosyAssetMatcher.match(
            listOf(
                asset("com.github.catfriend1.syncthingfork_release_v2.2.0.2.apk"),
                asset("com.github.catfriend1.syncthingfork_release_v2.2.0.2_arm64-v8a.apk"),
                asset("com.github.catfriend1.syncthingfork_release_v2.2.0.2_armeabi-v7a.apk"),
            ),
        )
        assertEquals("com.github.catfriend1.syncthingfork_release_v2.2.0.2_arm64-v8a.apk", syncthing.asset?.name)
    }
}

class DriverFilterTest {
    private fun zip(name: String) = RemoteAsset(name, "https://github.com/K11MCH1/AdrenoToolsDrivers/releases/download/v/$name")

    @Test
    fun hidesStevenR3OnlyOnAdreno7xx() {
        val r3 = RemoteRelease(
            tag = "v40",
            name = "Turnip v27.0.0-R3",
            assets = listOf(zip("Turnip_v27.0.0-R3.zip")),
        )
        assertNull(DriverFilter.visibleRelease(740, r3))
        assertNull(DriverFilter.visibleRelease(700, r3))
        assertNull(DriverFilter.visibleRelease(799, r3))
        assertNotNull(DriverFilter.visibleRelease(699, r3))
        assertNotNull(DriverFilter.visibleRelease(830, r3))
        assertTrue(DriverFilter.isStevenMxzR3("v27.0.0_R3"))
        assertTrue(DriverFilter.isStevenMxzR3("Turnip-27.0.0-R3-patch.zip"))
        assertFalse(DriverFilter.isStevenMxzR3("Turnip_v26.0.0_R3.zip"))
        assertFalse(DriverFilter.isStevenMxzR3("Turnip_v27.0.0-R2.zip"))
        assertFalse(DriverFilter.isStevenMxzR3("Turnip_v27.0.0-R4.zip"))
        assertFalse(DriverFilter.isStevenMxzR3("Turnip_v27.0.0-R30.zip"))
        assertEquals(740, DriverFilter.parseAdreno("Adreno (TM) 740"))
        assertEquals(740, DriverFilter.parseAdreno("Adreno740"))
        assertNull(DriverFilter.parseAdreno("Mali-G715"))
    }

    @Test
    fun k11KeepsItsOwnR3AndPicksPlainTurnip() {
        val qualcomm = RemoteRelease("v840", "Qualcomm Driver v840", assets = listOf(zip("Qualcomm_840_adpkg.zip")))
        val turnip = RemoteRelease(
            "v26.0.0-rc08",
            "v26.0.0 - Revision 8",
            assets = listOf(
                zip("turnip_a8xx.zip"),
                zip("Turnip_v26.0.0_R8.zip"),
                zip("Turnip_v26.0.0_R8_Gmem.zip"),
                zip("Turnip_v26.0.0_R8_Sysmem.zip"),
            ),
        )
        val olderR3 = RemoteRelease(
            "v26.0.0-rc.03",
            "Revision 3",
            assets = listOf(zip("Turnip_v26.0.0_R3.zip"), zip("Turnip_v26.0.0_R3_CB_Perf_Fix.zip")),
        )
        assertEquals("Turnip_v26.0.0_R8.zip", DriverFilter.pickK11Turnip(listOf(qualcomm, turnip, olderR3), 740)?.name)
        assertNotNull(DriverFilter.visibleRelease(740, olderR3))
    }

    @Test
    fun optionalDriversAreSpecificFiles() {
        val purple = listOf(
            RemoteRelease("t31", "t31", assets = listOf(zip("turnip_mrpurple_T31-toasted.adpkg.zip"))),
            RemoteRelease("t31v2", "t31v2", assets = listOf(zip("turnip_mrpurple_T31v2-toasted.adpkg.zip"))),
            RemoteRelease("t30", "t30", assets = listOf(zip("turnip_mrpurple_T30-toasted.adpkg.zip"))),
        )
        assertEquals(
            "turnip_mrpurple_T30-toasted.adpkg.zip",
            DriverFilter.pickPurple(purple, DriverFilter.PurpleKind.T30)?.name,
        )
        assertEquals(
            "turnip_mrpurple_T31v2-toasted.adpkg.zip",
            DriverFilter.pickPurple(purple, DriverFilter.PurpleKind.T31V2)?.name,
        )
        val steven = listOf(
            RemoteRelease("v40", "Turnip v27.0.0-R3", assets = listOf(zip("Turnip_v27.0.0-R3.zip"))),
            RemoteRelease(
                "v39",
                "Turnip v27.0.0-R2",
                assets = listOf(
                    zip("Turnip_Gen8_V39.zip"),
                    zip("Turnip_v27.0.0-R2-Oneui.zip"),
                    zip("Turnip_v27.0.0-R2.zip"),
                ),
            ),
            RemoteRelease("v27-r4", "Turnip v27.0.0-R4", assets = listOf(zip("Turnip_v27.0.0-R4.zip"))),
        )
        assertEquals("Turnip_v27.0.0-R2.zip", DriverFilter.pickStevenR2(steven, 740)?.name)
        assertNull(DriverFilter.pickStevenR2(listOf(steven.first()), 740))
    }

    @Test
    fun flagsQualcommBuildsThatCrashArmsx() {
        assertTrue(DriverFilter.riskyQualcommForArmsx("Qualcomm_v744.zip"))
        assertTrue(DriverFilter.riskyQualcommForArmsx("v757.zip"))
        assertFalse(DriverFilter.riskyQualcommForArmsx("Qualcomm_840_adpkg.zip"))
    }
}

class DriverPackageTest {
    @Test
    fun acceptsASchema1Package() {
        val meta = """{"schemaVersion":1,"name":"Turnip","libraryName":"vulkan.adreno.so","minApi":28}"""
        assertTrue(DriverPackage.isCompatible(meta))
        assertFalse(DriverPackage.isCompatible("""{"schemaVersion":2,"libraryName":"a.so","minApi":28}"""))
        assertFalse(DriverPackage.isCompatible("""{"schemaVersion":1,"libraryName":"../a.so","minApi":28}"""))
        assertFalse(DriverPackage.isCompatible("""{"schemaVersion":1,"libraryName":"a.so","minApi":0}"""))
        assertEquals("meta.json", DriverPackage.metaEntry(listOf("vulkan.adreno.so", "meta.json")))
        assertEquals("driver/meta.json", DriverPackage.metaEntry(listOf("driver/meta.json", "driver/a.so")))
    }

    @Test
    fun folderIdIsStable() {
        val meta = """{"schemaVersion":1}"""
        assertEquals(DriverPackage.folderId("Turnip", meta), DriverPackage.folderId("Turnip", meta))
        assertFalse(DriverPackage.folderId("Turnip", meta) == DriverPackage.folderId("Other", meta))
    }
}

class ConfigPatchTest {
    @Test
    fun iniSetKeepsOtherKeysAndSections() {
        val original = """
            [Core]
            use_cpu_jit=true
            [Renderer]
            graphics_api=1
            resolution_factor=1
            [Audio]
            volume=80
        """.trimIndent()
        val patched = AzaharDualScreen.apply(original)
        assertTrue(patched.contains("use_cpu_jit=true"))
        assertTrue(patched.contains("volume=80"))
        assertTrue(patched.contains("graphics_api=2"))
        assertTrue(patched.contains("resolution_factor=4"))
        assertTrue(patched.contains("async_shader_compilation=true"))
        assertTrue(patched.contains("disable_right_eye_render=true"))
        assertTrue(patched.contains("use_vsync=false"))
        assertTrue(patched.contains("layout_option=1"))
        assertTrue(patched.contains("secondary_display_layout=2"))
        assertTrue(patched.contains("enable_secondary_display=true"))
        assertFalse(patched.contains("graphics_api=1"))
        assertEquals(1, Regex("""(?m)^graphics_api=""").findAll(patched).count())
    }

    @Test
    fun edenDriverPath() {
        val patched = EdenDriverConfig.withDriverPath("[Core]\nfoo=1\n", "/storage/emulated/0/Android/data/dev.eden.eden_emulator/files/gpu_drivers/Turnip.zip")
        assertTrue(patched.contains("[GpuDriver]"))
        assertTrue(patched.contains("driver_path=/storage/emulated/0/Android/data/dev.eden.eden_emulator/files/gpu_drivers/Turnip.zip"))
        assertTrue(patched.contains("foo=1"))
    }

    @Test
    fun cemuCustomDriverPath() {
        val created = CemuSettingsXml.setCustomDriverPath(null, "/data/customDrivers/abc")
        assertTrue(created.contains("<custom_driver_path>/data/customDrivers/abc</custom_driver_path>"))
        val updated = CemuSettingsXml.setCustomDriverPath(
            "<content><logflag>0</logflag><custom_driver_path>old</custom_driver_path></content>",
            "/data/new",
        )
        assertTrue(updated.contains("<custom_driver_path>/data/new</custom_driver_path>"))
        assertTrue(updated.contains("<logflag>0</logflag>"))
        assertFalse(updated.contains(">old<"))
    }
}

class PathMapTest {
    @Test
    fun driverTargetsCoverTheRequestedEmulators() {
        val ids = DriverTargets.all.map { it.id }.toSet()
        listOf("eden", "citron", "azahar", "cemu", "dolphin", "ppsspp", "vita3k", "winlator", "gamenative").forEach {
            assertTrue(it in ids, it)
        }
        assertEquals(
            "/storage/emulated/0/Android/data/dev.eden.eden_emulator/files/gpu_drivers",
            StoragePaths.join(StoragePaths.DEFAULT_ROOT, DriverTargets.all.first { it.id == "eden" }.relativeDir!!),
        )
        assertEquals(
            "/data/data/org.dolphinemu.dolphinemu/files/GPUDrivers/Extracted",
            DriverTargets.all.first { it.id == "dolphin" }.internalDir,
        )
        assertEquals(
            "/data/data/org.ppsspp.ppsspp/files/drivers/Turnip_R2",
            DriverTargets.internalPath(DriverTargets.all.first { it.id == "ppsspp" }, "Turnip R2"),
        )
        assertTrue(DriverTargets.manualOnly.any { it.first == "NetherSX2" && "no custom-driver picker" in it.second })
    }

    @Test
    fun biosPathsAndRefusalToLeaveTheRoot() {
        val nds = BiosMap.destinations("bios7.bin")
        assertTrue(nds.any { it.endsWith("me.magnum.melondualds/files/bios") })
        val ps1 = BiosMap.destinations("scph5501.bin")
        assertTrue(ps1.any { it.contains("duckstation/files/bios") })
        assertTrue(BiosMap.destinations("prod.keys").any { it.contains("eden_emulator/files/keys") })
        assertTrue(BiosMap.destinations("ps2-0230a-20080220.bin").any { it.contains("aethersx2.android/files/bios") })
        val azahar = BiosMap.destinations("shared_font.bin", "/storage/emulated/0/Azahar")
        assertEquals("/storage/emulated/0/Azahar/sysdata", azahar.single())
        assertEquals(
            "/storage/emulated/0/Azahar/sysdata",
            BiosMap.resolve(StoragePaths.DEFAULT_ROOT, azahar.single()),
        )
        assertFailsWith<IllegalArgumentException> {
            BiosMap.resolve(StoragePaths.DEFAULT_ROOT, "/data/data/secret")
        }
        assertFailsWith<IllegalArgumentException> {
            StoragePaths.join("/storage/emulated/0", "../etc/passwd")
        }
        assertTrue(BiosMap.destinations("readme.txt").isEmpty())
    }
}

class DownloadPolicyTest {
    @Test
    fun appsStayOnOfficialHosts() {
        Catalog.directApks().forEach { url ->
            assertTrue(DownloadPolicy.allowsAppOrDriver(url), url)
        }
        assertTrue(DownloadPolicy.allowsAppOrDriver("https://github.com/K11MCH1/AdrenoToolsDrivers/releases/download/v840/Qualcomm_840_adpkg.zip"))
        assertTrue(DownloadPolicy.allowsAppOrDriver("https://objects.githubusercontent.com/github-production-release-asset/abcd"))
        assertTrue(DownloadPolicy.allowsAppOrDriver(OfficialPages.EDEN_RELEASE_JSON))
        assertFalse(DownloadPolicy.allowsAppOrDriver("https://example.invalid/app.apk"))
        assertFalse(DownloadPolicy.allowsAppOrDriver("file:///tmp/app.apk"))
    }

    @Test
    fun biosMustStayOnTheUsersServer() {
        val base = "https://nas.example:8443/romm/bios"
        val file = DownloadPolicy.biosFileUrl(base, "bios7.bin")
        assertEquals("https://nas.example:8443/romm/bios/bios7.bin", file)
        assertTrue(DownloadPolicy.allowsBios(file!!, base))
        assertFalse(DownloadPolicy.allowsBios("https://github.com/someone/bios/releases/download/v1/bios7.bin", base))
        assertFalse(DownloadPolicy.allowsBios("https://nas.example:8443/other/bios7.bin", base))
        assertNull(DownloadPolicy.biosFileUrl(base, "../secret.bin"))
        assertNull(DownloadPolicy.biosFileUrl(base, "nested/bios7.bin"))
    }

    @Test
    fun retroarchListingPicksTheNewestStableFolder() {
        val html = """
            <a href="1.21.0/">1.21.0/</a>
            <a href="1.22.2/">1.22.2/</a>
            <a href="index.html">index</a>
        """.trimIndent()
        assertEquals(
            "https://buildbot.libretro.com/stable/1.22.2/android/RetroArch_aarch64.apk",
            OfficialPages.retroArchApkFromListing(html),
        )
        val names = OfficialPages.linkedFileNames("""<a href="bios7.bin">bios7.bin</a><a href="/roms/prod.keys?dl=1">keys</a>""")
        assertEquals(listOf("bios7.bin", "prod.keys"), names)
    }

    @Test
    fun syncthingId() {
        val grouped = "ABCD234-EFGH567-IJKL234-MNOP567-QRST234-UVWX567-YZAB234-CDEF567"
        assertEquals(grouped, SyncthingId.normalize(grouped.lowercase()))
        assertEquals(grouped, SyncthingId.normalize(grouped.replace("-", "")))
        assertNull(SyncthingId.normalize("ABCD234-HAS-A-ZERO-0000000-0000000-0000000-0000000"))
        assertNull(SyncthingId.normalize(""))
    }
}

class CatalogTest {
    @Test
    fun unverifiedListCoversTheOpenDeviceQuestions() {
        val text = UnverifiedNotes.all.joinToString("\n") { "${it.title} ${it.detail}" }
        listOf("Shizuku", "WatermelonDS", "Azahar", "Cemu", "Chiaki", "v27.0.0-R3", "Syncthing", "/storage/emulated/0").forEach {
            assertTrue(it in text, it)
        }
        assertTrue(UnverifiedNotes.all.size >= 8)
    }

    @Test
    fun noCatalogSourcePointsAtABiosSite() {
        val blob = Catalog.apps.joinToString("\n") { entry ->
            when (val source = entry.source) {
                is AppSource.GitHub -> "https://github.com/${source.owner}/${source.repo}"
                is AppSource.Direct -> source.apkUrl + " " + source.pageUrl
                is AppSource.PlayStore -> "https://play.google.com/store/apps/details?id=${source.packageName}"
                is AppSource.PlaySearch -> source.url
                is AppSource.Website -> source.url
                is AppSource.Eden -> OfficialPages.EDEN_RELEASE_JSON
                is AppSource.Forgejo -> source.releasesUrl
            }
        }
        assertFalse(Regex("""(?i)bios|prod\.keys|title\.keys""").containsMatchIn(blob))
    }
}
