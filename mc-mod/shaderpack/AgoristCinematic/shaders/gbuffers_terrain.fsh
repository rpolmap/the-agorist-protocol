#version 330 compatibility

uniform sampler2D gtexture;
uniform float alphaTestRef;
uniform vec3 shadowLightPosition;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewNormal;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 albedo = texture(gtexture, texcoord) * glcolor;

    if (albedo.a < alphaTestRef) {
        discard;
    }

    float blockLight = clamp(lmcoord.x, 0.0, 1.0);
    float skyLight = clamp(lmcoord.y, 0.0, 1.0);

    blockLight = pow(blockLight, 1.25);
    skyLight = pow(skyLight, 1.35);

    // Dark, cold ambient environment.
    vec3 ambient = mix(
        vec3(0.018, 0.026, 0.041),
        vec3(0.19, 0.235, 0.30),
        skyLight
    );

    // Warm light from torches, lanterns and emissive blocks.
    vec3 warmLight =
        vec3(1.0, 0.48, 0.21) *
        blockLight *
        1.15;

    // Follow the sun during the day and moon at night.
    vec3 lightDirection = normalize(shadowLightPosition);

    float directional = max(
        dot(normalize(viewNormal), lightDirection),
        0.0
    );

    vec3 daylight =
        vec3(0.22, 0.24, 0.28) *
        directional *
        skyLight;

    vec3 lighting = ambient + warmLight + daylight;

    // Keep highlights controlled.
    lighting = min(lighting, vec3(1.25));

    fragColor = vec4(albedo.rgb * lighting, albedo.a);
}
