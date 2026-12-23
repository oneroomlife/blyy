package com.azurlane.blyy.util.gameimport

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.Base64
import java.util.zip.ZipInputStream

/**
 * 解包导出的格式契约：
 * - Live2D：标准 Cubism 目录，model3.json 引用全部存在且不越界；
 * - Spine：.skel/.atlas/全部页 PNG 完整，动态皮肤 B/M/T 整组带走；
 * - 图片：输出完整原生 PNG；
 * - ZIP 内路径确定、无重复、无内部侧车，manifest 可被重新解析。
 */
class GameAssetPackagerTest {

    private val tempDirs = mutableListOf<File>()

    @org.junit.After
    fun tearDown() {
        tempDirs.forEach { runCatching { it.deleteRecursively() } }
    }

    private fun tempDir(): File =
        Files.createTempDirectory("blyy-packager-test").toFile().also { tempDirs += it }

    private fun target(
        kind: GameAssetKind,
        id: String,
        dir: File,
        displayName: String = id,
        preview: File? = null,
        skeletons: List<String> = emptyList(),
        primary: String? = skeletons.firstOrNull(),
        spineVersion: String? = null,
        width: Int = 0,
        height: Int = 0
    ) = GameAssetExportTarget(
        GameAssetInfo(
            kind = kind,
            id = id,
            dir = dir,
            sizeBytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() },
            fileCount = dir.walkTopDown().count { it.isFile },
            skeletons = skeletons,
            primarySkeleton = primary,
            spineVersion = spineVersion,
            imageWidth = width,
            imageHeight = height,
            previewFile = preview
        ),
        displayName
    )

    private fun writeFile(root: File, relative: String, bytes: ByteArray): File =
        File(root, relative).apply {
            parentFile?.mkdirs()
            writeBytes(bytes)
        }

    private fun writeText(root: File, relative: String, text: String): File =
        writeFile(root, relative, text.toByteArray(Charsets.UTF_8))

    private fun pngBytes(): ByteArray = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAFgwJ/lK3Q6wAAAABJRU5ErkJggg=="
    )

    private fun varint(value: Int): ByteArray {
        val out = ArrayList<Byte>()
        var v = value
        while (true) {
            if (v and 0x7F.inv() == 0) {
                out += v.toByte()
                break
            }
            out += ((v and 0x7F) or 0x80).toByte()
            v = v ushr 7
        }
        return out.toByteArray()
    }

    /** 最小可识别的 Spine 3.8 二进制头；导出校验只读头部，不需要完整动画数据。 */
    private fun skelBytes(version: String = "3.8.99"): ByteArray {
        val hash = "GD4r7G7aImBhy+wmxgw5MKb3s/w"
        val body = ByteArray(64) { (it * 7).toByte() }
        return varint(hash.length + 1) + hash.toByteArray(Charsets.US_ASCII) +
            varint(version.length + 1) + version.toByteArray(Charsets.US_ASCII) + body
    }

    private fun atlasText(page: String): String = buildString {
        append(page).append('\n')
        append("size: 64,64\n")
        append("format: RGBA8888\n")
        append("filter: Linear,Linear\n")
        append("repeat: none\n")
        append("part\n")
        append("  rotate: false\n")
        append("  xy: 0, 0\n")
        append("  size: 10, 10\n")
        append("  orig: 10, 10\n")
        append("  offset: 0, 0\n")
        append("  index: -1\n")
    }

    private fun createLive2d(root: File, id: String = "nuomandi_3"): File {
        val dir = File(root, id).apply { mkdirs() }
        val model3 = """
            {
              "Version": 3,
              "Name": "$id",
              "FileReferences": {
                "Moc": "model.moc3",
                "Textures": ["textures/texture_00.png"],
                "Physics": "physics3.json",
                "Motions": {
                  "idle": [{"File": "motions/idle1.motion3.json"}],
                  "touch_head": [{"File": "motions/touch_head.motion3.json"}]
                }
              },
              "Groups": []
            }
        """.trimIndent()
        writeText(dir, "$id.model3.json", model3)
        writeFile(dir, "model.moc3", "MOC3".toByteArray() + ByteArray(2048) { 1 })
        writeFile(dir, "textures/texture_00.png", pngBytes())
        writeText(dir, "physics3.json", """{"Version":3,"Meta":{"PhysicsSettingCount":0}}""")
        writeText(dir, "motions/idle1.motion3.json", """{"Version":3,"Meta":{},"Curves":[]}""")
        writeText(dir, "motions/touch_head.motion3.json", """{"Version":3,"Meta":{},"Curves":[]}""")
        // 应用内部侧车与隐藏缓存不应进入导出包
        writeText(dir, AssetFiles.LIVE2D_SOURCE, """{"source":"unityfs"}""")
        writeText(dir, ".cache/hidden.txt", "hidden")
        writeText(dir, "notes.txt", "keep me")
        return dir
    }

    private fun createSpine(
        dir: File,
        base: String,
        pages: List<String> = listOf("$base.png")
    ): File {
        dir.mkdirs()
        writeFile(dir, "$base.skel", skelBytes())
        val atlas = buildString {
            pages.forEach { page ->
                append(atlasText(page))
            }
        }
        writeText(dir, "$base.atlas", atlas)
        pages.forEachIndexed { index, page ->
            writeFile(dir, page, pngBytes() + index.toByte())
        }
        writeText(
            dir,
            AssetFiles.SPINE_META,
            """{"kind":"char","primary":"$base","skeletons":[{"name":"$base","pages":${pages.joinToString(",", "[", "]") { "\"$it\"" }}}]}"""
        )
        return dir
    }

    private fun readZip(bytes: ByteArray): Map<String, ByteArray> {
        val out = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes), Charsets.UTF_8).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) out[entry.name] = zip.readBytes()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return out
    }

    private fun assertNoUnsafeArchivePath(path: String) {
        assertFalse("ZIP 路径不能以 / 开头：$path", path.startsWith("/"))
        assertFalse("ZIP 路径不能含 ..：$path", path.split('/').any { it == ".." })
        assertFalse("ZIP 路径不能含反斜杠：$path", path.contains('\\'))
    }

    @Test
    fun `Live2D 导出标准目录并剔除内部侧车`() = runBlocking {
        val root = tempDir()
        val dir = createLive2d(root, "nuomandi_3")
        val plan = GameAssetPackager.plan(
            listOf(target(GameAssetKind.LIVE2D, "nuomandi_3", dir, "诺曼底 · 泳装")),
            nowMillis = 1_700_000_000_000L
        )
        assertEquals("诺曼底 · 泳装_nuomandi_3.zip", plan.archiveName)
        assertEquals(1, plan.packages.size)
        val pkg = plan.packages.single()
        assertEquals("Live2D/nuomandi_3", pkg.folder)
        assertEquals("Live2D/nuomandi_3/nuomandi_3.model3.json", pkg.entry)
        val paths = plan.entries.map { it.archivePath }
        assertTrue("Live2D/nuomandi_3/model.moc3" in paths)
        assertTrue("Live2D/nuomandi_3/textures/texture_00.png" in paths)
        assertTrue("Live2D/nuomandi_3/physics3.json" in paths)
        assertTrue("Live2D/nuomandi_3/motions/touch_head.motion3.json" in paths)
        assertTrue("Live2D/nuomandi_3/notes.txt" in paths)
        assertFalse(paths.any { it.contains(AssetFiles.LIVE2D_SOURCE) })
        assertFalse(paths.any { it.contains(".cache") })
        paths.forEach(::assertNoUnsafeArchivePath)

        val bytes = ByteArrayOutputStream()
        val updates = ArrayList<Float>()
        GameAssetPackager.writeZip(plan, bytes) { fraction, _ -> updates += fraction }
        val zip = readZip(bytes.toByteArray())
        assertEquals(paths.toSet(), zip.keys)
        assertArrayEquals(File(dir, "nuomandi_3.model3.json").readBytes(), zip.getValue("Live2D/nuomandi_3/nuomandi_3.model3.json"))
        assertArrayEquals(File(dir, "textures/texture_00.png").readBytes(), zip.getValue("Live2D/nuomandi_3/textures/texture_00.png"))
        assertArrayEquals(File(dir, "model.moc3").readBytes(), zip.getValue("Live2D/nuomandi_3/model.moc3"))
        assertEquals(1f, updates.last(), 0.0001f)
        assertTrue(updates.zipWithNext().all { (a, b) -> b >= a })

        val manifest = Json { ignoreUnknownKeys = true }.decodeFromString<GameExportManifest>(
            zip.getValue("manifest.json").toString(Charsets.UTF_8)
        )
        assertEquals(1, manifest.resourceCount)
        assertEquals(1, manifest.selectedCount)
        val resource = manifest.resources.single()
        assertEquals("live2d", resource.kind)
        assertEquals("Live2D/nuomandi_3/nuomandi_3.model3.json", resource.entry)
        assertEquals(paths.count { it != "manifest.json" && it != "README.txt" }, resource.files.size)
        assertTrue(zip.getValue("README.txt").toString(Charsets.UTF_8).contains("model3.json"))
    }

    @Test
    fun `Live2D 缺纹理时拒绝导出`() {
        val root = tempDir()
        val dir = createLive2d(root)
        File(dir, "textures/texture_00.png").delete()
        val error = runCatching {
            GameAssetPackager.plan(listOf(target(GameAssetKind.LIVE2D, "nuomandi_3", dir)))
        }.exceptionOrNull()
        assertTrue(error is GameAssetExportException)
        assertTrue(error!!.message!!.contains("缺少 model3.json 引用的 纹理"))
    }

    @Test
    fun `Live2D 引用越界路径时拒绝导出`() {
        val root = tempDir()
        val dir = createLive2d(root)
        File(root, "outside.png").writeBytes(pngBytes())
        writeText(
            dir,
            "nuomandi_3.model3.json",
            """{"Version":3,"FileReferences":{"Moc":"model.moc3","Textures":["../outside.png"]}}"""
        )
        val error = runCatching {
            GameAssetPackager.plan(listOf(target(GameAssetKind.LIVE2D, "nuomandi_3", dir)))
        }.exceptionOrNull()
        assertTrue(error is GameAssetExportException)
        assertTrue(error!!.message!!.contains("路径越界"))
    }

    @Test
    fun `Live2D 损坏的 moc3 被拦截`() {
        val root = tempDir()
        val dir = createLive2d(root)
        writeFile(dir, "model.moc3", ByteArray(2048) { 0 })
        val error = runCatching {
            GameAssetPackager.plan(listOf(target(GameAssetKind.LIVE2D, "nuomandi_3", dir)))
        }.exceptionOrNull()
        assertTrue(error is GameAssetExportException)
        assertTrue(error!!.message!!.contains("MOC3"))
    }

    @Test
    fun `Spine 导出全套多页文件并剔除侧车`() = runBlocking {
        val root = tempDir()
        val dir = createSpine(root, "hero", listOf("hero.png", "hero_2.png"))
        writeText(dir, "unused.tmp", "junk")
        val plan = GameAssetPackager.plan(
            listOf(
                target(
                    GameAssetKind.DYNAMIC_SKIN,
                    "hero",
                    dir,
                    "角色 · 动态",
                    skeletons = listOf("hero"),
                    spineVersion = "3.8.99"
                )
            )
        )
        val pkg = plan.packages.single()
        assertTrue(pkg.format.startsWith("Spine 3.8.99"))
        assertEquals("DynamicSkin/hero", pkg.folder)
        assertEquals("DynamicSkin/hero/hero.skel", pkg.entry)
        val paths = plan.entries.map { it.archivePath }
        assertTrue("DynamicSkin/hero/hero.skel" in paths)
        assertTrue("DynamicSkin/hero/hero.atlas" in paths)
        assertTrue("DynamicSkin/hero/hero.png" in paths)
        assertTrue("DynamicSkin/hero/hero_2.png" in paths)
        assertTrue("DynamicSkin/hero/unused.tmp" in paths)
        assertFalse(paths.any { it.endsWith(AssetFiles.SPINE_META) })

        val out = ByteArrayOutputStream()
        GameAssetPackager.writeZip(plan, out)
        val zip = readZip(out.toByteArray())
        assertArrayEquals(File(dir, "hero.skel").readBytes(), zip.getValue("DynamicSkin/hero/hero.skel"))
        assertArrayEquals(File(dir, "hero_2.png").readBytes(), zip.getValue("DynamicSkin/hero/hero_2.png"))
        val manifest = Json { ignoreUnknownKeys = true }.decodeFromString<GameExportManifest>(
            zip.getValue("manifest.json").toString(Charsets.UTF_8)
        )
        assertEquals("Spine 3.8.99 (.skel + .atlas + PNG pages)", manifest.resources.single().format)
    }

    @Test
    fun `Spine 缺图集页时拒绝导出`() {
        val root = tempDir()
        val dir = createSpine(root, "hero", listOf("hero.png", "hero_2.png"))
        File(dir, "hero_2.png").delete()
        val error = runCatching {
            GameAssetPackager.plan(listOf(target(GameAssetKind.SD_CHAR, "hero", dir)))
        }.exceptionOrNull()
        assertTrue(error is GameAssetExportException)
        assertTrue(error!!.message!!.contains("Spine 图集页缺失：hero_2.png"))
    }

    @Test
    fun `Spine 损坏的骨骼被拦截`() {
        val root = tempDir()
        val dir = createSpine(root, "hero")
        writeFile(dir, "hero.skel", ByteArray(32) { 0 })
        val error = runCatching {
            GameAssetPackager.plan(listOf(target(GameAssetKind.SD_CHAR, "hero", dir)))
        }.exceptionOrNull()
        assertTrue(error is GameAssetExportException)
        assertTrue(error!!.message!!.contains("头部无法识别"))
    }

    @Test
    fun `动态皮肤只选一层也带齐 B M T 整组`() = runBlocking {
        val root = tempDir()
        val b = createSpine(File(root, "zhibojianb"), "zhibojianb")
        val t = createSpine(File(root, "zhibojiant"), "zhibojiant")
        val plan = GameAssetPackager.plan(
            listOf(
                target(
                    GameAssetKind.DYNAMIC_SKIN,
                    "zhibojiant",
                    t,
                    "直播皮肤",
                    skeletons = listOf("zhibojiant"),
                    spineVersion = "3.8.99"
                )
            )
        )
        assertEquals(1, plan.selectedCount)
        assertEquals(1, plan.packages.size)
        val pkg = plan.packages.single()
        assertEquals("zhibojian", pkg.id)
        assertEquals("DynamicSkin/zhibojian", pkg.folder)
        assertEquals(listOf("zhibojiant"), pkg.selectedIds)
        assertEquals(listOf("zhibojianb", "zhibojiant"), pkg.layers.map { it.id })
        assertEquals(
            listOf("DynamicSkin/zhibojian/zhibojianb", "DynamicSkin/zhibojian/zhibojiant"),
            pkg.layers.map { it.folder }
        )
        val zip = readZip(ByteArrayOutputStream().also { GameAssetPackager.writeZip(plan, it) }.toByteArray())
        assertTrue("DynamicSkin/zhibojian/zhibojianb/zhibojianb.skel" in zip)
        assertTrue("DynamicSkin/zhibojian/zhibojiant/zhibojiant.skel" in zip)
        assertTrue("DynamicSkin/zhibojian/zhibojiant/zhibojiant.png" in zip)
        assertTrue(b.isDirectory)
    }

    @Test
    fun `动态皮肤同时选中多层只生成一个包且数量不丢`() {
        val root = tempDir()
        val b = createSpine(File(root, "zhibojianb"), "zhibojianb")
        val m = createSpine(File(root, "zhibojianm"), "zhibojianm")
        val t = createSpine(File(root, "zhibojiant"), "zhibojiant")
        val plan = GameAssetPackager.plan(
            listOf(
                target(GameAssetKind.DYNAMIC_SKIN, "zhibojianb", b, skeletons = listOf("zhibojianb")),
                target(GameAssetKind.DYNAMIC_SKIN, "zhibojianm", m, skeletons = listOf("zhibojianm")),
                target(GameAssetKind.DYNAMIC_SKIN, "zhibojiant", t, skeletons = listOf("zhibojiant"))
            ),
            nowMillis = 1_700_000_000_000L
        )
        assertEquals(3, plan.selectedCount)
        assertEquals(1, plan.packages.size)
        assertEquals(listOf("zhibojianb", "zhibojianm", "zhibojiant"), plan.packages.single().selectedIds)
        assertEquals(3, plan.packages.single().layers.size)
        assertTrue(plan.archiveName.startsWith("BLYY_GameAssets_"))
        assertTrue(plan.archiveName.endsWith(".zip"))
    }

    @Test
    fun `静态图输出原始完整 PNG`() = runBlocking {
        val root = tempDir()
        val dir = File(root, "2b_2").apply { mkdirs() }
        val image = writeFile(dir, "painting.png", pngBytes())
        writeText(dir, AssetFiles.PAINTING_META, """{"file":"painting.png","width":1,"height":1}""")
        val plan = GameAssetPackager.plan(
            listOf(
                target(
                    GameAssetKind.PAINTING,
                    "2b_2",
                    dir,
                    "2B · 须臾的休憩",
                    preview = image,
                    width = 1,
                    height = 1
                )
            )
        )
        val pkg = plan.packages.single()
        assertEquals("Painting/2b_2", pkg.folder)
        assertEquals("Painting/2b_2/2b_2.png", pkg.entry)
        assertTrue(pkg.format.startsWith("PNG image (1×1)"))
        assertFalse(plan.entries.any { it.archivePath.endsWith(AssetFiles.PAINTING_META) })
        val out = ByteArrayOutputStream()
        GameAssetPackager.writeZip(plan, out)
        val zip = readZip(out.toByteArray())
        assertArrayEquals(pngBytes(), zip.getValue("Painting/2b_2/2b_2.png"))
        assertEquals(1, plan.packages.size)
    }

    @Test
    fun `截断的 PNG 被拦截`() {
        val root = tempDir()
        val dir = File(root, "bad").apply { mkdirs() }
        val image = writeFile(dir, "painting.png", pngBytes().copyOf(20))
        val error = runCatching {
            GameAssetPackager.plan(
                listOf(target(GameAssetKind.PAINTING, "bad", dir, preview = image))
            )
        }.exceptionOrNull()
        assertTrue(error is GameAssetExportException)
        assertTrue(error!!.message!!.contains("图片文件损坏"))
    }

    @Test
    fun `混合导出按类型稳定排序并避免同名目录冲突`() {
        val root = tempDir()
        val live2d = createLive2d(root, "same")
        val imageDir = File(root, "same_image").apply { mkdirs() }
        val image = writeFile(imageDir, "painting.png", pngBytes())
        val plan = GameAssetPackager.plan(
            listOf(
                target(GameAssetKind.PAINTING, "same", imageDir, preview = image),
                target(GameAssetKind.LIVE2D, "same", live2d)
            ),
            nowMillis = 1_700_000_000_000L
        )
        assertEquals(2, plan.selectedCount)
        assertEquals(2, plan.packages.size)
        assertEquals(listOf("live2d", "painting"), plan.packages.map { it.kind.key })
        assertEquals(listOf("Live2D/same", "Painting/same"), plan.packages.map { it.folder })
        assertTrue(plan.archiveName.startsWith("BLYY_GameAssets_"))
        assertEquals(plan.entries.size, plan.entries.map { it.archivePath }.toSet().size)
    }

    @Test
    fun `仅大小写不同的资源目录在 ZIP 内加序号避免解压覆盖`() {
        val root = tempDir()
        val dir = File(root, "shared").apply { mkdirs() }
        val image = writeFile(dir, "painting.png", pngBytes())
        val plan = GameAssetPackager.plan(
            listOf(
                target(GameAssetKind.PAINTING, "foo", dir, preview = image),
                target(GameAssetKind.PAINTING, "Foo", dir, preview = image)
            )
        )
        assertEquals(2, plan.packages.size)
        assertEquals(listOf("Painting/Foo", "Painting/foo_2"), plan.packages.map { it.folder })
        assertTrue(plan.packages.all { it.entry.substringAfterLast('/').endsWith(".png") })
    }

    @Test
    fun `没有选择资源时抛出明确错误`() {
        try {
            GameAssetPackager.plan(emptyList())
            fail("应当抛出异常")
        } catch (e: GameAssetExportException) {
            assertEquals("没有选择要导出的资源", e.message)
        }
    }
}
