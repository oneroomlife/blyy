package com.azurlane.blyy.util.gameimport

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.azurlane.blyy.util.MediaDownloader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 游戏资源导出。
 *
 * 提供两条互补路径：
 * 1. [export]：图片型资源的「保存原图」快捷路径，直接写 PNG 到 `Downloads/BLYY/`；
 * 2. [exportPackages]：解包导出，把任意选中资源打成可独立加载的 ZIP：
 *    - Live2D：`model3.json + moc3 + textures + physics + motions`
 *    - Spine：`.skel + .atlas + 全部页 PNG`（动态皮肤 B/M/T 分包整组带齐）
 *    - 静态立绘 / 过场图：还原后的完整 PNG
 *    包内附 `manifest.json` 与 `README.txt`，统一落在 `Downloads/BLYY/GameExport/`。
 *
 * 图片快捷路径的落盘约定：
 * ```
 * Downloads/BLYY/Painting/<显示名>_<资源id>.png     静态立绘
 * Downloads/BLYY/LoadingBg/<显示名>_<资源id>.png    过场图
 * ```
 */
@Singleton
class GameAssetExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    data class PackageExportResult(
        val archiveName: String,
        val relativePath: String,
        val archiveBytes: Long,
        val selectedCount: Int,
        val packageCount: Int,
        val fileCount: Int
    )

    companion object {
        /** 导出某类资源的子目录（相对 `Downloads/`） */
        fun subPathOf(kind: GameAssetKind): String = when (kind) {
            GameAssetKind.PAINTING -> "${MediaDownloader.ROOT_DIR}/Painting"
            GameAssetKind.LOADING_BG -> "${MediaDownloader.ROOT_DIR}/LoadingBg"
            else -> "${MediaDownloader.ROOT_DIR}/GameAssets"
        }

        /** 文件名：`<显示名>_<id>.png`（显示名缺失时退回 id） */
        fun fileNameOf(asset: GameAssetInfo, displayName: String?): String {
            val id = MediaDownloader.sanitizeFileName(asset.id, "asset")
            val readable = MediaDownloader.sanitizeFileName(displayName.orEmpty(), id)
            val base = if (readable == id) id else "${readable}_$id"
            return "$base.png"
        }

        /** 该资源能否导出成图片（Spine/Live2D 不是单张图，走各自的分享路径） */
        fun canExport(asset: GameAssetInfo): Boolean = asset.isImage && asset.previewFile?.isFile == true

        /** 完整资源包 ZIP 的下载子目录（相对 `Downloads/`） */
        const val EXPORT_SUB_PATH = "${MediaDownloader.ROOT_DIR}/GameExport"

        private const val ZIP_MIME = "application/zip"
    }

    /**
     * 把资源图片写到 Downloads。
     *
     * @param displayName 查看器展示的名字（中文舰名 + 皮肤），用于可读文件名
     */
    suspend fun export(
        asset: GameAssetInfo,
        displayName: String?
    ): MediaDownloader.Result = withContext(Dispatchers.IO) {
        val image: File? = asset.previewFile
        if (image == null || !image.isFile) {
            return@withContext MediaDownloader.Result.Failure("图片文件缺失，无法导出")
        }
        val bytes = runCatching { image.readBytes() }.getOrElse { error ->
            return@withContext MediaDownloader.Result.Failure(error.message ?: "读取图片失败")
        }
        MediaDownloader.saveBytes(
            context = context,
            bytes = bytes,
            fileName = fileNameOf(asset, displayName),
            subPath = subPathOf(asset.kind)
        )
    }

    /**
     * 解包导出：先完整校验全部选中资源，再流式写入 `Downloads/BLYY/GameExport/`。
     *
     * 与 [export] 不同，这里不会把整包读进内存；大模型/多选时也按 64KB 缓冲写入并通过
     * [onProgress] 报告真实字节进度。任何校验或写入失败都会删除半成品，不向下载目录留下坏包。
     *
     * @throws GameAssetExportException 选中资源不完整、格式损坏或引用缺失
     * @throws IOException 下载目录/MediaStore 写入失败
     */
    suspend fun exportPackages(
        targets: List<GameAssetExportTarget>,
        nowMillis: Long = System.currentTimeMillis(),
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): PackageExportResult = withContext(Dispatchers.IO) {
        val plan = GameAssetPackager.plan(targets, nowMillis)
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishToMediaStore(plan, onProgress)
        } else {
            publishToPublicDownloads(plan, onProgress)
        }
        PackageExportResult(
            archiveName = result.first,
            relativePath = EXPORT_SUB_PATH,
            archiveBytes = result.second,
            selectedCount = plan.selectedCount,
            packageCount = plan.packages.size,
            fileCount = plan.fileCount
        )
    }

    // ------------------------------------------------------------------ 下载落盘

    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun publishToMediaStore(
        plan: GameExportPlan,
        onProgress: (Float, String) -> Unit
    ): Pair<String, Long> {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, plan.archiveName)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/$EXPORT_SUB_PATH"
            )
            put(MediaStore.MediaColumns.MIME_TYPE, ZIP_MIME)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法在下载目录创建导出文件")
        var completed = false
        try {
            val stream = resolver.openOutputStream(uri)
                ?: throw IOException("无法打开下载文件写入流")
            stream.buffered().use { output ->
                GameAssetPackager.writeZip(plan, output, onProgress)
            }
            val publish = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            val updated = resolver.update(uri, publish, null, null)
            if (updated <= 0) throw IOException("无法完成导出文件发布")
            completed = true
            val actualName = queryString(uri, MediaStore.MediaColumns.DISPLAY_NAME) ?: plan.archiveName
            val size = queryLong(uri, MediaStore.MediaColumns.SIZE) ?: plan.totalBytes
            return actualName to size
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw if (e is IOException) e else IOException(e.message ?: "写入导出包失败", e)
        } finally {
            if (!completed) runCatching { resolver.delete(uri, null, null) }
        }
    }

    private fun queryString(uri: android.net.Uri, column: String): String? =
        runCatching {
            context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()

    private fun queryLong(uri: android.net.Uri, column: String): Long? =
        runCatching {
            context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
            }
        }.getOrNull()

    @Suppress("DEPRECATION")
    private suspend fun publishToPublicDownloads(
        plan: GameExportPlan,
        onProgress: (Float, String) -> Unit
    ): Pair<String, Long> {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            EXPORT_SUB_PATH
        )
        if (!dir.exists() && !dir.mkdirs()) throw IOException("无法创建下载目录")
        val target = uniqueFile(dir, plan.archiveName)
        val partial = File(dir, ".${target.name}.part")
        runCatching { if (partial.exists()) partial.delete() }
        var completed = false
        try {
            partial.outputStream().buffered().use { output ->
                GameAssetPackager.writeZip(plan, output, onProgress)
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            if (!target.isFile) throw IOException("导出文件写入后不存在")
            completed = true
            return target.name to target.length()
        } finally {
            if (!completed) {
                runCatching { partial.delete() }
                // target 由 uniqueFile 保证开始时不存在；失败时一并清掉可能写了一半的目标文件。
                runCatching { if (target.exists()) target.delete() }
            }
        }
    }

    private fun uniqueFile(dir: File, requested: String): File {
        val direct = File(dir, requested)
        if (!direct.exists()) return direct
        val dot = requested.lastIndexOf('.')
        val base = if (dot > 0) requested.substring(0, dot) else requested
        val ext = if (dot > 0) requested.substring(dot) else ""
        var seq = 1
        while (true) {
            val candidate = File(dir, "$base ($seq)$ext")
            if (!candidate.exists()) return candidate
            seq++
        }
    }
}
