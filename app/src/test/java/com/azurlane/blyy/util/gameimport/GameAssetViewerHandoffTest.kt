package com.azurlane.blyy.util.gameimport

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GameAssetViewerHandoffTest {

    @After
    fun tearDown() {
        GameAssetViewerHandoff.clear()
    }

    private fun asset(id: String = "demo", dir: File = File("/tmp/game_assets/char/$id")) = GameAssetInfo(
        kind = GameAssetKind.SD_CHAR,
        id = id,
        dir = dir,
        sizeBytes = 1024,
        fileCount = 1
    )

    @Test
    fun `登记后同步取回同一个资源快照`() {
        val a = asset()
        GameAssetViewerHandoff.put(a)
        val hit = GameAssetViewerHandoff.get(GameAssetKind.SD_CHAR, "demo")
        assertNotNull(hit)
        assertEquals(a, hit!!.asset)
        assertNull(hit.layerDirs)
        assertNull(GameAssetViewerHandoff.get(GameAssetKind.PAINTING, "demo"))
    }

    @Test
    fun `图层目录可增量写入并被下一次登记保留`() {
        val a = asset()
        val layers = listOf(File("/tmp/a"), File("/tmp/b"))
        GameAssetViewerHandoff.put(a)
        GameAssetViewerHandoff.putLayers(GameAssetKind.SD_CHAR, "demo", layers)
        assertEquals(layers, GameAssetViewerHandoff.get(GameAssetKind.SD_CHAR, "demo")?.layerDirs)

        GameAssetViewerHandoff.put(asset())
        assertEquals(layers, GameAssetViewerHandoff.get(GameAssetKind.SD_CHAR, "demo")?.layerDirs)
    }

    @Test
    fun `校准结果可整体回写`() {
        val a = asset("resolved")
        val layers = listOf(File("/tmp/main"))
        GameAssetViewerHandoff.putResolved(a, layers)
        val hit = GameAssetViewerHandoff.get(GameAssetKind.SD_CHAR, "resolved")
        assertEquals(a, hit?.asset)
        assertEquals(layers, hit?.layerDirs)
    }

    @Test
    fun `超过新鲜窗口视为需要后台校准`() {
        val entry = GameAssetViewerHandoff.Entry(
            asset = asset(),
            layerDirs = null,
            stampedAtMs = 1_000L
        )
        assertTrue(GameAssetViewerHandoff.isFresh(entry, nowMs = 2_000L, maxAgeMs = 8_000L))
        assertFalse(GameAssetViewerHandoff.isFresh(entry, nowMs = 12_000L, maxAgeMs = 8_000L))
    }

    @Test
    fun `只保留最近少量资源避免长期持有旧数据`() {
        repeat(20) { i ->
            GameAssetViewerHandoff.put(asset("id_$i", File("/tmp/game_assets/char/id_$i")))
        }
        assertNotNull(GameAssetViewerHandoff.get(GameAssetKind.SD_CHAR, "id_19"))
        assertNull(GameAssetViewerHandoff.get(GameAssetKind.SD_CHAR, "id_0"))
    }
}
