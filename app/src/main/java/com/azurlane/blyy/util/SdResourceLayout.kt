package com.azurlane.blyy.util

import java.io.File

/**
 * 一个 SD 皮肤在磁盘上的实际入口。
 *
 * `dir` / `assetName` 必须成对使用：新版资源包经常只有 `skin2/` 而没有
 * `default/`，此时把资源根目录或目录名当成入口会去找不存在的 `nuomandi.skel`。
 */
internal data class ScannedSdSkin(
    val name: String,
    val dir: File,
    val assetName: String,
    val type: SDResourceType
)

internal data class ScannedSdResource(
    val resourceDir: File,
    val skins: List<ScannedSdSkin>,
    val primary: ScannedSdSkin,
    val previewPath: String?
)

/**
 * SD 目录布局的唯一扫描口径。
 *
 * 支持两种历史布局：
 * - 分目录：`<资源>/<皮肤目录>/<任意主名>.skel + .atlas + .png`
 * - 平铺：`<资源>/<资源名>.skel`、`<资源名>_g.skel`、`<资源名>_2.skel` …
 *
 * 新版资源不一定有 `default/`（例如只有 `skin2/` 的 4.x 资源），所以“默认皮肤”
 * 定义为：存在名为 default 的目录/骨骼时优先用它，否则使用按名称排序的第一个
 * 可用皮肤。`primary.dir` 永远是真正含骨骼的目录，不能想当然用资源根目录。
 */
internal object SdResourceLayoutScanner {

    fun scan(resourceDir: File, resourceName: String = resourceDir.name): ScannedSdResource? {
        if (!resourceDir.isDirectory) return null
        val children = resourceDir.listFiles()?.toList().orEmpty()
        val childDirs = children.filter { it.isDirectory }
        val dirsWithSkel = childDirs.filter { child ->
            child.listFiles()?.any { it.isFile && isSkelFile(it.name) } == true
        }
        // 带骨骼的子目录优先。资源根目录若已有平铺 .skel，就不让无关的图片
        // 子目录（缩略图、textures 等）反客为主成为“皮肤”；仅当没有可分目录的
        // Spine 皮肤时，才把含图片的子目录当作静态皮肤。
        val rootHasFlatSkel = children.any { it.isFile && isSkelFile(it.name) }
        val skinDirs = (if (dirsWithSkel.isNotEmpty()) {
            dirsWithSkel
        } else if (rootHasFlatSkel) {
            emptyList()
        } else {
            childDirs.filter { child ->
                child.listFiles()?.any { it.isFile && isImageFile(it.name) } == true
            }
        }).sortedBy { it.name.lowercase() }

        val skins = if (skinDirs.isNotEmpty()) {
            skinDirs.mapNotNull { skinDir -> scanSkinDir(skinDir) }
        } else {
            scanFlat(resourceDir, children, resourceName)
        }
        if (skins.isEmpty()) return null

        val sorted = skins.sortedBy { it.name.lowercase() }
        val primary = sorted.firstOrNull { it.name.equals("default", ignoreCase = true) } ?: sorted.first()
        return ScannedSdResource(
            resourceDir = resourceDir,
            skins = sorted,
            primary = primary,
            previewPath = findPreview(sorted, primary)
        )
    }

    private fun scanSkinDir(skinDir: File): ScannedSdSkin? {
        val files = skinDir.listFiles().orEmpty().filter { it.isFile }
        val skel = files.filter { isSkelFile(it.name) }
            .sortedBy { it.nameWithoutExtension.lowercase() }
            .firstOrNull()
        if (skel != null) {
            return ScannedSdSkin(
                name = skinDir.name,
                dir = skinDir,
                assetName = skel.nameWithoutExtension,
                type = SDResourceType.SPINE
            )
        }
        val image = files.filter { isImageFile(it.name) }
            .sortedBy { it.name.lowercase() }
            .firstOrNull() ?: return null
        return ScannedSdSkin(
            name = skinDir.name,
            dir = skinDir,
            assetName = image.nameWithoutExtension,
            type = SDResourceType.STATIC_IMAGE
        )
    }

    private fun scanFlat(
        resourceDir: File,
        files: List<File>,
        resourceName: String
    ): List<ScannedSdSkin> {
        val regular = files.filter { it.isFile }
        val skels = regular.filter { isSkelFile(it.name) }
            .sortedWith(compareBy<File> {
                skinNameForAsset(resourceName, it.nameWithoutExtension) != "default"
            }.thenBy { it.name.lowercase() })
        if (skels.isNotEmpty()) {
            return skels.map { skel ->
                val asset = skel.nameWithoutExtension
                ScannedSdSkin(
                    name = skinNameForAsset(resourceName, asset),
                    dir = resourceDir,
                    assetName = asset,
                    type = SDResourceType.SPINE
                )
            }.distinctBy { it.name }
        }
        val image = regular.filter { isImageFile(it.name) }
            .sortedBy { it.name.lowercase() }
            .firstOrNull() ?: return emptyList()
        return listOf(
            ScannedSdSkin(
                name = "default",
                dir = resourceDir,
                assetName = image.nameWithoutExtension,
                type = SDResourceType.STATIC_IMAGE
            )
        )
    }

    /** 平铺资源的文件名后缀 → 皮肤名，如 `nuomandi_2` → `skin2`、`boge_g` → `gai`。 */
    fun skinNameForAsset(resourceName: String, assetName: String): String {
        val suffix = if (assetName.startsWith(resourceName, ignoreCase = true)) {
            assetName.substring(resourceName.length).removePrefix("_")
        } else {
            ""
        }
        return if (suffix.isEmpty()) "default" else classifySkinSuffix(suffix)
    }

    fun classifySkinSuffix(suffix: String): String {
        val s = suffix.lowercase()
        return when (s) {
            "g" -> "gai"
            "h" -> "huan"
            "hx" -> "huangxiang"
            "doa" -> "doa"
            "y" -> "teyao"
            "r" -> "mirror"
            "l" -> "left"
            else -> if (s.isNotEmpty() && s.all { it.isDigit() }) "skin$s" else s.ifEmpty { "default" }
        }
    }

    private fun findPreview(skins: List<ScannedSdSkin>, primary: ScannedSdSkin): String? {
        if (primary.type == SDResourceType.STATIC_IMAGE) {
            return primary.dir.listFiles().orEmpty()
                .filter { it.isFile && isImageFile(it.name) && it.nameWithoutExtension == primary.assetName }
                .minByOrNull { it.name.lowercase() }?.absolutePath
                ?: primary.dir.listFiles().orEmpty()
                .filter { it.isFile && isImageFile(it.name) }
                .minByOrNull { it.name.lowercase() }?.absolutePath
        }
        // 优先主皮肤自己的同名页/图集页；没有时再退到任意皮肤的第一张图，
        // 让只有 skin2/skin3 的旧包也仍有可见缩略图。
        val ownImages = skins
            .firstOrNull { it === primary }
            ?.let { primarySkinImages(it) }
            .orEmpty()
        val preferred = ownImages.firstOrNull { it.nameWithoutExtension.equals(primary.assetName, true) }
            ?: ownImages.firstOrNull()
        if (preferred != null) return preferred.absolutePath
        for (skin in skins) {
            primarySkinImages(skin).firstOrNull()?.let { return it.absolutePath }
        }
        return null
    }

    private fun primarySkinImages(skin: ScannedSdSkin): List<File> {
        if (skin.type != SDResourceType.SPINE) return emptyList()
        return skin.dir.listFiles().orEmpty()
            .filter { it.isFile && isImageFile(it.name) }
            .sortedWith(compareBy<File> { !it.nameWithoutExtension.equals(skin.assetName, true) }
                .thenByDescending { it.length() })
    }
}
