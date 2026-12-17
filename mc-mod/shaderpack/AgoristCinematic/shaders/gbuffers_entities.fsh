
#version 330 compatibility

uniform sampler2D gtexture;
uniform float alphaTestRef;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;

/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 fragColor;
layout(location = 1) out vec4 lightMask;

void main() {
    vec4 albedo = texture(gtexture, texcoord) * glcolor;

    // Preserve transparent textures and model details.
    if (albedo.a < alphaTestRef) {
        discard;
    }

    float blockLight = clamp(lmcoord.x, 0.0, 1.0);
    float skyLight = clamp(lmcoord.y, 0.0, 1.0);

    float glow = pow(blockLight, 1.15);

    // Keep NPCs visible in dark environments.
    vec3 ambient = mix(
        vec3(0.13, 0.15, 0.20),
        vec3(0.27, 0.30, 0.38),
        skyLight
    );

    // Warm torch illumination.
    vec3 torchLight = vec3(1.0, 0.55, 0.25)
        * glow * 1.15;

    vec3 lighting = ambient + torchLight;

    lighting = min(lighting, vec3(1.3));

    fragColor = vec4(
        albedo.rgb * lighting,
        albedo.a
    );

    // Protect NPCs from excessive atmospheric fog.
    // 1.0 means maximum visibility protection.
    lightMask = vec4(1.0, 0.0, 0.0, 1.0);
}
