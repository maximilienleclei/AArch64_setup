#version 130

// Horizontal filtering (alias HDPass1; slang's alias Pass1).
// GLSL port of shaders_slang/crt/shaders/guest/hd/crt-guest-advanced-hd-pass1.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).

/*
   CRT - Guest - Advanced - HD - Pass1
   
   Copyright (C) 2018-2025 guest(r)

   Incorporates many good ideas and suggestions from Dr. Venom.
   I would also like give thanks to many Libretro forums members for continuous feedback, suggestions and using the shader.
   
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

#pragma parameter bogus_filtering "[ FILTERING OPTIONS ]: " 0.0 0.0 1.0 1.0
#pragma parameter auto_res "          SNES/Amiga Hi-Res Auto Mode" 0.0 0.0 1.0 1.0
#pragma parameter internal_res "          Internal Resolution" 1.0 0.5 8.0 0.10
#pragma parameter HSHARPNESS "          Horizontal Filter Range" 1.0 1.0 8.0 0.05
#pragma parameter SIGMA_HOR "          Horizontal Blur Sigma" 0.50 0.1 7.0 0.025
#pragma parameter S_SHARP "          Substractive Sharpness" 1.0 0.0 2.0 0.10
#pragma parameter HSHARP "          Sharpness Definition" 1.20 0.0 2.0 0.10
#pragma parameter MAXS "          Maximum Sharpness" 0.15 0.0 0.30 0.01
#pragma parameter HARNG "          Substractive Sharpness Ringing" 0.2 0.0 4.0 0.10
#pragma parameter bogus_vfiltering "[ VERTICAL/INTERLACING FILTERING OPTIONS ]: " 0.0 0.0 1.0 1.0
#pragma parameter VSHARPNESS "          Vertical Filter Range" 1.0 1.0 8.0 0.05
#pragma parameter SIGMA_VER "          Vertical Blur Sigma" 0.50 0.1 7.0 0.025
#pragma parameter spike "          Scanline Spike Removal" 1.0 0.0 2.0 0.10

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
   vTexCoord = TexCoord.xy * (TextureSize / InputSize) * 1.00001;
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
#define OutputSizeV vec4(OutputSize, 1.0 / OutputSize)

uniform float bogus_filtering;
uniform float auto_res;
uniform float internal_res;
uniform float HSHARPNESS;
uniform float SIGMA_HOR;
uniform float S_SHARP;
uniform float HSHARP;
uniform float MAXS;
uniform float HARNG;
uniform float bogus_vfiltering;
uniform float VSHARPNESS;
uniform float SIGMA_VER;
uniform float spike;

#define internal_res_d ((OriginalSizeV.y < 375.0) ? mix(internal_res, 1.85*internal_res, clamp(auto_res * round(OriginalSizeV.x/300.0)-1.0, 0.0, 1.0)) : internal_res)
#define TEX0 vTexCoord

#define FragCoordV (vTexCoord * OutputSizeV.xy)

#define invsqrsigma (1.0/(2.0*SIGMA_HOR*SIGMA_HOR*internal_res_d*internal_res_d))
float gaussian(float x)
{
	return exp(-x*x*invsqrsigma);
}

void main()
{	
	vec2 prescalex = vec2(LinearizePassInputSize) / OriginalSizeV.xy;

	vec4 SourceSize = OriginalSizeV * vec4(prescalex.x, prescalex.y, 1.0/prescalex.x, 1.0/prescalex.y);
	
	float f = fract(SourceSize.x * vTexCoord.x);
	f = 0.5 - f;
	vec2 tex = floor(SourceSize.xy * vTexCoord)*SourceSize.zw + 0.5*SourceSize.zw;
	vec3 color = vec3(0.0);
	float scolor = 0.0;
	vec2 dx  = vec2(SourceSize.z, 0.0);

	float w = 0.0;
	float swsum = 0.0;
	float wsum = 0.0;
	vec3 pixel;

	float hsharpness = HSHARPNESS * internal_res_d;
	vec3 cmax = vec3(0.0);
	vec3 cmin = vec3(1.0);
	float sharp = gaussian(hsharpness) * S_SHARP;
	float maxsharp = MAXS;
	float FPR = hsharpness;
	float FPRi = 1.0/hsharpness;
	float fpx = 0.0;
	float sp = 0.0;
	float sw = 0.0;

	float ts = 0.025;
	vec3 luma = vec3(0.2126, 0.7152, 0.0722); 
	float LOOPSIZE = ceil(2.0*FPR);
	
	float n = -LOOPSIZE;
	
	do
	{
		pixel  = SMP_LinearizePass( tex + n*dx).rgb;
		
		w = gaussian(n+f) - sharp;
		fpx = (abs(n+f)-FPR)*FPRi;
		if (w < 0.0) w = max(w, mix(-maxsharp, 0.0, pow(clamp(fpx,0.0,1.0), HSHARP)));
		else
		{
			cmax = max(cmax, pixel); cmin = min(cmin, pixel);
			sw = w * (dot(pixel,luma) + ts); 
			sp = max(max(pixel.r,pixel.g),pixel.b);
			scolor = scolor + sw * sp;
			swsum = swsum + sw;			
		}
		color = color + w * pixel;
		wsum  = wsum + w;

		n = n + 1.0;
			
	} while (n <= LOOPSIZE);

	color = color / wsum;
	scolor = scolor / swsum;
	
	color = clamp(mix(clamp(color, cmin, cmax), color, HARNG), 0.0, 1.0);
	
	scolor = clamp(mix(max(max(color.r, color.g),color.b), scolor, spike), 0.0, 1.0);
	
	FragColor = vec4(color, scolor);
} 

#endif
