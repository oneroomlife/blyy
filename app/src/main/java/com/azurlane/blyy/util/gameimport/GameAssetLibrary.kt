package com.azurlane.blyy.util.gameimport

import android.content.Context
import android.util.Log
import com.azurlane.blyy.util.AvatarAssetIndex
import com.azurlane.blyy.util.Live2dLibrary
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 游戏资源库：四类导入资源的磁盘布局、扫描与增删改。
 *
 * 存储约定：
 * - Live2D 仍归 [Live2dLibrary] 管理（查看器 / 陪伴模式都依赖那个根目录，不做迁移）；
 * - 其余三类放到 `<app 外部私有目录>/game_assets/<kind>/<id>/`，与 Live2D 平级，
 *   免权限、adb 可直接推送；
 * - 解包暂存目录 `.game_assets_staging/<kind>/` 放在同级但不属于资源根，
 *   半成品不会被 [scan] 当成坏资源。
 */
@Singleton
class GameAssetLibrary @Inject constructor(
    @ApplicationContext private val context: Context,
    private val live2dLibrary: Live2dLibrary,
    private val avatarAssets: AvatarAssetIndex
) {
    companion object {
        private const val TAG = "GameAssetLibrary"
        private const val ROOT_NAME = "game_assets"
        private const val STAGING_NAME = ".game_assets_staging"

        /** [measureCache] 容量上限：覆盖常见库规模（几千个资源目录） */
        private const val MeasureCacheCapacity = 8192

        /** Spine / 动态皮肤可选作背景采样的图集页后缀 */
        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")
    }

    private fun baseDir(): File = context.getExternalFilesDir(null) ?: context.filesDir

    /** 某类资源的根目录（不存在时自动创建） */
    fun rootDir(kind: GameAssetKind): File = when (kind) {
        GameAssetKind.LIVE2D -> live2dLibrary.rootDir()
        else -> File(baseDir(), "$ROOT_NAME/${kind.key}").apply { if (!exists()) mkdirs() }
    }

    fun rootPath(kind: GameAssetKind): String = rootDir(kind).absolutePath

    /** 解包暂存目录（与资源根同分区，rename 才是原子操作） */
    fun stagingDir(kind: GameAssetKind): File =
        File(baseDir(), "$STAGING_NAME/${kind.key}").apply { if (!exists()) mkdirs() }

    fun isValidId(id: String): Boolean =
        id.isNotBlank() && !id.contains('/') && !id.contains('\\') && !id.contains("..") &&
            !id.startsWith('.')

    /** 单个资源的目录 */
    fun dirOf(kind: GameAssetKind, id: String): File = File(rootDir(kind), id)

    /**
     * 全库扫描：四类资源目录互不重叠，**并发**扫描。
     *
     * 立绘/过场图动辄几千个目录，每个目录要读侧车 + 统计体积，串行时总耗时是四段相加；
     * 并发后接近「最慢的那一类」，这也是导入/删除/重命名后 refreshLibrary 的耗时大头。
     */
    suspend fun scanAll(): Map<GameAssetKind, List<GameAssetInfo>> = withContext(Dispatchers.IO) {
        coroutineScope {
            GameAssetKind.ordered
                .map { kind ->
                    async {
                        kind to runCatching { scan(kind) }
                            .onFailure { Log.w(TAG, "扫描 ${kind.key} 失败", it) }
                            .getOrDefault(emptyList())
                    }
                }
                .awaitAll()
                .toMap()
        }
    }

    /**
     * 轻量扫描：只返回各类资源在磁盘上实际存在的 id 集合。
     *
     * 供扫描状态判定（`GameBundleScanner.resolveState`）使用——那里只需要
     * 「这个 id 在不在」，不需要完整资源信息；走 [scanAll] 会对每个资产目录
     * walkTopDown 统计大小、解析侧车与 Spine 头，资产一多就是纯浪费的重复 IO。
     *
     * 有效性准入门与 [scan] 一致：Spine 看有无 `.skel`，图片类看有无图片文件
     * （分层残图目录同样排除），Live2D 看有无 `model3.json`。
     */
    suspend fun scanAllIds(): Map<GameAssetKind, Set<String>> = withContext(Dispatchers.IO) {
        // 与 scanAll 同理：四类目录并发列举，避免一次「找状态」把四段 listFiles 串起来等
        coroutineScope {
            GameAssetKind.ordered
                .map { kind ->
                    async {
                        kind to runCatching { scanIds(kind) }
                            .onFailure { Log.w(TAG, "扫描 ${kind.key} id 失败", it) }
                            .getOrDefault(emptySet())
                    }
                }
                .awaitAll()
                .toMap()
        }
    }

    private fun scanIds(kind: GameAssetKind): Set<String> {
        val dirs = rootDir(kind).listFiles { f -> f.isDirectory }?.sortedBy { it.name }.orEmpty()
        return when (kind) {
            // 与 Live2dLibrary.scan() 同一口径：模型文件可能不在目录第一层
            // （手动导入的包常是 <id>/subdir/xxx.model3.json），这里必须递归判定，
            // 否则游戏资源页与 Live2D 库两边状态对不上
            GameAssetKind.LIVE2D -> dirs
                .filter { dir -> hasFileRecursively(dir, ".model3.json") }
            GameAssetKind.PAINTING, GameAssetKind.LOADING_BG -> dirs
                // 分层包（_rw/_bjN/_front）单独展示是残图，与 scanImageAssets 的过滤保持一致
                .filterNot { kind == GameAssetKind.PAINTING && GameAssetNaming.isPaintingLayer(it.name) }
                .filter { dir ->
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".png", true) }
                        .orEmpty().isNotEmpty()
                }
            else -> dirs
                .filter { dir ->
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".skel", true) }
                        .orEmpty().isNotEmpty()
                }
        }.map { it.name }.toSet()
    }

    /**
     * 目录内（含任意子目录）是否存在指定后缀的文件。
     * [maxDepth] 与 Live2dLibrary 的扫描深度保持一致，避免深层垃圾目录拖慢扫描。
     */
    private fun hasFileRecursively(dir: File, suffix: String, maxDepth: Int = 4): Boolean {
        val queue = ArrayDeque<Pair<File, Int>>()
        queue.addLast(dir to 0)
        while (queue.isNotEmpty()) {
            val (cur, depth) = queue.removeFirst()
            val children = cur.listFiles() ?: continue
            for (child in children) {
                if (child.isFile && child.name.endsWith(suffix, ignoreCase = true)) return true
            }
            if (depth < maxDepth) {
                for (child in children) if (child.isDirectory) queue.addLast(child to depth + 1)
            }
        }
        return false
    }

    suspend fun scan(kind: GameAssetKind): List<GameAssetInfo> = withContext(Dispatchers.IO) {
        when (kind) {
            GameAssetKind.LIVE2D -> scanLive2d()
            // 立绘与过场图都是「一张 PNG + 侧车」的图片型资源
            GameAssetKind.PAINTING, GameAssetKind.LOADING_BG -> scanImageAssets(kind)
            else -> scanSpineAssets(kind)
        }
    }

    suspend fun find(kind: GameAssetKind, id: String): GameAssetInfo? = withContext(Dispatchers.IO) {
        if (!isValidId(id)) return@withContext null
        val dir = dirOf(kind, id)
        if (!dir.isDirectory) return@withContext null
        runCatching { toInfo(kind, dir) }.getOrNull()
    }

    /**
     * 删除一个资源目录（图片/骨骼/侧车一并删除）。
     * Live2D 走原有库，保证缩略图缓存也被清掉。
     */
    suspend fun delete(kind: GameAssetKind, id: String): Boolean = withContext(Dispatchers.IO) {
        if (!isValidId(id)) return@withContext false
        if (kind == GameAssetKind.LIVE2D) return@withContext live2dLibrary.delete(id)
        val dir = dirOf(kind, id)
        val ok = runCatching { dir.deleteRecursively() }.getOrDefault(false)
        if (!ok) Log.w(TAG, "删除失败：${kind.key}/$id")
        invalidateMeasure(dir)
        // SD 资源库与秘书舰共用同一份目录索引：删除后要让它重新扫
        if (ok && kind == GameAssetKind.SD_CHAR) {
            runCatching { com.azurlane.blyy.util.SDResourceManager.onGameImportChanged() }
        }
        ok || !dir.exists()
    }

    /** 重命名：目录内引用全为相对路径，直接改目录名安全 */
    suspend fun rename(kind: GameAssetKind, id: String, newName: String): String? =
        withContext(Dispatchers.IO) {
            if (kind == GameAssetKind.LIVE2D) return@withContext live2dLibrary.rename(id, newName)
            val sanitized = GameAssetNaming.sanitizeId(newName)
            when {
                !isValidId(id) -> "无效的资源 ID"
                newName.isBlank() -> "名称不能为空"
                sanitized == id -> null
                dirOf(kind, sanitized).exists() -> "已存在同名资源"
                !dirOf(kind, id).isDirectory -> "资源不存在"
                !dirOf(kind, id).renameTo(dirOf(kind, sanitized)) -> "重命名失败（文件可能被占用）"
                else -> {
                    // 路径变了：体积缓存按路径为键，旧的直接失效
                    invalidateMeasure(dirOf(kind, id))
                    invalidateMeasure(dirOf(kind, sanitized))
                    // 秘书舰的 SD 资源库按目录名建索引，改名后要重建
                    if (kind == GameAssetKind.SD_CHAR) {
                        runCatching { com.azurlane.blyy.util.SDResourceManager.onGameImportChanged() }
                    }
                    null
                }
            }
        }

    // ------------------------------------------------------------------ 内部：扫描

    private suspend fun scanLive2d(): List<GameAssetInfo> {
        val (models, invalid) = live2dLibrary.scan()
        if (invalid.isNotEmpty()) {
            Log.i(TAG, "Live2D 无效目录：${invalid.joinToString { it.id + "(" + it.reason + ")" }}")
        }
        return models.map { model ->
            GameAssetInfo(
                kind = GameAssetKind.LIVE2D,
                id = model.id,
                dir = model.dir,
                sizeBytes = model.sizeBytes,
                fileCount = model.fileCount,
                // 列表「按时间排序」用：目录 mtime（整目录重建式导入，≈ 导入时间）
                modifiedAt = model.dir.lastModified(),
                pageCount = model.textures.size,
                previewFile = model.thumbFile,
                backdropFile = model.thumbFile,
                avatarAsset = model.avatarAsset,
                variantLabel = GameAssetNaming.variantOf(model.id)?.second,
                sourceNote = model.motionGroups.size.takeIf { it > 0 }?.let { "$it 组动作" }
            )
        }
    }

    private fun scanSpineAssets(kind: GameAssetKind): List<GameAssetInfo> {
        val root = rootDir(kind)
        val dirs = root.listFiles { f -> f.isDirectory }?.sortedBy { it.name }.orEmpty()
        return dirs.mapNotNull { dir ->
            runCatching { toSpineInfo(kind, dir) }
                .onFailure { Log.w(TAG, "解析 Spine 资源失败：${dir.name}", it) }
                .getOrNull()
        }
    }

    private fun scanImageAssets(kind: GameAssetKind): List<GameAssetInfo> {
        val root = rootDir(kind)
        val dirs = root.listFiles { f -> f.isDirectory }?.sortedBy { it.name }.orEmpty()
        return dirs
            // 立绘的分层包（`_rw` 人物层 / `_bjN` 背景条 / `_front` 前景层 / `_shophx` 缩略图）
            // 单独展示都是残图：历史导入遗留的这类目录也不再列进资源库，
            // 免得用户点开看到「拼接错位 / 部分缺失」的立绘。
            .filterNot { kind == GameAssetKind.PAINTING && GameAssetNaming.isPaintingLayer(it.name) }
            .mapNotNull { dir ->
                runCatching { toImageInfo(kind, dir) }
                    .onFailure { Log.w(TAG, "解析图片资源失败：${kind.key}/${dir.name}", it) }
                    .getOrNull()
            }
    }

    private suspend fun toInfo(kind: GameAssetKind, dir: File): GameAssetInfo? = when (kind) {
        GameAssetKind.LIVE2D -> scanLive2d().firstOrNull { it.id == dir.name }
        GameAssetKind.PAINTING, GameAssetKind.LOADING_BG -> toImageInfo(kind, dir)
        else -> toSpineInfo(kind, dir)
    }

    private fun toSpineInfo(kind: GameAssetKind, dir: File): GameAssetInfo? {
        val meta = AssetMetaStore.readSpine(dir)
        val metaSkeletons = meta?.skeletons?.map { it.name }.orEmpty()
        // 侧车已记录骨骼列表时不再对每个目录 listFiles：几千个 Spine 资源的刷新
        // 每轮可少掉数千次目录枚举；侧车缺失/为空（历史产物）才退回扫目录。
        val skeletons = metaSkeletons.ifEmpty {
            dir.listFiles { f -> f.isFile && f.name.endsWith(".skel", true) }
                ?.sortedBy { it.name }
                ?.map { it.nameWithoutExtension }
                .orEmpty()
        }
        if (skeletons.isEmpty()) return null
        val primary = meta?.primary?.takeIf { it in skeletons }
            ?: skeletons.minByOrNull { it.length }
            ?: skeletons.first()
        val version = meta?.skeletons?.firstOrNull { it.name == primary }?.version
            ?: SpineBinaryHeader.readVersion(File(dir, "$primary.skel"))
        val pages = meta?.skeletons?.flatMap { it.pages }?.distinct()
            ?: dir.listFiles { f -> f.isFile && f.name.endsWith(".png", true) }?.map { it.name }
            ?: emptyList()
        val (size, count) = measure(dir)
        return GameAssetInfo(
            kind = kind,
            id = dir.name,
            dir = dir,
            sizeBytes = size,
            fileCount = count,
            modifiedAt = dir.lastModified(),
            skeletons = skeletons,
            primarySkeleton = primary,
            spineVersion = version,
            pageCount = pages.size,
            backdropFile = pickBackdropPage(dir, pages),
            avatarAsset = avatarAssets.resolve(dir.name),
            variantLabel = GameAssetNaming.variantOf(dir.name)?.second,
            versionLabel = version?.let { "Spine $it" }
        )
    }

    private fun toImageInfo(kind: GameAssetKind, dir: File): GameAssetInfo? {
        val meta = AssetMetaStore.readPainting(dir)
        val image = File(dir, meta?.file ?: AssetFiles.PAINTING_IMAGE)
        if (!image.isFile) return null
        val (size, count) = measure(dir)
        val dims = meta?.takeIf { it.width > 0 && it.height > 0 }
        return GameAssetInfo(
            kind = kind,
            id = dir.name,
            dir = dir,
            sizeBytes = size,
            fileCount = count,
            modifiedAt = dir.lastModified(),
            pageCount = 1,
            imageWidth = dims?.width ?: 0,
            imageHeight = dims?.height ?: 0,
            paintingMode = meta?.mode,
            paintingLayers = meta?.layers ?: 0,
            paintingAtlas = meta?.atlas,
            paintingWarning = meta?.warning,
            previewFile = image,
            backdropFile = image,
            avatarAsset = avatarAssets.resolve(dir.name),
            variantLabel = GameAssetNaming.variantOf(dir.name)?.second,
            // 分辨率由 imageWidth/imageHeight 展示，这里不再重复写 versionLabel
            versionLabel = null
        )
    }

    /**
     * 选一张图集页作为模糊背景采样源。
     *
     * 不读取像素、不做完整解码：只 stat 目录里已有的页文件，按体积取最大的一页
     * （通常也是内容最多的一页）。这里读到的仍是真实资源像素，经过 64px 高斯
     * 模糊后图集碎片已被完全抹平，只留下该资源的主色与明暗氛围。
     */
    private fun pickBackdropPage(dir: File, pages: List<String>): File? {
        // 正常路径：pages 已经来自侧车或本次 scan 的目录列举，不再重复 listFiles。
        val fromPages = pages.asSequence()
            .map { File(dir, it) }
            .filter { it.isFile }
            .maxByOrNull { it.length() }
        if (fromPages != null) return fromPages
        // 侧车陈旧 / 仅记录了被移除的页：极少数情况下再扫一次目录兜底。
        return dir.listFiles { f ->
            f.isFile && f.extension.lowercase() in IMAGE_EXTENSIONS
        }?.maxByOrNull { it.length() }
    }

    /** 目录体积/文件数缓存条目：目录 mtime + 派生结果 */
    private data class DirMeasure(val modified: Long, val size: Long, val count: Int)

    /**
     * [measure] 的结果缓存（LRU）。
     *
     * `measure` 要对整个资产目录 walkTopDown + 逐文件 stat；而 `scanAll()` 在每次导入、
     * 删除、重命名后都会跑一遍全库 —— 6000+ 个立绘目录就是几万次 stat 排在同一批 IO 线程上，
     * 这就是「导入完返回列表要等一下」的主要来源。
     *
     * 目录 mtime 在「直接子项增删」时必然变化（导入新增文件、删除目录都会命中），
     * 因此以 mtime 为指纹足够；[delete]/[rename] 成功后还会主动剔除，双保险。
     * 唯一漏网场景是「只改动子目录内部的文件」——导入产物本身是重建目录，不会出现。
     */
    private val measureCache = object : LinkedHashMap<String, DirMeasure>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DirMeasure>?): Boolean =
            size > MeasureCacheCapacity
    }

    private fun measure(dir: File): Pair<Long, Int> {
        val modified = dir.lastModified()
        synchronized(measureCache) {
            measureCache[dir.path]?.let { hit ->
                if (hit.modified == modified) return hit.size to hit.count
            }
        }
        var size = 0L
        var count = 0
        dir.walkTopDown().forEach { f ->
            if (f.isFile) {
                size += f.length()
                count++
            }
        }
        synchronized(measureCache) { measureCache[dir.path] = DirMeasure(modified, size, count) }
        return size to count
    }

    /** 让某个资源目录的体积缓存失效（删除/改名后调用） */
    private fun invalidateMeasure(dir: File) {
        synchronized(measureCache) { measureCache.remove(dir.path) }
    }
}
