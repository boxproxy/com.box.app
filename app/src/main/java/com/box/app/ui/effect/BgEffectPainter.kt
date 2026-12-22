package com.box.app.ui.effect

import androidx.compose.ui.graphics.Brush
import top.yukonga.miuix.kmp.shader.RuntimeShader
import top.yukonga.miuix.kmp.shader.asBrush
import kotlin.math.cos
import kotlin.math.sin

internal class BgEffectPainter {

    private var disabled = false

    private val runtimeShader: RuntimeShader? by lazy {
        runCatching {
            RuntimeShader(OS3_BG_FRAG).also { initStaticUniforms(it) }
        }.getOrElse {
            disabled = true
            null
        }
    }

    private val resolution = FloatArray(2)
    private val bound = FloatArray(4)
    private val colorsBuffer = FloatArray(16)
    private val pointsAnimBuffer = FloatArray(8)

    private var animTime = Float.NaN
    private var isDarkCached: Boolean? = null
    private var deviceTypeCached: DeviceType? = null
    private var presetApplied = false
    private var cachedLogoHeight = Float.NaN
    private var cachedTotalHeight = Float.NaN
    private var cachedTotalWidth = Float.NaN
    private var cachedColorStage = Float.NaN
    private var cachedColorsPreset: BgEffectConfig.Config? = null
    private var cachedPointsAnimTime = Float.NaN
    private var cachedPointsAnimPreset: BgEffectConfig.Config? = null

    private fun initStaticUniforms(shader: RuntimeShader) {
        shader.setFloatUniform("uTranslateY", 0f)
        shader.setFloatUniform("uNoiseScale", 1.5f)
        shader.setFloatUniform("uPointRadiusMulti", 1f)
        shader.setFloatUniform("uAlphaMulti", 1f)
    }

    fun brushOrNull(): Brush? {
        if (disabled) return null
        return runCatching { runtimeShader?.asBrush() }.getOrElse {
            disabled = true
            null
        }
    }

    fun updateResolution(width: Float, height: Float) {
        if (disabled) return
        if (resolution[0] == width && resolution[1] == height) return
        resolution[0] = width
        resolution[1] = height
        setFloatUniform("uResolution", resolution)
    }

    fun updateAnimTime(time: Float) {
        if (disabled) return
        if (animTime == time) return
        animTime = time
        setFloatUniform("uAnimTime", animTime)
    }

    fun updatePointsAnim(time: Float, preset: BgEffectConfig.Config) {
        if (disabled) return
        if (cachedPointsAnimTime == time && cachedPointsAnimPreset === preset) return
        val offset = preset.pointOffset
        var index = 0
        while (index < 4) {
            val srcX = preset.points[index * 3]
            val srcY = preset.points[index * 3 + 1]
            val animX = srcX + sin(time + srcY) * offset
            val animY = srcY + cos(time + animX) * offset
            pointsAnimBuffer[index * 2] = animX
            pointsAnimBuffer[index * 2 + 1] = animY
            index++
        }
        setFloatUniform("uPointsAnim", pointsAnimBuffer)
        cachedPointsAnimTime = time
        cachedPointsAnimPreset = preset
    }

    fun updateColors(preset: BgEffectConfig.Config, stage: Float) {
        if (disabled) return
        if (cachedColorsPreset === preset && cachedColorStage == stage) return
        val base = stage.toInt()
        val fraction = stage - base
        val start = colorsForCycleIndex(preset, base)
        val end = colorsForCycleIndex(preset, base + 1)
        for (index in 0 until 16) {
            colorsBuffer[index] = start[index] + (end[index] - start[index]) * fraction
        }
        setFloatUniform("uColors", colorsBuffer)
        cachedColorsPreset = preset
        cachedColorStage = stage
    }

    fun updateBoundIfNeeded(logoHeight: Float, totalHeight: Float, totalWidth: Float) {
        if (disabled) return
        if (cachedLogoHeight == logoHeight &&
            cachedTotalHeight == totalHeight &&
            cachedTotalWidth == totalWidth
        ) {
            return
        }
        updateBound(logoHeight, totalHeight, totalWidth)
        setFloatUniform("uBound", bound)
        cachedLogoHeight = logoHeight
        cachedTotalHeight = totalHeight
        cachedTotalWidth = totalWidth
    }

    fun updatePresetIfNeeded(deviceType: DeviceType, isDark: Boolean) {
        if (disabled) return
        if (presetApplied && isDarkCached == isDark && deviceTypeCached == deviceType) return
        val preset = BgEffectConfig.get(deviceType, isDark)
        setFloatUniform("uPoints", preset.points)
        setFloatUniform("uLightOffset", preset.lightOffset)
        setFloatUniform("uSaturateOffset", preset.saturateOffset)
        isDarkCached = isDark
        deviceTypeCached = deviceType
        presetApplied = true
    }

    private fun setFloatUniform(name: String, value: Float) {
        val shader = runtimeShader ?: return
        runCatching {
            shader.setFloatUniform(name, value)
        }.onFailure {
            disabled = true
        }
    }

    private fun setFloatUniform(name: String, value: FloatArray) {
        val shader = runtimeShader ?: return
        runCatching {
            shader.setFloatUniform(name, value)
        }.onFailure {
            disabled = true
        }
    }

    private fun colorsForCycleIndex(preset: BgEffectConfig.Config, index: Int): FloatArray = when (index.mod(4)) {
        1 -> preset.colors1
        3 -> preset.colors3
        else -> preset.colors2
    }

    private fun updateBound(logoHeight: Float, totalHeight: Float, totalWidth: Float) {
        val heightRatio = logoHeight / totalHeight
        if (totalWidth <= totalHeight) {
            bound[0] = 0f
            bound[1] = 1f - heightRatio
            bound[2] = 1f
            bound[3] = heightRatio
        } else {
            val aspectRatio = totalWidth / totalHeight
            val contentCenterY = 1f - heightRatio / 2f
            bound[0] = 0f
            bound[1] = contentCenterY - aspectRatio / 2f
            bound[2] = 1f
            bound[3] = aspectRatio
        }
    }
}
