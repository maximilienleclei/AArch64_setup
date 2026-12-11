#version 130

// Pass 0 (alias PerfPass): the core's frame, alpha 1 where its rows are unchanged since the last frame (the last pass then keeps its previous output there). The previous frame is PrevTexture (slang: this pass's own feedback, whose rgb is the same previous frame).
// GLSL port of shaders_slang/crt/shaders/guest/fast/perf-pass.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).

/*
   CRT Advanced Fastest Performance Pass
   
   Copyright (C) 2019-2025 guest(r)
   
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

#pragma parameter bogus_compat "[ COMPATIBILITY AND PERFORMANCE ]:" 0.0 0.0 1.0 1.0
#pragma parameter fcompat "          Compatibility Mode (slower, use if glitchy)" 0.0 0.0 1.0 1.0 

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

uniform sampler2D Texture;
#define SMP_Source(uv) texture(Texture, (uv) * (InputSize / TextureSize))
uniform sampler2D PrevTexture;
uniform vec2 PrevTextureSize;
uniform vec2 PrevInputSize;
#define SMP_PerfPassFeedback(uv) texture(PrevTexture, (uv) * (PrevInputSize / PrevTextureSize))

#define OriginalSizeV vec4(OrigInputSize, 1.0 / OrigInputSize)

uniform float bogus_compat;
uniform float fcompat;

  

bool same_line (vec2 coord, vec2 dx, vec2 xx)
{
	vec3 ol3 = SMP_PerfPassFeedback( coord -xx).rgb;
	vec3 ol2 = SMP_PerfPassFeedback( coord -dx).rgb;
	vec3 ol1 = SMP_PerfPassFeedback( coord    ).rgb;
	vec3 or1 = SMP_PerfPassFeedback( coord +dx).rgb;
	vec3 or2 = SMP_PerfPassFeedback( coord +xx).rgb;

	vec3 cl3 = SMP_Source( coord -xx).rgb;	
	vec3 cl2 = SMP_Source( coord -dx).rgb;
	vec3 cl1 = SMP_Source( coord    ).rgb;
	vec3 cr1 = SMP_Source( coord +dx).rgb;
	vec3 cr2 = SMP_Source( coord +xx).rgb;
	
	vec3 res = abs(ol3-cl3) + abs(ol2-cl2) + abs(ol1-cl1) + abs(or1-cr1) + abs(or2-cr2);
	
	bool result = false;
	if ((res.r+res.g+res.b)< 0.025) result = true;
	return result;
}

void main()
{
	vec3 color = SMP_Source( vTexCoord.xy).rgb;

	vec2 dx = vec2(OriginalSizeV.z, 0.0); vec2 xx = dx+dx;
	vec2 dy = vec2(0.0, OriginalSizeV.w);

	float result = 0.0;
	if(same_line(vTexCoord-dy,dx,xx) && same_line(vTexCoord,dx,xx) && same_line(vTexCoord+dy,dx,xx)) result = 1.0;

	if (fcompat > 0.5) result = 0.0;

	float refresh1 = 120.0;
	float refresh2 = round(vTexCoord.y*119.0);
	bool frames = (abs(floor(mod(float(FrameCount), refresh1)) - refresh2) < 1.5);
	if (frames) result = 0.0;

	FragColor = vec4(color, result);
} 

#endif
