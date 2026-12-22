package com.example.liquidkeyboard

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
object LiquidGlassShader {

    // Шейдер "Алмаз": усиленное преломление и дисперсия
    private const val DIAMOND_SHADER = """
        uniform shader backdrop;
        uniform float2 size;
        uniform float refractionStrength; // Для "Алмаза" ~0.15
        uniform float dispersionStrength; // Для "Алмаза" ~0.05

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / size;
            float2 center = uv - 0.5;
            float dist = length(center);
            float edge = smoothstep(0.8, 0.2, dist); // Градиент для эффекта линзы

            // Преломление (SDF-подобное)
            float2 refracted = uv + center * edge * refractionStrength;

            // Дисперсия (разделение каналов)
            float2 dispR = refracted + center * edge * dispersionStrength;
            float2 dispG = refracted;
            float2 dispB = refracted - center * edge * dispersionStrength;

            half4 colorR = backdrop.eval(dispR * size);
            half4 colorG = backdrop.eval(dispG * size);
            half4 colorB = backdrop.eval(dispB * size);

            // Смешиваем каналы с дисперсией
            half4 result = half4(colorR.r, colorG.g, colorB.b, 1.0);

            // Добавляем блик (спекуляр)
            float highlight = pow(1.0 - dist, 4.0) * 0.5;
            result.rgb += highlight;

            return result;
        }
    """

    fun createDiamondEffect(width: Int, height: Int): RenderEffect {
        val shader = RuntimeShader(DIAMOND_SHADER).apply {
            setFloatUniform("size", width.toFloat(), height.toFloat())
            setFloatUniform("refractionStrength", 0.15f) // "Алмаз" — сильное преломление
            setFloatUniform("dispersionStrength", 0.05f) // "Алмаз" — сильная дисперсия
        }
        return RenderEffect.createShaderEffect(shader)
    }
}