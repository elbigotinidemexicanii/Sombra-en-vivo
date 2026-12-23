package com.example.engine

import android.opengl.GLES20

/**
 * Authentic PlayStation 1 style OpenGL ES 2.0 shaders:
 * - Vertex snapping (jitter) to low-res screen grid
 * - Warm desk lamp, flickering cyan CRT glow, hallway light, Hija nightlight
 * - Dual player flashlight spotlights (for 1P and 2P Co-op!)
 * - Bruised navy-charcoal exponential distance fog
 * - Subtle 15-bit ordered color quantization (PS1 dithering feel)
 */
object Ps1Shaders {
    const val VERTEX_SHADER = """
        uniform mat4 uMvp;
        uniform mat4 uModel;
        uniform float uJitterScale;

        attribute vec3 aPos;
        attribute vec2 aUv;
        attribute vec3 aNormal;
        attribute vec3 aColor;

        varying vec2 vUv;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;

        void main() {
            vec4 worldPos = uModel * vec4(aPos, 1.0);
            vec4 clip = uMvp * vec4(aPos, 1.0);

            if (uJitterScale > 0.0 && clip.w > 0.05) {
                vec2 grid = vec2(uJitterScale * 1.777, uJitterScale);
                clip.xy = floor(clip.xy / clip.w * grid + 0.5) / grid * clip.w;
            }

            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aUv;
            vColor = aColor;
            gl_Position = clip;
        }
    """

    const val FRAGMENT_SHADER = """
        precision mediump float;

        uniform sampler2D uTex;
        uniform vec3 uCamPos;
        uniform vec3 uAmbient;
        uniform float uEmissive;
        uniform float uAlpha;
        uniform float uPowerOn;
        uniform float uHallLightOn;
        uniform float uDitherOn;
        uniform float uFlicker;
        uniform float uHorrorTint;

        // Static / dynamic room point lights
        uniform vec3 uDeskLampPos;
        uniform vec3 uCrtLightPos;
        uniform vec3 uHallLightPos;
        uniform vec3 uHijaLightPos;

        // Up to 2 player flashlights (for 1P + 2P Local Co-op!)
        uniform vec3 uFlashPos1;
        uniform vec3 uFlashDir1;
        uniform float uFlashOn1;
        uniform float uFlashPower1;

        uniform vec3 uFlashPos2;
        uniform vec3 uFlashDir2;
        uniform float uFlashOn2;
        uniform float uFlashPower2;

        varying vec2 vUv;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;

        float pointLight(vec3 lightPos, float radius, vec3 n) {
            vec3 lVec = lightPos - vWorldPos;
            float dist = length(lVec);
            if (dist > radius) return 0.0;
            float att = clamp(1.0 - dist / radius, 0.0, 1.0);
            att = att * att;
            float diff = max(dot(n, lVec / max(dist, 0.001)), 0.18);
            return att * diff;
        }

        float spotLight(vec3 pos, vec3 dir, float power, vec3 n) {
            vec3 toFrag = vWorldPos - pos;
            float dist = length(toFrag);
            if (dist > 9.5) return 0.0;
            vec3 lDir = toFrag / max(dist, 0.001);
            float cosAng = dot(lDir, normalize(dir));
            float cone = smoothstep(0.76, 0.94, cosAng);
            float att = clamp(1.0 - dist / 9.5, 0.0, 1.0);
            att = att * att;
            float diff = max(dot(n, -lDir), 0.25);
            return cone * att * diff * power;
        }

        void main() {
            vec4 tex = texture2D(uTex, vUv);
            if (tex.a < 0.06) discard;

            vec3 baseColor = tex.rgb * vColor;
            vec3 n = normalize(vNormal);

            // Ambient + subtle horror crimson shift after midnight
            vec3 light = uAmbient + vec3(uHorrorTint * 0.07, 0.0, uHorrorTint * 0.02);

            // Warm desk lamp
            light += vec3(1.0, 0.68, 0.34) * pointLight(uDeskLampPos, 5.4, n) * (0.28 + 0.85 * uPowerOn * uFlicker);
            // Cool CRT live screen glow
            light += vec3(0.32, 0.78, 0.98) * pointLight(uCrtLightPos, 4.6, n) * (0.12 + 0.92 * uPowerOn);
            // Hallway ceiling tungsten light
            light += vec3(0.95, 0.80, 0.56) * pointLight(uHallLightPos, 6.2, n) * (0.95 * uPowerOn * uHallLightOn * uFlicker);
            // Hija warm nightlight (stays dimly on during outage so bed stays readable!)
            light += vec3(1.0, 0.74, 0.42) * pointLight(uHijaLightPos, 4.8, n) * (0.35 + 0.55 * uPowerOn);

            // Player 1 & Player 2 Flashlights
            if (uFlashOn1 > 0.5) {
                light += vec3(1.0, 0.94, 0.82) * spotLight(uFlashPos1, uFlashDir1, uFlashPower1, n) * 2.15;
            }
            if (uFlashOn2 > 0.5) {
                light += vec3(0.84, 0.96, 1.0) * spotLight(uFlashPos2, uFlashDir2, uFlashPower2, n) * 1.95;
            }

            vec3 lit = mix(baseColor * light, baseColor, uEmissive);

            // Exponential bruised navy-charcoal distance fog
            float camDist = length(vWorldPos - uCamPos);
            float fogFactor = clamp(exp(-camDist * 0.145), 0.0, 1.0);
            vec3 fogColor = mix(vec3(0.035, 0.04, 0.065), vec3(0.06, 0.025, 0.035), uHorrorTint * 0.55);
            vec3 finalColor = mix(fogColor, lit, fogFactor);

            // Subtle PS1 15-bit ordered dither quantization
            if (uDitherOn > 0.5) {
                vec2 p = mod(gl_FragCoord.xy, 2.0);
                float dither = ((p.x + p.y * 2.0) * 0.25 - 0.375) * 0.04;
                finalColor = floor(clamp(finalColor + dither, 0.0, 1.0) * 28.0) / 28.0;
            }

            gl_FragColor = vec4(finalColor, tex.a * uAlpha);
        }
    """

    fun linkProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            throw RuntimeException("Shader link failed: $log")
        }
        return program
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }
}
