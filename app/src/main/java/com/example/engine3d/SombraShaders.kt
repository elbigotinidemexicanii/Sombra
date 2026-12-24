package com.example.engine3d

import android.opengl.GLES20

object SombraShaders {

    const val LIT_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        uniform mat3 uNormalMatrix;

        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vTexCoord;

        void main() {
            vec4 world = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = world.xyz;
            vNormal = normalize(uNormalMatrix * aNormal);
            vTexCoord = aTexCoord;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val LIT_FRAGMENT_SHADER = """
        precision mediump float;

        uniform sampler2D uTexture;
        uniform vec4 uBaseColor;
        uniform vec3 uEmissive;
        uniform vec3 uAmbientColor;
        uniform vec3 uSkyColor;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uLampPos;
        uniform vec3 uLampColor;
        uniform float uLampIntensity;
        uniform vec3 uHallPos;
        uniform vec3 uHallColor;
        uniform float uHallIntensity;
        uniform vec3 uShadowLightPos;
        uniform vec3 uShadowLightColor;
        uniform float uShadowLightIntensity;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCameraPos;
        uniform float uRimStrength;
        uniform float uAlpha;
        uniform float uHighQuality;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vTexCoord;

        void main() {
            vec3 tex = texture2D(uTexture, vTexCoord).rgb * uBaseColor.rgb;
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);

            // Hemisphere ambient (cool floor / soft ceiling sky tint)
            float hemi = N.y * 0.5 + 0.5;
            vec3 lighting = mix(uAmbientColor * 0.72, uSkyColor, hemi);

            // Window directional moonlight / sunlight
            float sunNdotL = max(dot(N, normalize(uSunDir)), 0.0);
            lighting += uSunColor * sunNdotL;

            // Bedside Lamp warm quadratic point light
            vec3 toLamp = uLampPos - vWorldPos;
            float lampDist = length(toLamp);
            float lampAtten = uLampIntensity / (1.0 + 0.22 * lampDist + 0.14 * lampDist * lampDist);
            float lampNdotL = max(dot(N, toLamp / max(lampDist, 0.001)), 0.0);
            lighting += uLampColor * lampNdotL * lampAtten * 2.2;
            // Soft bounce so lamp fills walls warmly
            lighting += uLampColor * lampAtten * 0.22;

            // Hallway dread bleed light through doorway
            vec3 toHall = uHallPos - vWorldPos;
            float hallDist = length(toHall);
            float hallAtten = uHallIntensity / (1.0 + 0.35 * hallDist + 0.24 * hallDist * hallDist);
            float hallNdotL = max(dot(N, toHall / max(hallDist, 0.001)), 0.0);
            lighting += uHallColor * (hallNdotL * 1.4 + 0.18) * hallAtten;

            // Sombra spectral rim glow when alerting/moving on the wall
            if (uShadowLightIntensity > 0.01) {
                vec3 toSh = uShadowLightPos - vWorldPos;
                float shDist = length(toSh);
                float shAtten = uShadowLightIntensity / (1.0 + 0.65 * shDist + 0.65 * shDist * shDist);
                float shDot = max(dot(N, toSh / max(shDist, 0.001)), 0.0);
                lighting += uShadowLightColor * (shDot * 0.9 + 0.25) * shAtten;
            }

            vec3 color = tex * lighting + uEmissive;

            // Subtle Fresnel rim highlight on high/medium quality for sculpted 3D characters
            if (uHighQuality > 0.5 && uRimStrength > 0.01) {
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                color += mix(uSkyColor, uShadowLightColor, 0.35) * rim * uRimStrength;
            }

            // Soft atmospheric exponential fog
            if (uFogDensity > 0.001) {
                float camDist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 2.0)), 0.0, 1.0);
                color = mix(uFogColor, color, fogFactor);
            }

            // Gentle filmic saturation/gamma lift for crisp mobile OLED clarity
            color = color / (color + vec3(0.68));
            color = pow(max(color, vec3(0.0)), vec3(0.92));

            gl_FragColor = vec4(color, uBaseColor.a * uAlpha);
        }
    """

    const val PARTICLE_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform float uPointScale;

        attribute vec3 aPosition;
        attribute vec4 aColor;
        attribute float aSize;

        varying vec4 vColor;

        void main() {
            vColor = aColor;
            vec4 pos = uMVPMatrix * vec4(aPosition, 1.0);
            gl_Position = pos;
            gl_PointSize = clamp(aSize * uPointScale / max(pos.w, 0.4), 1.5, 48.0);
        }
    """

    const val PARTICLE_FRAGMENT_SHADER = """
        precision mediump float;
        varying vec4 vColor;

        void main() {
            vec2 c = gl_PointCoord - vec2(0.5);
            float d = length(c) * 2.0;
            if (d > 1.0) discard;
            float soft = (1.0 - d) * (1.0 - d);
            gl_FragColor = vec4(vColor.rgb, vColor.a * soft);
        }
    """

    fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("GL program link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("GL shader compile failed: $log")
        }
        return shader
    }
}
