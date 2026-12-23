package com.azurlane.blyy.util.gameimport

import java.io.File

/**
 * 资源列表 → 查看器的进程内“交接台”。
 *
 * 打开资源时列表已经持有完整的 [GameAssetInfo]。原查看器却重新按目录扫描元信息、
 * 统计体积后才开始渲染，造成导航后一段只有转圈的空窗。这里把刚刚展示的只读快照
 * 直接交给查看器（同步、零 IO），查看器可立刻画出标题与背景，再按需后台校准。
 *
 * 只保留最近少量资源，避免持有过时的大列表；动态皮肤的同伴图层目录也一并缓存，
 * 第二次打开（或预取完成后）无需再扫父目录。
 */
object GameAssetViewerHandoff {
    private const val MAX_ENTRIES = 12
    private const val MAX_AGE_MS = 8_000L

    data class Entry(
        val asset: GameAssetInfo,
        /** null = 尚未解析；空列表/单目录 = 已解析且无同伴层 */
        val layerDirs: List<File>? = null,
        val stampedAtMs: Long = System.currentTimeMillis()
    )

    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > MAX_ENTRIES
    }

    private fun key(kind: GameAssetKind, id: String): String = "${kind.key}/$id"

    /** 列表点击时登记当前快照；同一目录重复登记时保留已缓存的图层目录。 */
    @Synchronized
    fun put(asset: GameAssetInfo) {
        val k = key(asset.kind, asset.id)
        val previous = entries[k]
        val layers = previous?.layerDirs?.takeIf { previous.asset.dir == asset.dir }
        entries[k] = Entry(asset = asset, layerDirs = layers, stampedAtMs = System.currentTimeMillis())
    }

    /** 后台解析/预取完成后写入同伴图层目录。 */
    @Synchronized
    fun putLayers(kind: GameAssetKind, id: String, layerDirs: List<File>) {
        val k = key(kind, id)
        val entry = entries[k] ?: return
        entries[k] = entry.copy(layerDirs = layerDirs.toList())
    }

    /** 查看器校准完元信息后回写，顺带刷新时间戳，供短时间内再次进入复用。 */
    @Synchronized
    fun putResolved(asset: GameAssetInfo, layerDirs: List<File>? = null) {
        entries[key(asset.kind, asset.id)] = Entry(
            asset = asset,
            layerDirs = layerDirs,
            stampedAtMs = System.currentTimeMillis()
        )
    }

    /** 返回副本，调用方无法修改缓存内部状态。 */
    @Synchronized
    fun get(kind: GameAssetKind, id: String): Entry? {
        val entry = entries[key(kind, id)] ?: return null
        return entry.copy(layerDirs = entry.layerDirs?.toList())
    }

    /** 刚点击进入的快照足够新时可直接使用，避免重复扫目录；过旧时后台校准。 */
    fun isFresh(
        entry: Entry,
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = MAX_AGE_MS
    ): Boolean = nowMs - entry.stampedAtMs in 0..maxAgeMs

    /** 测试/切换账号等场景清空，不影响磁盘文件。 */
    @Synchronized
    fun clear() {
        entries.clear()
    }
}
