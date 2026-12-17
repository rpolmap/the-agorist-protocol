
#version 330 compatibility

uniform sampler2D colortex0;
uniform sampler2D colortex2;
uniform sampler2D depthtex0;
uniform float near;
uniform float far;
uniform float viewWidth;
uniform float viewHeight;

in vec2 texcoord;
layout(location = 0) out vec4 fragColor;

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    // Pixelated final scene.
    vec2 pixelSize = vec2(
        3.0 / max(viewWidth, 1.0),
        3.0 / max(viewHeight, 1.0)
    );

    vec2 uv = (floor(texcoord / pixelSize) + 0.5) * pixelSize;
    uv = clamp(uv, vec2(0.0), vec2(1.0));

    vec4 scene = texture(colortex0, uv);
    vec3 color = scene.rgb;

    // Dark, cold cinematic color grading.
    color *= vec3(0.78, 0.84, 0.98);
    color = mix(
        vec3(luminance(color)) * vec3(0.72, 0.82, 1.0),
        color,
        0.72
    );

    // Warm light around the player.
    vec2 playerDelta = (texcoord - vec2(0.5))
        * vec2(viewWidth / max(viewHeight, 1.0), 1.0);

    float playerDistance = length(playerDelta);
    float playerLight = 1.0 - smoothstep(
        0.025, 0.19, playerDistance
    );

    playerLight = pow(max(playerLight, 0.0), 1.55);

    color += vec3(0.34, 0.135, 0.045)
        * playerLight * 0.58;

    // Strong atmospheric distance fog.
    float depth = texture(depthtex0, uv).r;

    float dist = 2.0 * near * far /
        (far + near - (2.0 * depth - 1.0) * (far - near));

    float fogAmount = mix(
        0.34,
        0.82,
        smoothstep(8.0, 43.0, dist)
    );

    fogAmount = min(fogAmount, 0.86);

    // Block light keeps nearby objects visible through fog.
    float lit = smoothstep(
        0.12,
        0.82,
        texture(colortex2, uv).r
    );

    fogAmount *= 1.0 - 0.62 * lit;

    vec3 fogColor = vec3(0.025, 0.035, 0.060);

    color = mix(color, fogColor, fogAmount);

    // Warm lighting bloom.
    color += vec3(0.105, 0.043, 0.012)
        * pow(lit, 1.35);

    float highlights = smoothstep(
        0.18, 0.66, luminance(color)
    );

    color += vec3(0.025, 0.010, 0.003) * highlights;

    // Cinematic vignette.
    vec2 centered = texcoord - 0.5;
    centered.x *= viewWidth / max(viewHeight, 1.0);

    float vignette = 1.0 - 0.28 *
        smoothstep(0.28, 0.86, length(centered));

    color *= vignette;

    // Preserve minimum visibility.
    color = max(color, vec3(0.008, 0.010, 0.016));

    fragColor = vec4(color, scene.a);
}
