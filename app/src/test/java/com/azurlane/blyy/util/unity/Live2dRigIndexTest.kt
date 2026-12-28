package com.azurlane.blyy.util.unity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 参数/部件目标解析、旧参数名别名与触摸区网格识别测试 */
class Live2dRigIndexTest {

    private fun index(
        params: Set<String> = emptySet(),
        nodes: Set<String> = emptySet(),
        paramHashes: Map<Long, String> = emptyMap(),
        partHashes: Map<Long, String> = emptyMap()
    ) = Live2dRigIndex(paramHashes, partHashes, params, nodes)

    @Test
    fun `旧版大写参数名也能识别眨眼与口型`() {
        val idx = index(
            params = setOf(
                "PARAM_EYE_L_OPEN", "PARAM_EYE_R_OPEN", "PARAM_MOUTH_OPEN_Y",
                "ParamAngleX", "PARAM_BREATH", "PARAM_ANGLE_Z"
            )
        )
        assertEquals(listOf("PARAM_EYE_L_OPEN", "PARAM_EYE_R_OPEN"), idx.eyeBlinkIds())
        assertEquals(listOf("PARAM_MOUTH_OPEN_Y"), idx.lipSyncIds())
    }

    @Test
    fun `标准参数名优先于旧命名，缺失时口型退化为 MouthOpen`() {
        val idx = index(
            params = setOf("ParamEyeLOpen", "PARAM_EYE_L_OPEN", "ParamEyeROpen", "ParamMouthOpen")
        )
        assertEquals(listOf("ParamEyeLOpen", "ParamEyeROpen"), idx.eyeBlinkIds())
        assertEquals(listOf("ParamMouthOpen"), idx.lipSyncIds())
    }

    @Test
    fun `完全没有眨眼或口型参数时返回空`() {
        val idx = index(params = setOf("ParamAngleX", "PARAM_Mouth", "PARAM_FXmouth"))
        assertTrue(idx.eyeBlinkIds().isEmpty())
        assertTrue(idx.lipSyncIds().isEmpty())
    }

    @Test
    fun `值属性解析为参数、透明度属性解析为部件，互不串表`() {
        val idx = index(
            paramHashes = mapOf(11L to "ParamAngleX"),
            partHashes = mapOf(22L to "PartArmL1")
        )
        val paramBinding = AnimationClipDecoder.Binding(11L, Live2dRigIndex.ATTRIBUTE_VALUE, 114)
        val partBinding = AnimationClipDecoder.Binding(22L, Live2dRigIndex.ATTRIBUTE_OPACITY, 114)
        assertEquals("ParamAngleX", idx.resolve(paramBinding)?.id)
        assertEquals(Live2dRigIndex.TargetKind.PARAMETER, idx.resolve(paramBinding)?.kind)
        assertEquals("Parameter", idx.resolve(paramBinding)?.jsonTarget)
        assertEquals("PartArmL1", idx.resolve(partBinding)?.id)
        assertEquals(Live2dRigIndex.TargetKind.PART_OPACITY, idx.resolve(partBinding)?.kind)
        assertEquals("PartOpacity", idx.resolve(partBinding)?.jsonTarget)
        // PartOpacity 不能被当作参数曲线
        assertNull(idx.paramOf(partBinding))
        assertEquals("PartArmL1", idx.partOf(partBinding))
        // 属性为 Opacity 但只有参数表命中时也不能误判为参数
        val opaqueParamHash = AnimationClipDecoder.Binding(11L, Live2dRigIndex.ATTRIBUTE_OPACITY, 114)
        assertNull(idx.resolve(opaqueParamHash))
    }

    @Test
    fun `触摸区识别只认 Head Body Special，不把 TouchIdle 和 TouchDrag 当触摸区`() {
        val idx = index(
            nodes = setOf(
                "TouchHead", "TouchBody", "TouchSpecial",
                "TouchIdle1", "TouchIdle52", "TouchDrag1", "TouchDrag19",
                "ArtMesh1", "ParamAngleX"
            )
        )
        assertEquals(
            listOf("TouchHead" to "Head", "TouchBody" to "Body", "TouchSpecial" to "Special"),
            idx.hitAreaIds()
        )
    }

    @Test
    fun `官方模型 HitArea 命名也能识别，且 Touch 优先于 HitArea`() {
        val idx = index(nodes = setOf("HitAreaHead", "HitAreaBody", "TouchBody", "HitAreaSpecial"))
        val hit = idx.hitAreaIds()
        assertEquals(listOf("HitAreaHead" to "Head", "TouchBody" to "Body", "HitAreaSpecial" to "Special"), hit)
    }

    @Test
    fun `没有可识别节点时触摸区为空`() {
        assertTrue(index(nodes = setOf("TouchIdle1", "ArtMesh2")).hitAreaIds().isEmpty())
    }
}
