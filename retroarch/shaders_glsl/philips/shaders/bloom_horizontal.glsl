#version 130

// Bloom/halation, horizontal.
// GLSL port of shaders_slang/crt/shaders/guest/hd/bloom_horizontal.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).

/*
   Gaussian blur - horizontal pass, dynamic range, resizable
   
   Copyright (C) 2020 - 2025 guest(r)

   This program is free software; you can redistribute it and/or
   modify it under the terms of the GNU General Public License
   as published by the Free Software Foundation; either version 2
   of the License, or (at your option) any later version.

   This program is distributed in the hope that it will be useful,
   but WITHOUT ANY WARRANTY; without even the implied warranty of
   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
   GNU General Public License for more details.

   You should have received a copy of the GNU General Public License
   along with this program; if not, write to the Free Software
   Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
   
*/

#pragma parameter bogus_bloom "[ BLOOM/HALATION/(GLOW) PASS SETTINGS ]:" 0.0 0.0 1.0 1.0
#pragma parameter auto_res "          SNES/Amiga Hi-Res Auto Mode" 0.0 0.0 1.0 1.0
#pragma parameter FINE_BLOOM "          Fine Bloom/Halation Sampling" 1.0 -1.0 5.0 1.0 
#pragma parameter SIZEHB "          Horizontal Bloom/Halation Radius" 3.0 1.0 50.0 1.0 
#pragma parameter SIGMA_HB "          Horizontal Bloom/Halation Sigma" 0.75 0.25 15.0 0.025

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

uniform sampler2D LinearizePassTexture;
uniform vec2 LinearizePassTextureSize;
uniform vec2 LinearizePassInputSize;
#define SMP_LinearizePass(uv) texture(LinearizePassTexture, (uv) * (LinearizePassInputSize / LinearizePassTextureSize))

#define OriginalSizeV vec4(OrigInputSize, 1.0 / OrigInputSize)

uniform float bogus_bloom;
uniform float auto_res;
uniform float FINE_BLOOM;
uniform float SIZEHB;
uniform float SIGMA_HB;

 

#define auto_rez ((OriginalSizeV.y < 375.0) ? mix(1.0, 2.0, clamp(auto_res * round(OriginalSizeV.x/300.0)-1.0, 0.0,1.0)) : 1.0)
#define FINE_BLOOM_d ((FINE_BLOOM > 0.5) ? FINE_BLOOM : mix(0.75, 0.5, -FINE_BLOOM))
#define invsqrsigma (1.0/(2.0*SIGMA_HB*SIGMA_HB*auto_rez*auto_rez))
float gaussian(float x)
{
	return exp(-x*x*invsqrsigma);
}

void main()
{
	vec4 SourceSize1 = OriginalSizeV * vec4(FINE_BLOOM_d, FINE_BLOOM_d, 1.0/FINE_BLOOM_d, 1.0/FINE_BLOOM_d);
	float f = fract(SourceSize1.x * vTexCoord.x);
	f = 0.5 - f;
	vec2 tex = floor(SourceSize1.xy * vTexCoord)*SourceSize1.zw + 0.5*SourceSize1.zw;
	vec4 color = vec4(0.0);
	vec2 dx  = vec2(SourceSize1.z, 0.0);

	float w;
	float wsum = 0.0;
	vec4 pixel;
	float n = -SIZEHB * auto_rez;

	do
	{
		pixel  = SMP_LinearizePass( tex + n*dx);
		w = gaussian(n+f);
		pixel.a = max(max(pixel.r, pixel.g),pixel.b);
		pixel.a*=pixel.a*pixel.a;
		color  = color + w * pixel;
		wsum   = wsum + w;
		n = n + 1.0;
		
	} while (n <= SIZEHB * auto_rez);

	color = color / wsum;
	
	FragColor = vec4(color.rgb, pow(color.a, 0.333333));
}

#endif
