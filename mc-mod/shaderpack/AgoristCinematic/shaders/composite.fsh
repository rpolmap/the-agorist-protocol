#version 330 compatibility

uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform float viewWidth;
uniform float viewHeight;

in vec2 texcoord;

layout(location = 0) out vec4 fragColor;

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    // Deliberately render at a reduced internal sampling resolution.
    // This gives the entire 3D scene a chunky, pixel-art texture.
    vec2 pixelSize = vec2(2.5 / max(viewWidth, 1.0),
                         2.5 / max(viewHeight, 1.0));
    vec2 uv = (floor(texcoord / pixelSize) + 0.5) * pixelSize;

    vec4 scene = texture(colortex0, uv);
    vec3 color = scene.rgb;

    // Crush ambient exposure and deepen the cold shadows.
    color = pow(max(color, vec3(0.0)), vec3(1.28));
    color *= vec3(0.72, 0.78, 0.88);

    // A restrained warm pool of light follows the player.
    // The camera remains centered on the player, so this screen-space
    // light stays anchored to the player's position.
    vec2 playerDelta = (texcoord - vec2(0.5)) * vec2(viewWidth / viewHeight, 1.0);
    float playerDistance = length(playerDelta);
    float playerLight = 1.0 - smoothstep(0.018, 0.145, playerDistance);
    playerLight = pow(max(playerLight, 0.0), 1.65);
    color += vec3(0.46, 0.205, 0.075) * playerLight * 0.78;

    // Depth-based atmospheric fog: distant geometry disappears into
    // a cold, nearly black haze while nearby lantern-lit areas remain clear.
    float depth = texture(depthtex0, uv).r;
    float fogAmount = smoothstep(0.965, 0.9995, depth);
    vec3 fogColor = vec3(0.006, 0.009, 0.016);
    color = mix(color, fogColor, fogAmount * 0.97);

    // Keep lantern/player highlights warm and readable.
    float highlights = smoothstep(0.22, 0.72, luminance(color));
    color += vec3(0.035, 0.014, 0.004) * highlights;

    // Strong cinematic vignette.
    vec2 centered = texcoord - 0.5;
    centered.x *= viewWidth / max(viewHeight, 1.0);
    float vignette = 1.0 - 0.38 * smoothstep(0.18, 0.82, length(centered));
    color *= vignette;

    fragColor = vec4(max(color, vec3(0.0)), scene.a);
}
