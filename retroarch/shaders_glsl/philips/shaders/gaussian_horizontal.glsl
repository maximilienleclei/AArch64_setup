#version 130

// Glow, horizontal.
// GLSL port of shaders_slang/crt/shaders/guest/hd/gaussian_horizontal.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).

/*
   Gaussian blur - horizontal pass, dynamic range, resizable
   
   Copyright (C) 2020-2025 guest(r)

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

#pragma parameter bogus_mglow "[ MAGIC GLOW SETTINGS ]:" 0.0 0.0 1.0 1.0
#pragma parameter auto_res "          SNES/Amiga Hi-Res Auto Mode" 0.0 0.0 1.0 1.0
#pragma parameter m_glow "          Ordinary Glow / Magic Glow" 0.0 0.0 2.0 1.0 
#pragma parameter m_glow_cutoff "          Magic Glow Cutoff" 0.12 0.0 0.4 0.01 
#pragma parameter m_glow_low "          Magic Glow Low Strength" 0.35 0.0 7.0 0.05 
#pragma parameter m_glow_high "          Magic Glow High Strength" 5.0 0.0 7.0 0.10 
#pragma parameter m_glow_dist "          Magic Glow Distribution" 1.0 0.20 4.0 0.05 
#pragma parameter m_glow_mask "          Magic Glow Mask Strength" 1.0 0.0 2.0 0.025 
#pragma parameter bogus_glow "[ GLOW PASS SETTINGS ]:" 0.0 0.0 1.0 1.0
#pragma parameter FINE_GLOW "          Fine Glow/M.Glow Sampling" 1.0 -1.0 5.0 1.0 
#pragma parameter SIZEH "          Horizontal Glow Radius" 6.0 1.0 50.0 1.0 
#pragma parameter SIGMA_H "          Horizontal Glow Sigma" 1.20 0.20 15.0 0.05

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

uniform float bogus_mglow;
uniform float auto_res;
uniform float m_glow;
uniform float m_glow_cutoff;
uniform float m_glow_low;
uniform float m_glow_high;
uniform float m_glow_dist;
uniform float m_glow_mask;
uniform float bogus_glow;
uniform float FINE_GLOW;
uniform float SIZEH;
uniform float SIGMA_H;

 

#define auto_rez ((OriginalSizeV.y < 375.0) ? mix(1.0, 2.0, clamp(auto_res * round(OriginalSizeV.x/300.0)-1.0, 0.0,1.0)) : 1.0)
#define FINE_GLOW_d ((FINE_GLOW > 0.5) ? FINE_GLOW : mix(0.75, 0.5, -FINE_GLOW))
#define invsqrsigma (1.0/(2.0*SIGMA_H*SIGMA_H*auto_rez*auto_rez))
float gaussian(float x)
{
	return exp(-x*x*invsqrsigma);
}

vec3 plant (vec3 tar, float r)
{
	float t = max(max(tar.r,tar.g),tar.b) + 0.00001;
	return tar * r / t;
}

void main()
{
	vec4 SourceSize1 = OriginalSizeV*vec4(FINE_GLOW_d, FINE_GLOW_d, 1.0/FINE_GLOW_d, 1.0/FINE_GLOW_d);
	float f = fract(SourceSize1.x * vTexCoord.x);
	f = 0.5 - f;
	vec2 tex = floor(SourceSize1.xy * vTexCoord)*SourceSize1.zw + 0.5*SourceSize1.zw;
	vec3 color = vec3(0.0);
	vec2 dx  = vec2(SourceSize1.z, 0.0);

	float w;
	float wsum = 0.0;
	vec3 pixel;
	float n = -SIZEH * auto_rez;

	do
	{
		pixel  = SMP_LinearizePass( tex + n*dx).rgb;
		if (m_glow > 0.5)
		{
			pixel = max(pixel-m_glow_cutoff, 0.0);
			pixel = plant(pixel, max(max(max(pixel.r,pixel.g),pixel.b)-m_glow_cutoff,0.0));
		}
		w      = gaussian(n+f);
		color  = color + w * pixel;
		wsum   = wsum + w;
		n = n + 1.0;
		
	} while (n <= SIZEH * auto_rez);

	color = color / wsum;
	
	FragColor = vec4(color, 1.0);
}

#endif
