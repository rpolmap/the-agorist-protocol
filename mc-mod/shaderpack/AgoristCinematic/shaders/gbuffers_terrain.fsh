
#version 330 compatibility

uniform sampler2D gtexture;
uniform float alphaTestRef;
uniform vec3 shadowLightPosition;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewNormal;

/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 fragColor;
layout(location = 1) out vec4 lightMask;

void main() {
    // Pixelate terrain textures.
    vec2 texel = 1.0 / vec2(textureSize(gtexture, 0));

    vec2 pixelUv = (
        floor(texcoord / (texel * 2.0)) + 0.5
    ) * (texel * 2.0);

    vec4 albedo = texture(gtexture, pixelUv) * glcolor;

    if (albedo.a < alphaTestRef) discard;

    float blockLight = clamp(lmcoord.x, 0.0, 1.0);
    float skyLight = clamp(lmcoord.y, 0.0, 1.0);

    // Torch lighting.
    float glow = pow(blockLight, 1.12);
    float sky = pow(skyLight, 1.65);

    // Dark ambient lighting.
    vec3 ambient = mix(
        vec3(0.055, 0.070, 0.105),
        vec3(0.17, 0.205, 0.285),
        sky
    );

    // Warm dynamic light from torches and other light sources.
    vec3 warmLight = vec3(1.0, 0.49, 0.20)
        * (glow * 1.55);

    warmLight += vec3(0.34, 0.15, 0.055)
        * pow(glow, 2.0) * 0.45;

    // Cool moonlight.
    vec3 lightDirection = normalize(shadowLightPosition);

    float directional = max(
        dot(normalize(viewNormal), lightDirection),
        0.0
    );

    vec3 moonlight = vec3(0.075, 0.105, 0.17)
        * directional * sky * 0.78;

    // Combine all lighting.
    vec3 lighting = ambient + warmLight + moonlight;

    lighting = min(lighting, vec3(1.35));

    lightMask = vec4(glow, 0.0, 0.0, 1.0);

    fragColor = vec4(
        albedo.rgb * lighting,
        albedo.a
    );
}
