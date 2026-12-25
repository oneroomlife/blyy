package com.azurlane.blyy.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files

/**
 * SD 资源发现回归：新版资源包通常只含 `skin2/`（例如 4.3.23 的 nuomandi），
 * 而旧代码默认入口必须是 `default/<资源名>.skel`，会返回不含三件套的根目录。
 */
class SdResourceLayoutScannerTest {

    private lateinit var root: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("sd-layout-test").toFile()
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun touch(relative: String) {
        val file = File(root, relative)
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(8))
    }

    @Test
    fun `只有 skin2 的新版 SD 直接取该目录和真实骨骼名`() {
        touch("nuomandi/skin2/nuomandi_2.skel")
        touch("nuomandi/skin2/nuomandi_2.atlas")
        touch("nuomandi/skin2/nuomandi_2.png")

        val layout = SdResourceLayoutScanner.scan(File(root, "nuomandi"))
        assertNotNull(layout)
        assertEquals(listOf("skin2"), layout!!.skins.map { it.name })
        assertEquals("skin2", layout.primary.name)
        assertEquals(File(root, "nuomandi/skin2").absolutePath, layout.primary.dir.absolutePath)
        assertEquals("nuomandi_2", layout.primary.assetName)
        assertEquals(SDResourceType.SPINE, layout.primary.type)
        assertEquals(
            File(root, "nuomandi/skin2/nuomandi_2.png").absolutePath,
            layout.previewPath
        )
    }

    @Test
    fun `有 default 时优先 default 作为入口且旧皮肤仍全部可见`() {
        touch("boge/default/boge.skel")
        touch("boge/gai/boge_g.skel")
        touch("boge/skin2/boge_2.skel")
        touch("boge/default/boge.png")
        touch("boge/gai/boge_g.png")

        val layout = SdResourceLayoutScanner.scan(File(root, "boge"))!!
        assertEquals(listOf("default", "gai", "skin2"), layout.skins.map { it.name })
        assertEquals("default", layout.primary.name)
        assertEquals("boge", layout.primary.assetName)
        assertEquals(File(root, "boge/default/boge.png").absolutePath, layout.previewPath)
    }

    @Test
    fun `无 default 的多皮肤包按名称取首个可用皮肤而不是退回资源根目录`() {
        touch("aijier_3/huangxiang/aijier_3_hx.skel")
        touch("aijier_3/doa/aijier_3_doa.skel")
        touch("aijier_3/huangxiang/aijier_3_hx.png")

        val layout = SdResourceLayoutScanner.scan(File(root, "aijier_3"))!!
        assertEquals(listOf("doa", "huangxiang"), layout.skins.map { it.name })
        assertEquals("doa", layout.primary.name)
        assertEquals("aijier_3_doa", layout.primary.assetName)
        // 主皮肤 doa 无 PNG 时也能从其它皮肤找到缩略图。
        assertEquals(
            File(root, "aijier_3/huangxiang/aijier_3_hx.png").absolutePath,
            layout.previewPath
        )
    }

    @Test
    fun `旧版平铺目录按骨骼后缀识别全部皮肤`() {
        touch("boge/boge.skel")
        touch("boge/boge.png")
        touch("boge/boge_g.skel")
        touch("boge/boge_g.png")
        touch("boge/boge_2.skel")
        touch("boge/boge_2.png")

        val layout = SdResourceLayoutScanner.scan(File(root, "boge"))!!
        assertEquals(listOf("default", "gai", "skin2"), layout.skins.map { it.name })
        assertEquals("boge", layout.primary.assetName)
        assertEquals(File(root, "boge").absolutePath, layout.primary.dir.absolutePath)
        assertEquals(listOf("boge", "boge_g", "boge_2"), layout.skins.map { it.assetName })
        assertEquals(File(root, "boge/boge.png").absolutePath, layout.previewPath)
    }

    @Test
    fun `平铺但只下载了非默认皮肤时入口是真实存在的非默认骨骼`() {
        touch("weixu_baojian/weixu_baojian_2.skel")
        touch("weixu_baojian/weixu_baojian_2.png")
        touch("weixu_baojian/weixu_baojian_3.skel")

        val layout = SdResourceLayoutScanner.scan(File(root, "weixu_baojian"))!!
        assertEquals(listOf("skin2", "skin3"), layout.skins.map { it.name })
        assertEquals("skin2", layout.primary.name)
        assertEquals("weixu_baojian_2", layout.primary.assetName)
        assertEquals(
            File(root, "weixu_baojian/weixu_baojian_2.png").absolutePath,
            layout.previewPath
        )
    }

    @Test
    fun `平铺骨骼旁存在无关图片子目录时仍按平铺资源解析`() {
        touch("legacy/legacy.skel")
        touch("legacy/legacy.png")
        touch("legacy/textures/thumbnail.png")

        val layout = SdResourceLayoutScanner.scan(File(root, "legacy"))!!
        assertEquals(listOf("default"), layout.skins.map { it.name })
        assertEquals("legacy", layout.primary.assetName)
        assertEquals(File(root, "legacy").absolutePath, layout.primary.dir.absolutePath)
        assertEquals(File(root, "legacy/legacy.png").absolutePath, layout.previewPath)
    }

    @Test
    fun `空目录和无三件套目录不产生伪资源`() {
        touch("empty/readme.txt")
        assertNull(SdResourceLayoutScanner.scan(File(root, "empty")))
        assertNull(SdResourceLayoutScanner.scan(File(root, "missing")))
    }

    @Test
    fun `无 pin 时诺曼底能匹配到 nuomandi 且扫描入口为 skin2`() {
        // 先验证舰名匹配与真实资源目录是对应的。
        val match = ShipNameMatcher.match(
            "诺曼底",
            listOf("nuomandi"),
            ShipNameMatcher.Options(aliases = ShipNameMatcher.SD_EXTRA_ALIASES)
        )
        assertEquals("nuomandi", match?.key)

        // 仓库带真机导出的新版资源时直接回归它的真实目录；CI 无 resource/ 时跳过。
        val real = listOf(
            File("../resource/sd/SD/nuomandi"),
            File("resource/sd/SD/nuomandi"),
            File("../../resource/sd/SD/nuomandi")
        ).firstOrNull { File(it, "skin2/nuomandi_2.skel").isFile }
        assumeTrue("缺少 nuomandi 真机资源夹具，跳过真实目录断言", real != null)
        val layout = SdResourceLayoutScanner.scan(real!!)!!
        assertEquals(listOf("skin2"), layout.skins.map { it.name })
        assertEquals("nuomandi_2", layout.primary.assetName)
        assertEquals(File(real, "skin2").absolutePath, layout.primary.dir.absolutePath)
        assertEquals(File(real, "skin2/nuomandi_2.png").absolutePath, layout.previewPath)
    }
}
