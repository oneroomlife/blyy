package com.azurlane.blyy.util

import com.azurlane.blyy.util.gameimport.GameAssetInfo
import com.azurlane.blyy.util.gameimport.GameAssetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BlurBackdropSourceTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun asset(
        dir: File = File(temp.root, "painting/22"),
        previewFile: File? = null,
        backdropFile: File? = null,
        avatarAsset: String? = null,
        modifiedAt: Long = 0L,
        sizeBytes: Long = 1024L
    ) = GameAssetInfo(
        kind = GameAssetKind.PAINTING,
        id = "22",
        dir = dir,
        sizeBytes = sizeBytes,
        fileCount = 1,
        modifiedAt = modifiedAt,
        previewFile = previewFile,
        backdropFile = backdropFile,
        avatarAsset = avatarAsset
    )

    @Test
    fun `优先用资源内容图而不是头像`() {
        val backdrop = temp.newFile("painting.png").apply { writeBytes(ByteArray(1024) { 7 }) }
        val preview = temp.newFile("preview.jpg").apply { writeBytes(ByteArray(32) { 1 }) }
        val source = GameBackdropResolver.forAsset(
            asset(previewFile = preview, backdropFile = backdrop, avatarAsset = "22.webp")
        )
        assertNotNull(source)
        assertEquals(backdrop.absoluteFile, source!!.file?.absoluteFile)
        assertNull(source.assetPath)
        assertTrue(source.cacheKey.contains(backdrop.absolutePath))
        assertTrue(source.cacheKey.contains("1024"))
    }

    @Test
    fun `backdropFile 缺失时回退 previewFile`() {
        val preview = temp.newFile("painting.png").apply { writeText("abc") }
        val source = GameBackdropResolver.forAsset(
            asset(previewFile = preview, backdropFile = File(temp.root, "missing.png"), avatarAsset = "22.webp")
        )
        assertEquals(preview.absoluteFile, source?.file?.absoluteFile)
    }

    @Test
    fun `没有本地内容图时回退内置头像`() {
        val source = GameBackdropResolver.forAsset(
            asset(
                previewFile = File(temp.root, "missing.png"),
                backdropFile = File(temp.root, "missing2.png"),
                avatarAsset = "2B.webp"
            )
        )
        assertNotNull(source)
        assertNull(source!!.file)
        assertEquals("blhx_avatar/2B.webp", source.assetPath)
        assertTrue(source.cacheKey.startsWith("asset:"))
    }

    @Test
    fun `没有任何可用图时返回 null`() {
        assertNull(GameBackdropResolver.forAsset(asset()))
    }

    @Test
    fun `文件长度或修改时间变化会换缓存键`() {
        val file = temp.newFile("painting.png")
        file.writeBytes(ByteArray(100))
        file.setLastModified(1_700_000_000_000L)
        val first = GameBackdropResolver.forFile(file)

        file.writeBytes(ByteArray(200))
        file.setLastModified(1_700_000_000_000L)
        val lengthChanged = GameBackdropResolver.forFile(file)
        assertNotEquals(first.cacheKey, lengthChanged.cacheKey)

        file.writeBytes(ByteArray(200))
        file.setLastModified(1_700_000_900_000L)
        val timeChanged = GameBackdropResolver.forFile(file)
        assertNotEquals(lengthChanged.cacheKey, timeChanged.cacheKey)
    }

    @Test
    fun `同一文件重复构造得到稳定缓存键`() {
        val file = temp.newFile("painting.png").apply { writeBytes(ByteArray(16)) }
        assertEquals(
            GameBackdropResolver.forFile(file).cacheKey,
            GameBackdropResolver.forFile(File(file.path)).cacheKey
        )
    }

    @Test
    fun `内置资产路径缓存键稳定`() {
        val a = GameBackdropResolver.forPackAsset("blhx_avatar/22.webp")
        val b = GameBackdropResolver.forPackAsset("blhx_avatar/22.webp")
        assertEquals(a, b)
        assertEquals("blhx_avatar/22.webp", a.assetPath)
    }

    @Test
    fun `资源重新导入后目录版本变化也会换背景缓存键`() {
        val file = temp.newFile("painting.png").apply {
            writeBytes(ByteArray(64))
            setLastModified(1_700_000_000_000L)
        }
        val before = GameBackdropResolver.forAsset(asset(backdropFile = file, modifiedAt = 100L))
        val after = GameBackdropResolver.forAsset(asset(backdropFile = file, modifiedAt = 200L))
        assertNotEquals(before!!.cacheKey, after!!.cacheKey)
    }

    @Test
    fun `降采样率覆盖常见立绘与极端长图`() {
        assertEquals(16, calculateBackdropSampleSize(1920, 1080))
        assertEquals(16, calculateBackdropSampleSize(2048, 1206))
        assertEquals(8, calculateBackdropSampleSize(720, 1280))
        assertEquals(32, calculateBackdropSampleSize(4096, 4096))
        assertEquals(32, calculateBackdropSampleSize(4000, 256))
        assertEquals(1, calculateBackdropSampleSize(100, 100))
        assertEquals(1, calculateBackdropSampleSize(0, -1))
    }
}
