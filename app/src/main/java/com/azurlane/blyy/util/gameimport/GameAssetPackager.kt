package com.azurlane.blyy.util.gameimport

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 导出失败：消息直接面向用户，说明是哪个资源、缺了什么。
 *
 * 打包采用「先完整校验、再写 ZIP」：只要一个被选资源不完整就整体失败，
 * 不会产出看似成功、解压后却缺图/缺骨骼的半成品包。
 */
class GameAssetExportException(message: String, cause: Throwable? = null) : IOException(message, cause)

/** 一个待导出的已导入资源（显示名由调用方用统一命名规则解析）。 */
data class GameAssetExportTarget(
    val asset: GameAssetInfo,
    val displayName: String
)

@Serializable
data class GameExportManifest(
    val schemaVersion: Int = 1,
    val generator: String = "BLYY",
    val createdAt: Long,
    val selectedCount: Int,
    val resourceCount: Int,
    val resources: List<GameExportResourceInfo>
)

@Serializable
data class GameExportResourceInfo(
    val kind: String,
    val kindLabel: String,
    val id: String,
    val name: String,
    /** 该包实际覆盖的已选资源 id（动态皮肤 B/M/T 组可能一次覆盖多个选中项）。 */
    val selectedIds: List<String>,
    val format: String,
    /** 资源在 ZIP 内的根目录。 */
    val folder: String,
    /** 外部软件应打开的主入口（model3.json / .skel / 图片）。 */
    val entry: String,
    val layers: List<GameExportLayerInfo> = emptyList(),
    val files: List<GameExportFileInfo>,
    val bytes: Long
)

@Serializable
data class GameExportLayerInfo(
    val order: Int,
    val id: String,
    val folder: String,
    val skeleton: String,
    val entry: String
)

@Serializable
data class GameExportFileInfo(
    val path: String,
    val bytes: Long
)

/** ZIP 中的一项：要么复制磁盘文件，要么写入清单/说明文本。 */
sealed interface GameExportEntry {
    val archivePath: String
    val bytes: Long

    data class FromFile(
        override val archivePath: String,
        val source: File,
        override val bytes: Long
    ) : GameExportEntry

    data class Inline(
        override val archivePath: String,
        val content: ByteArray
    ) : GameExportEntry {
        override val bytes: Long get() = content.size.toLong()
    }
}

data class GameExportPackage(
    val kind: GameAssetKind,
    val id: String,
    val name: String,
    val selectedIds: List<String>,
    val format: String,
    val folder: String,
    val entry: String,
    val layers: List<GameExportLayerInfo>,
    val files: List<GameExportEntry>
) {
    val bytes: Long get() = files.sumOf { it.bytes }
}

data class GameExportPlan(
    val archiveName: String,
    val createdAt: Long,
    val selectedCount: Int,
    val packages: List<GameExportPackage>,
    val manifest: GameExportManifest,
    val entries: List<GameExportEntry>,
    val totalBytes: Long
) {
    /** 清单与说明之外的资源文件数。 */
    val fileCount: Int get() = (entries.size - 2).coerceAtLeast(0)
}

/**
 * 游戏资源「解包导出」规划器与 ZIP 写入器（纯 Kotlin，无 Android 依赖，可 JVM 单测）。
 *
 * 导出包不是把应用私有目录简单压一遍，而是面向外部查看器/编辑器的标准结构：
 *
 * ```
 * manifest.json
 * README.txt
 * Live2D/<id>/<id>.model3.json + model.moc3 + textures/ + physics3.json + motions/ ...
 * SD/<id>/<name>.skel + <name>.atlas + <page>.png ...
 * DynamicSkin/<base>/<layer>/...         # 单层直接平铺；B/M/T 分包按图层目录保留
 * Painting/<id>/<id>.png
 * LoadingBg/<id>/<id>.png
 * ```
 *
 * 应用内部侧车（`_blyy_source.json` / `spine.json`）与缩略图不进入包；资源元信息改由
 * 包根 `manifest.json` 描述。所有文件保持原始字节，不重新编码、不改引用，避免二次损失。
 */
object GameAssetPackager {

    const val MANIFEST_NAME = "manifest.json"
    const val README_NAME = "README.txt"

    private const val MODEL3_SUFFIX = ".model3.json"
    private const val LIVE2D_MAX_SCAN_DEPTH = 4
    private val DRIVE_PREFIX = Regex("^[A-Za-z]:")
    private val MOC3_MAGIC = byteArrayOf(
        'M'.code.toByte(), 'O'.code.toByte(), 'C'.code.toByte(), '3'.code.toByte()
    )

    private val manifestJson = Json {
        encodeDefaults = true
        prettyPrint = true
    }
    private val readJson = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    private data class SourceFile(val relativePath: String, val file: File, val bytes: Long)

    private data class SpineDirInfo(
        val id: String,
        val skeletons: List<String>,
        val primary: String,
        val version: String?,
        val pages: List<String>,
        val sources: List<SourceFile>
    )

    private data class SpineLayerDraft(
        val info: SpineDirInfo,
        val folder: String,
        val entry: String,
        val files: List<GameExportEntry>
    )

    /**
     * 先做全量校验并生成确定性的导出计划。
     *
     * @throws GameAssetExportException 任何被选资源目录缺失、引用文件缺失/越界或格式损坏
     */
    fun plan(
        targets: List<GameAssetExportTarget>,
        nowMillis: Long = System.currentTimeMillis()
    ): GameExportPlan {
        if (targets.isEmpty()) throw GameAssetExportException("没有选择要导出的资源")

        val sorted = targets
            .distinctBy { it.asset.kind to it.asset.id }
            .sortedWith(
                compareBy<GameAssetExportTarget> { kindOrder(it.asset.kind) }
                    .thenBy { it.asset.id.lowercase(Locale.ROOT) }
                    .thenBy { it.asset.id }
            )

        // 动态皮肤的 B/M/T 是同一角色的独立层包：按组导出，选中任一层都带齐整组，
        // 同时选中多个层也只为这一组生成一个包。
        val dynamicGroups = HashMap<String, List<File>>()
        val dynamicGroupOf = HashMap<String, String>()
        for (target in sorted) {
            if (target.asset.kind != GameAssetKind.DYNAMIC_SKIN) continue
            val canonicalDir = runCatching { target.asset.dir.canonicalFile }.getOrNull()
                ?: continue
            val key = SpineSkinGrouping.layerKey(target.asset.id)?.base
            if (key == null) continue
            val companions = runCatching {
                SpineSkinGrouping.companionDirs(canonicalDir, target.asset.id)
            }.getOrDefault(listOf(canonicalDir))
            if (companions.size > 1) {
                dynamicGroupOf[target.asset.id] = key
                dynamicGroups.putIfAbsent(key, companions)
            }
        }

        val usedFolders = HashSet<String>()
        val packages = ArrayList<GameExportPackage>()
        val emittedGroups = HashSet<String>()

        for (target in sorted) {
            when (target.asset.kind) {
                GameAssetKind.LIVE2D -> {
                    val folder = uniqueFolder(typeDir(target.asset.kind), target.asset.id, usedFolders)
                    packages += planLive2d(target, folder)
                }

                GameAssetKind.SD_CHAR -> {
                    val folder = uniqueFolder(typeDir(target.asset.kind), target.asset.id, usedFolders)
                    packages += planSingleSpine(target, folder)
                }

                GameAssetKind.DYNAMIC_SKIN -> {
                    val groupKey = dynamicGroupOf[target.asset.id]
                    if (groupKey == null) {
                        val folder = uniqueFolder(typeDir(target.asset.kind), target.asset.id, usedFolders)
                        packages += planSingleSpine(target, folder)
                    } else {
                        if (!emittedGroups.add(groupKey)) continue
                        val companions = dynamicGroups[groupKey] ?: listOf(target.asset.dir)
                        val selectedInGroup = sorted.filter {
                            it.asset.kind == GameAssetKind.DYNAMIC_SKIN &&
                                dynamicGroupOf[it.asset.id] == groupKey
                        }
                        val folder = uniqueFolder(typeDir(target.asset.kind), groupKey, usedFolders)
                        packages += planDynamicGroup(target, selectedInGroup, companions, folder)
                    }
                }

                GameAssetKind.PAINTING, GameAssetKind.LOADING_BG -> {
                    val folder = uniqueFolder(typeDir(target.asset.kind), target.asset.id, usedFolders)
                    packages += planImage(target, folder)
                }
            }
        }

        val manifest = GameExportManifest(
            createdAt = nowMillis,
            selectedCount = sorted.size,
            resourceCount = packages.size,
            resources = packages.map { pkg ->
                GameExportResourceInfo(
                    kind = pkg.kind.key,
                    kindLabel = pkg.kind.label,
                    id = pkg.id,
                    name = pkg.name,
                    selectedIds = pkg.selectedIds,
                    format = pkg.format,
                    folder = pkg.folder,
                    entry = pkg.entry,
                    layers = pkg.layers,
                    files = pkg.files.map { GameExportFileInfo(it.archivePath, it.bytes) },
                    bytes = pkg.bytes
                )
            }
        )
        val manifestBytes = manifestJson.encodeToString(manifest).toByteArray(Charsets.UTF_8)
        val readmeBytes = buildReadme(packages, sorted.size, nowMillis).toByteArray(Charsets.UTF_8)

        val entries = buildList {
            add(GameExportEntry.Inline(MANIFEST_NAME, manifestBytes))
            add(GameExportEntry.Inline(README_NAME, readmeBytes))
            packages.forEach { addAll(it.files) }
        }
        val duplicate = entries.groupBy { it.archivePath }.entries.firstOrNull { it.value.size > 1 }
        if (duplicate != null) {
            throw GameAssetExportException("导出包内出现重复路径：${duplicate.key}")
        }

        return GameExportPlan(
            archiveName = archiveNameOf(sorted, nowMillis),
            createdAt = nowMillis,
            selectedCount = sorted.size,
            packages = packages,
            manifest = manifest,
            entries = entries,
            totalBytes = entries.sumOf { it.bytes }
        )
    }

    /**
     * 把导出计划写成标准 ZIP（UTF-8 文件名、DEFLATE 兼容所有常见解压器）。
     *
     * 不关闭调用方的 [output]（方便 MediaStore / SAF 自己管理生命周期），但会调用
     * `finish()` 写完 ZIP 中央目录。协程取消时会在块边界立即抛出 CancellationException，
     * 由调用方删除未完成的输出。
     */
    suspend fun writeZip(
        plan: GameExportPlan,
        output: OutputStream,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ) {
        val zip = ZipOutputStream(output, Charsets.UTF_8)
        zip.setLevel(Deflater.BEST_SPEED)

        val owners = HashMap<String, Pair<Int, String>>()
        plan.packages.forEachIndexed { index, pkg ->
            val owner = index to (pkg.name.ifBlank { pkg.id })
            pkg.files.forEach { entry -> owners[entry.archivePath] = owner }
        }

        val total = plan.totalBytes.coerceAtLeast(1L)
        var written = 0L
        var lastReportAt = 0L
        val buffer = ByteArray(64 * 1024)

        suspend fun report(fraction: Float, message: String, force: Boolean = false) {
            val now = System.nanoTime() / 1_000_000L
            if (force || now - lastReportAt >= 80L) {
                lastReportAt = now
                onProgress(fraction.coerceIn(0f, 1f), message)
            }
        }

        try {
            onProgress(0f, "正在准备 ZIP")
            for (entry in plan.entries) {
                currentCoroutineContext().ensureActive()
                val owner = owners[entry.archivePath]
                val label = if (owner == null) {
                    if (entry.archivePath == MANIFEST_NAME) "写入资源清单" else "写入加载说明"
                } else {
                    "正在打包 ${owner.first + 1}/${plan.packages.size} · ${owner.second}"
                }

                zip.putNextEntry(ZipEntry(entry.archivePath).apply { time = plan.createdAt })
                when (entry) {
                    is GameExportEntry.Inline -> {
                        zip.write(entry.content)
                        written += entry.bytes
                    }

                    is GameExportEntry.FromFile -> {
                        entry.source.inputStream().buffered().use { input ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (read == 0) continue
                                zip.write(buffer, 0, read)
                                written += read
                                report(
                                    fraction = written.toFloat() / total.toFloat(),
                                    message = label
                                )
                            }
                        }
                    }
                }
                zip.closeEntry()
                report(written.toFloat() / total.toFloat(), label, force = true)
            }
            zip.finish()
            zip.flush()
            onProgress(1f, "打包完成")
        } catch (t: Throwable) {
            // 取消/IO 异常时释放 ZipOutputStream 内部的 Deflater 原生资源；
            // 未完成的下载项由调用方删除，不把这段收尾写出的残缺目录当成成品。
            runCatching { zip.close() }
            throw t
        }
    }

    // ------------------------------------------------------------------ 各类资源规划

    private fun planLive2d(target: GameAssetExportTarget, folder: String): GameExportPackage {
        val asset = target.asset
        val label = labelOf(target)
        val dir = canonicalDir(asset.dir, label)
        val model3 = findModel3(dir) ?: cannot(label, "未找到 *.model3.json")
        val model3Rel = relativeInRoot(dir, model3) ?: cannot(label, "model3.json 不在资源目录内")
        val referenced = validateLive2dReferences(dir, model3, label)
        val sources = sourceFilesUnder(dir, setOf(AssetFiles.LIVE2D_SOURCE), label)
        val included = sources.map { it.relativePath }.toSet()
        referenced.forEach { ref ->
            if (ref !in included) {
                cannot(label, "model3.json 引用了内部或隐藏文件：$ref")
            }
        }
        if (sources.isEmpty()) cannot(label, "资源目录为空")

        val files = sources.map {
            GameExportEntry.FromFile("$folder/${it.relativePath}", it.file, it.bytes)
        }
        val entry = "$folder/$model3Rel"
        val version = runCatching {
            readJson.parseToJsonElement(model3.readText(Charsets.UTF_8))
                .let { it as? JsonObject }
                ?.get("Version")
                ?.let { it as? JsonPrimitive }
                ?.content
        }.getOrNull()

        return GameExportPackage(
            kind = asset.kind,
            id = asset.id,
            name = target.displayName.ifBlank { asset.id },
            selectedIds = listOf(asset.id),
            format = "Cubism ${version ?: "3/4"} (model3.json + moc3 + textures + motions)",
            folder = folder,
            entry = entry,
            layers = emptyList(),
            files = files.sortedBy { it.archivePath }
        )
    }

    private fun planSingleSpine(target: GameAssetExportTarget, folder: String): GameExportPackage {
        val label = labelOf(target)
        val layer = spineLayerDraft(
            label = label,
            dir = target.asset.dir,
            folder = folder,
            idHint = target.asset.id,
            primaryHint = target.asset.primarySkeleton,
            versionHint = target.asset.spineVersion
        )
        val layers = listOf(
            GameExportLayerInfo(
                order = 0,
                id = layer.info.id,
                folder = layer.folder,
                skeleton = layer.info.primary,
                entry = layer.entry
            )
        )
        return GameExportPackage(
            kind = target.asset.kind,
            id = target.asset.id,
            name = target.displayName.ifBlank { target.asset.id },
            selectedIds = listOf(target.asset.id),
            format = spineFormat(listOf(layer.info)),
            folder = folder,
            entry = layer.entry,
            layers = layers,
            files = layer.files
        )
    }

    private fun planDynamicGroup(
        firstTarget: GameAssetExportTarget,
        selectedTargets: List<GameAssetExportTarget>,
        companionDirs: List<File>,
        folder: String
    ): GameExportPackage {
        val grouped = companionDirs.size > 1
        val usedLayerFolders = HashSet<String>()
        val drafts = companionDirs.map { dir ->
            val canonical = runCatching { dir.canonicalFile }.getOrDefault(dir)
            val isSelectedPrimary = canonical.absolutePath == runCatching { firstTarget.asset.dir.canonicalPath }.getOrDefault("")
            val matchingTarget = selectedTargets.firstOrNull {
                runCatching { it.asset.dir.canonicalPath }.getOrNull() == canonical.absolutePath
            }
            val label = labelOf(matchingTarget ?: firstTarget)
            val layerFolder = if (grouped) {
                val segment = uniqueSegment(canonical.name, usedLayerFolders)
                "$folder/$segment"
            } else {
                folder
            }
            spineLayerDraft(
                label = "$label/${canonical.name}",
                dir = canonical,
                folder = layerFolder,
                idHint = canonical.name,
                primaryHint = if (isSelectedPrimary) firstTarget.asset.primarySkeleton else null,
                versionHint = matchingTarget?.asset?.spineVersion
            )
        }

        val layers = drafts.mapIndexed { index, draft ->
            GameExportLayerInfo(
                order = index,
                id = draft.info.id,
                folder = draft.folder,
                skeleton = draft.info.primary,
                entry = draft.entry
            )
        }
        val selectedIds = selectedTargets
            .sortedWith(
                compareBy<GameAssetExportTarget> {
                    SpineSkinGrouping.layerKey(it.asset.id)?.order ?: Int.MAX_VALUE
                }.thenBy { it.asset.id }
            )
            .map { it.asset.id }
            .distinct()

        return GameExportPackage(
            kind = GameAssetKind.DYNAMIC_SKIN,
            id = SpineSkinGrouping.layerKey(firstTarget.asset.id)?.base ?: firstTarget.asset.id,
            name = firstTarget.displayName.ifBlank { firstTarget.asset.id },
            selectedIds = selectedIds,
            format = spineFormat(drafts.map { it.info }),
            folder = folder,
            entry = layers.first().entry,
            layers = layers,
            files = drafts.flatMap { it.files }.sortedBy { it.archivePath }
        )
    }

    private fun spineLayerDraft(
        label: String,
        dir: File,
        folder: String,
        idHint: String,
        primaryHint: String?,
        versionHint: String?
    ): SpineLayerDraft {
        val root = canonicalDir(dir, label)
        val info = validateSpineDir(root, idHint, primaryHint, versionHint, label)
        val files = info.sources.map {
            GameExportEntry.FromFile("$folder/${it.relativePath}", it.file, it.bytes)
        }
        return SpineLayerDraft(
            info = info,
            folder = folder,
            entry = "$folder/${info.primary}.skel",
            files = files
        )
    }

    private fun planImage(target: GameAssetExportTarget, folder: String): GameExportPackage {
        val asset = target.asset
        val label = labelOf(target)
        val dir = canonicalDir(asset.dir, label)
        val previewRaw = asset.previewFile?.takeIf { it.isFile } ?: cannot(label, "图片文件缺失")
        val preview = runCatching { previewRaw.canonicalFile }.getOrElse {
            cannot(label, "无法读取图片文件：${previewRaw.name}")
        }
        if (!insideRoot(dir, preview)) cannot(label, "图片文件不在资源目录内")
        if (preview.length() <= 0L) cannot(label, "图片文件为空")
        val image = detectImage(preview) ?: cannot(label, "图片文件损坏或不是受支持的图片格式")
        val base = safeFileComponent(asset.id, "image")
        val name = "$base.${image.extension}"
        val archivePath = "$folder/$name"
        val entry = GameExportEntry.FromFile(archivePath, preview, preview.length())
        val dimensions = if (asset.imageWidth > 0 && asset.imageHeight > 0) {
            " (${asset.imageWidth}×${asset.imageHeight})"
        } else {
            ""
        }
        return GameExportPackage(
            kind = asset.kind,
            id = asset.id,
            name = target.displayName.ifBlank { asset.id },
            selectedIds = listOf(asset.id),
            format = "${image.label} image$dimensions",
            folder = folder,
            entry = archivePath,
            layers = emptyList(),
            files = listOf(entry)
        )
    }

    // ------------------------------------------------------------------ 完整性校验

    /**
     * 校验 model3.json 的必需/可选文件引用，返回引用到的相对路径集合。
     * 只接受相对 model3.json 所在目录、且落在资源目录内的路径，避免路径穿越。
     */
    private fun validateLive2dReferences(root: File, model3: File, label: String): Set<String> {
        val json = runCatching {
            readJson.parseToJsonElement(model3.readText(Charsets.UTF_8)) as? JsonObject
        }.getOrNull() ?: cannot(label, "model3.json 不是有效的 JSON 对象")
        val fileRefs = json["FileReferences"] as? JsonObject
            ?: cannot(label, "model3.json 缺少 FileReferences")
        val baseDir = model3.parentFile ?: root
        val refs = LinkedHashSet<String>()
        val included = sourceFilesUnder(root, setOf(AssetFiles.LIVE2D_SOURCE), label)
            .map { it.relativePath }.toSet()

        fun resolve(raw: String, what: String, allowMissingCheck: Boolean = true): String {
            val normalized = raw.replace('\\', '/').trim()
            if (normalized.isEmpty() || normalized.startsWith("/") || DRIVE_PREFIX.containsMatchIn(normalized)) {
                cannot(label, "model3.json 的 $what 路径非法：$raw")
            }
            val target = runCatching { File(baseDir, normalized).canonicalFile }.getOrElse {
                cannot(label, "model3.json 的 $what 路径无法解析：$raw")
            }
            if (!insideRoot(root, target)) {
                cannot(label, "model3.json 的 $what 路径越界：$raw")
            }
            if (!target.isFile) {
                cannot(label, "缺少 model3.json 引用的 $what：$raw")
            }
            val rel = relativeInRoot(root, target)
                ?: cannot(label, "model3.json 的 $what 不在资源目录内：$raw")
            if (rel.split('/').any { it.startsWith(".") }) {
                cannot(label, "model3.json 的 $what 指向内部或隐藏文件：$raw")
            }
            if (allowMissingCheck && rel !in included) {
                cannot(label, "model3.json 的 $what 未包含在导出文件集中：$raw")
            }
            refs += rel
            return rel
        }

        val mocRaw = fileRefs.string("Moc") ?: cannot(label, "model3.json 未声明 Moc")
        val mocRel = resolve(mocRaw, "Moc 模型")
        val mocFile = File(root, mocRel)
        val prefix = readPrefix(mocFile, 4)
        if (!prefix.contentEquals(MOC3_MAGIC)) {
            cannot(label, "Moc 文件不是有效的 MOC3 数据：$mocRaw")
        }

        val textures = fileRefs["Textures"] as? JsonArray
            ?: cannot(label, "model3.json 缺少 Textures 列表")
        if (textures.isEmpty()) cannot(label, "model3.json 的 Textures 列表为空")
        textures.forEachIndexed { index, element ->
            val raw = element.asString()
                ?: cannot(label, "model3.json 的 Textures[$index] 不是有效路径")
            resolve(raw, "纹理")
        }

        mapOf(
            "Physics" to "物理配置",
            "Pose" to "姿势配置",
            "UserData" to "用户数据",
            "DisplayInfo" to "显示配置"
        ).forEach { (key, what) ->
            fileRefs.string(key)?.let { resolve(it, what) }
        }

        (fileRefs["Motions"] as? JsonObject)?.forEach { (group, value) ->
            val items = value as? JsonArray
                ?: cannot(label, "model3.json 的动作组 $group 不是数组")
            items.forEach { item ->
                val obj = item as? JsonObject
                    ?: cannot(label, "model3.json 的动作组 $group 含无效条目")
                val file = obj.string("File")
                    ?: cannot(label, "model3.json 的动作组 $group 缺少 File")
                resolve(file, "动作 $group")
                obj.string("Sound")?.let { resolve(it, "动作音频 $group") }
            }
        }

        (fileRefs["Expressions"] as? JsonArray)?.forEachIndexed { index, item ->
            val obj = item as? JsonObject
                ?: cannot(label, "model3.json 的 Expressions[$index] 无效")
            val file = obj.string("File")
                ?: cannot(label, "model3.json 的 Expressions[$index] 缺少 File")
            resolve(file, "表情")
        }
        return refs
    }

    private fun validateSpineDir(
        root: File,
        idHint: String,
        primaryHint: String?,
        versionHint: String?,
        label: String
    ): SpineDirInfo {
        val skeletonFiles = root.listFiles { f ->
            f.isFile && !f.name.startsWith(".") && f.name.endsWith(".skel", ignoreCase = true)
        }?.sortedWith(compareBy({ it.name.lowercase(Locale.ROOT) }, { it.name })).orEmpty()
        if (skeletonFiles.isEmpty()) cannot(label, "未找到 .skel 骨骼文件")

        val sources = sourceFilesUnder(root, setOf(AssetFiles.SPINE_META), label)
        val included = sources.map { it.relativePath }.toSet()
        val pages = LinkedHashSet<String>()
        var primaryVersion: String? = null

        for (skel in skeletonFiles) {
            val base = skel.nameWithoutExtension
            val atlas = findAtlas(root, base)
                ?: cannot(label, "骨骼 $base 找不到对应的 .atlas 图集")
            val atlasText = runCatching { atlas.readText(Charsets.UTF_8) }.getOrElse {
                cannot(label, "无法读取图集 ${atlas.name}")
            }
            val atlasPages = SpineAtlasParser.pages(atlasText)
            if (atlasPages.isEmpty()) cannot(label, "图集 ${atlas.name} 没有可识别的页声明")

            // 头部校验只需文件前缀：4.x 是 8 字节 hash + 版本串，3.8 是长度前缀字符串；
            // 4KB 足够覆盖三种布局，也避免把几 MB 的骨骼整块读入内存。
            val bytes = readPrefix(skel, 4096)
            if (bytes.isEmpty()) cannot(label, "无法读取骨骼 ${skel.name}")
            val header = SpineBinaryHeader.read(bytes)
                ?: cannot(label, "骨骼 ${skel.name} 头部无法识别或文件已损坏")
            if (header.format == SpineBinaryHeader.Format.JSON) {
                cannot(label, "骨骼 ${skel.name} 实际为 JSON 文本，扩展名与格式不匹配")
            }

            atlasPages.forEach { page ->
                val raw = page.name.replace('\\', '/').trim()
                if (raw.isEmpty() || raw.startsWith("/") || DRIVE_PREFIX.containsMatchIn(raw)) {
                    cannot(label, "图集 ${atlas.name} 的页路径非法：${page.name}")
                }
                val target = runCatching { File(atlas.parentFile ?: root, raw).canonicalFile }
                    .getOrElse { cannot(label, "图集页路径无法解析：${page.name}") }
                if (!insideRoot(root, target)) {
                    cannot(label, "图集页路径越界：${page.name}")
                }
                if (!target.isFile) cannot(label, "Spine 图集页缺失：${page.name}")
                val rel = relativeInRoot(root, target)
                    ?: cannot(label, "Spine 图集页不在资源目录内：${page.name}")
                if (rel.split('/').any { it.startsWith(".") }) {
                    cannot(label, "Spine 图集页指向内部或隐藏文件：${page.name}")
                }
                if (rel !in included) {
                    cannot(label, "Spine 图集页未包含在导出文件集中：${page.name}")
                }
                pages += rel
            }
            if (primaryVersion == null) {
                primaryVersion = header.version ?: SpineBinaryHeader.readVersion(bytes)
            }
        }

        val skeletons = skeletonFiles.map { it.nameWithoutExtension }
        val primary = pickPrimarySkeleton(idHint, skeletons, primaryHint)
        val version = SpineBinaryHeader.readVersion(File(root, "$primary.skel")) ?: versionHint ?: primaryVersion
        return SpineDirInfo(
            id = root.name,
            skeletons = skeletons,
            primary = primary,
            version = version,
            pages = pages.toList(),
            sources = sources
        )
    }

    private fun findAtlas(root: File, skeletonBase: String): File? {
        val atlases = root.listFiles { f ->
            f.isFile && f.name.endsWith(".atlas", ignoreCase = true)
        }?.sortedBy { it.name.lowercase(Locale.ROOT) }.orEmpty()
        return atlases.firstOrNull { it.name.equals("$skeletonBase.atlas", ignoreCase = true) }
            ?: atlases.firstOrNull { it.name.equals("${root.name}.atlas", ignoreCase = true) }
            ?: atlases.singleOrNull()
    }

    private fun pickPrimarySkeleton(idHint: String, skeletons: List<String>, hint: String?): String {
        hint?.let { wanted ->
            skeletons.firstOrNull { it.equals(wanted, ignoreCase = true) }?.let { return it }
        }
        skeletons.firstOrNull { it.equals(idHint, ignoreCase = true) }?.let { return it }
        val variantBase = GameAssetNaming.variantOf(idHint)?.first
        if (variantBase != null) {
            skeletons.firstOrNull { it.equals(variantBase, ignoreCase = true) }?.let { return it }
        }
        return skeletons.minByOrNull { it.length } ?: skeletons.first()
    }

    private fun spineFormat(infos: List<SpineDirInfo>): String {
        val versions = infos.mapNotNull { it.version }.filter { it.isNotBlank() }.distinct()
        val versionText = if (versions.isEmpty()) {
            "binary"
        } else {
            versions.joinToString(" / ")
        }
        val layers = if (infos.size > 1) ", ${infos.size} layers" else ""
        return "Spine $versionText (.skel + .atlas + PNG pages$layers)"
    }

    // ------------------------------------------------------------------ 文件清单与通用工具

    private fun sourceFilesUnder(
        root: File,
        excludedRootNames: Set<String>,
        label: String
    ): List<SourceFile> {
        val out = ArrayList<SourceFile>()
        val stack = ArrayDeque<Pair<File, Int>>()
        stack.addLast(root to 0)
        while (stack.isNotEmpty()) {
            val (dir, depth) = stack.removeLast()
            val children = dir.listFiles()
                ?: cannot(label, "无法读取目录：${relativeInRoot(root, dir) ?: dir.name}")
            // 压栈反序保证最终顺序稳定（按名称排序）。
            children.sortedByDescending { it.name }.forEach { child ->
                if (child.name.startsWith(".")) return@forEach
                if (depth == 0 && child.name in excludedRootNames) return@forEach
                if (child.isDirectory) {
                    stack.addLast(child to depth + 1)
                } else if (child.isFile) {
                    val canonical = runCatching { child.canonicalFile }.getOrElse {
                        cannot(label, "无法解析文件路径：${child.name}")
                    }
                    if (!insideRoot(root, canonical)) {
                        cannot(label, "符号链接指向资源目录之外：${child.name}")
                    }
                    val rel = relativeInRoot(root, canonical)
                        ?: cannot(label, "文件不在资源目录内：${child.name}")
                    out += SourceFile(rel, canonical, canonical.length())
                }
            }
        }
        return out.sortedWith(compareBy({ it.relativePath.lowercase(Locale.ROOT) }, { it.relativePath }))
    }

    private fun canonicalDir(dir: File, label: String): File {
        val canonical = runCatching { dir.canonicalFile }.getOrElse {
            cannot(label, "资源目录无法访问：${dir.name}")
        }
        if (!canonical.isDirectory) cannot(label, "资源目录不存在或已被删除")
        return canonical
    }

    private fun insideRoot(root: File, file: File): Boolean {
        val rootPath = root.canonicalPath
        val filePath = file.canonicalPath
        return filePath == rootPath || filePath.startsWith(rootPath + File.separator)
    }

    private fun relativeInRoot(root: File, file: File): String? {
        val rootPath = root.canonicalPath
        val filePath = file.canonicalPath
        if (!filePath.startsWith(rootPath + File.separator)) return null
        return filePath.substring(rootPath.length + 1).replace('\\', '/')
    }

    private fun findModel3(root: File): File? {
        val queue = ArrayDeque<Pair<File, Int>>()
        queue.addLast(root to 0)
        var fallback: File? = null
        while (queue.isNotEmpty()) {
            val (dir, depth) = queue.removeFirst()
            val children = dir.listFiles()?.sortedBy { it.name } ?: continue
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isFile && child.name.endsWith(MODEL3_SUFFIX, ignoreCase = true)) {
                    val canonical = runCatching { child.canonicalFile }.getOrNull() ?: continue
                    if (!insideRoot(root, canonical)) continue
                    val modelBase = child.name.dropLast(MODEL3_SUFFIX.length)
                    if (modelBase.equals(root.name, ignoreCase = true)) return canonical
                    if (fallback == null) fallback = canonical
                }
            }
            if (depth < LIVE2D_MAX_SCAN_DEPTH) {
                children.filter { it.isDirectory && !it.name.startsWith(".") }.forEach {
                    queue.addLast(it to depth + 1)
                }
            }
        }
        return fallback
    }

    private data class ImageKind(val extension: String, val label: String)

    private fun detectImage(file: File): ImageKind? {
        val head = readPrefix(file, 12)
        if (head.size >= 8 &&
            head[0] == 0x89.toByte() && head[1] == 'P'.code.toByte() &&
            head[2] == 'N'.code.toByte() && head[3] == 'G'.code.toByte() &&
            head[4] == 0x0D.toByte() && head[5] == 0x0A.toByte() &&
            head[6] == 0x1A.toByte() && head[7] == 0x0A.toByte()
        ) {
            val tail = readSuffix(file, 12)
            if (tail.size < 12 || String(tail, 4, 4, Charsets.US_ASCII) != "IEND") return null
            return ImageKind("png", "PNG")
        }
        if (head.size >= 3 &&
            head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() && head[2] == 0xFF.toByte()
        ) {
            val tail = readSuffix(file, 2)
            if (tail.size < 2 || tail[0] != 0xFF.toByte() || tail[1] != 0xD9.toByte()) return null
            return ImageKind("jpg", "JPEG")
        }
        if (head.size >= 12 &&
            String(head, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(head, 8, 4, Charsets.US_ASCII) == "WEBP"
        ) {
            val declared = (head[4].toLong() and 0xFF) or
                ((head[5].toLong() and 0xFF) shl 8) or
                ((head[6].toLong() and 0xFF) shl 16) or
                ((head[7].toLong() and 0xFF) shl 24)
            if (declared + 8L > file.length()) return null
            return ImageKind("webp", "WebP")
        }
        return null
    }

    private fun readPrefix(file: File, count: Int): ByteArray = runCatching {
        file.inputStream().use { input ->
            val buffer = ByteArray(count)
            var offset = 0
            while (offset < count) {
                val read = input.read(buffer, offset, count - offset)
                if (read <= 0) break
                offset += read
            }
            if (offset == count) buffer else buffer.copyOf(offset)
        }
    }.getOrDefault(ByteArray(0))

    private fun readSuffix(file: File, count: Int): ByteArray = runCatching {
        val length = file.length()
        if (length < count) return@runCatching ByteArray(0)
        java.io.RandomAccessFile(file, "r").use { raf ->
            val buffer = ByteArray(count)
            raf.seek(length - count)
            raf.readFully(buffer)
            buffer
        }
    }.getOrDefault(ByteArray(0))

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() }

    private fun JsonElement.asString(): String? =
        (this as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() }

    private fun uniqueFolder(typeDir: String, preferredRaw: String, used: MutableSet<String>): String {
        val preferred = safeFileComponent(preferredRaw, "asset")
        var candidate = "$typeDir/$preferred"
        var suffix = 2
        // 按小写去重：ZIP 在 Windows / macOS 等大小写不敏感文件系统解压时，
        // 仅大小写不同的两个目录会互相覆盖，必须提前加序号分开。
        while (!used.add(candidate.lowercase(Locale.ROOT))) {
            candidate = "$typeDir/${preferred}_$suffix"
            suffix++
        }
        return candidate
    }

    private fun uniqueSegment(raw: String, used: MutableSet<String>): String {
        val preferred = safeFileComponent(raw, "layer")
        var candidate = preferred
        var suffix = 2
        while (!used.add(candidate.lowercase(Locale.ROOT))) {
            candidate = "${preferred}_$suffix"
            suffix++
        }
        return candidate
    }

    private fun kindOrder(kind: GameAssetKind): Int =
        GameAssetKind.ordered.indexOf(kind).let { if (it < 0) Int.MAX_VALUE else it }

    private fun typeDir(kind: GameAssetKind): String = when (kind) {
        GameAssetKind.LIVE2D -> "Live2D"
        GameAssetKind.SD_CHAR -> "SD"
        GameAssetKind.DYNAMIC_SKIN -> "DynamicSkin"
        GameAssetKind.PAINTING -> "Painting"
        GameAssetKind.LOADING_BG -> "LoadingBg"
    }

    private fun labelOf(target: GameAssetExportTarget): String {
        val name = target.displayName.ifBlank { target.asset.id }
        return "「$name」(${target.asset.kind.label})"
    }

    private fun cannot(label: String, reason: String): Nothing =
        throw GameAssetExportException("无法导出$label：$reason")

    /** 文件名净化：保证跨 Windows / Android / 云盘都能落盘。 */
    internal fun safeFileComponent(raw: String, fallback: String): String {
        val cleaned = raw.trim().map { ch ->
            when {
                ch == '/' || ch == '\\' || ch == ':' || ch == '*' || ch == '?' ||
                    ch == '"' || ch == '<' || ch == '>' || ch == '|' || ch.code < 0x20 -> '_'
                else -> ch
            }
        }.joinToString("").trim().trim('.').take(72).trim().trim('.')
        return cleaned.ifBlank { fallback }
    }

    private fun archiveNameOf(sortedTargets: List<GameAssetExportTarget>, nowMillis: Long): String {
        if (sortedTargets.size == 1) {
            val target = sortedTargets.single()
            val id = safeFileComponent(target.asset.id, "asset")
            val readable = safeFileComponent(target.displayName, id)
            val base = if (readable == id) id else "${readable}_$id"
            return "$base.zip"
        }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMillis))
        return "BLYY_GameAssets_$stamp.zip"
    }

    private fun buildReadme(
        packages: List<GameExportPackage>,
        selectedCount: Int,
        createdAt: Long
    ): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date(createdAt))
        val kindCounts = packages.groupingBy { it.kind.label }.eachCount()
            .entries.joinToString("、") { "${it.key} ${it.value} 个" }
        val sb = StringBuilder()
        sb.append("BLYY 游戏资源导出包\n")
        sb.append("生成时间：").append(stamp).append('\n')
        sb.append("已选资源：").append(selectedCount).append(" 个；独立资源包：")
            .append(packages.size).append(" 个")
        if (kindCounts.isNotBlank()) sb.append("（").append(kindCounts).append("）")
        sb.append("\n\n")
        sb.append("完整文件清单、格式与入口见 manifest.json。\n\n")
        sb.append("在其他软件中加载：\n")
        sb.append("1. Live2D：解压后打开 Live2D/<id>/ 下与目录同名的 model3.json。\n")
        sb.append("   保留整个目录层级（Moc 文件、textures/、physics3.json、motions/ 等引用文件缺一不可）。\n")
        sb.append("2. Spine（SD 小人 / 动态皮肤）：使用与 manifest.json 中 format 对应版本的 Spine 运行时，\n")
        sb.append("   打开 .skel 时保持 .atlas 与全部页 PNG 在同一目录且文件名不变。\n")
        sb.append("   DynamicSkin 下若某资源含多个图层子目录，按 manifest.json 的 layers 顺序\n")
        sb.append("   （B → M → T）分别加载各层并在同一画布合成；单层资源直接平铺在资源目录中。\n")
        sb.append("3. 静态立绘 / 过场图：Painting、LoadingBg 下的 PNG 是已还原的完整图像，可直接打开。\n\n")
        sb.append("说明：应用内部侧车文件（_blyy_source.json、spine.json、painting.json）与缩略图\n")
        sb.append("未打入包内，它们不参与外部软件加载；资源像素、骨骼、图集与动作均保持原始字节。\n")
        return sb.toString()
    }
}
