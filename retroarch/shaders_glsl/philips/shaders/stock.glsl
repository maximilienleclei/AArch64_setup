#version 130

// Pass 0: copy of the core's frame (alias StockPass).
// GLSL port of shaders_slang/crt/shaders/guest/hd/stock.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).


#ifdef GL_ES
precision highp float;
precision highp int;
#endif

uniform vec2 TextureSize;
uniform vec2 InputSize;
uniform vec2 OutputSize;

#if defined(VERTEX)

in vec4 VertexCoord;
in vec4 TexCoord;
out vec2 vTexCoord;
uniform mat4 MVPMatrix;

// vTexCoord: 0..1 over the input image, as in slang (the GL driver's
// textures are larger than the image they hold).
void main()
{
   gl_Position = MVPMatrix * VertexCoord;
   vTexCoord = TexCoord.xy * (TextureSize / InputSize);
}

#elif defined(FRAGMENT)

in vec2 vTexCoord;
out vec4 FragColor;
uniform int FrameCount;
uniform vec2 OrigInputSize;

uniform sampler2D Texture;
#define SMP_Source(uv) texture(Texture, (uv) * (InputSize / TextureSize))



void main()
{
   FragColor = vec4(SMP_Source( vTexCoord).rgb, 1.0);
}

#endif
