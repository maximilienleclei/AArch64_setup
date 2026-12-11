#version 130

// Color pre-processing (LUT, color temperature, saturation, ...; alias PrePassDontChange).
// GLSL port of shaders_slang/crt/shaders/guest/fast/pre-shadersf.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).

/*
   CRT Advanced color altering
   
   Copyright (C) 2019-2025 guest(r) and Dr. Venom
   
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

#pragma parameter bogus_color "[ COLOR TWEAKS ]:" 0.0 0.0 1.0 1.0
#pragma parameter TNTC "          LUT Colors: NTSC-J | Trinit. | Nec Mult. | NTSC 1953" 0.0 0.0 4.0 1.0
#pragma parameter LS "          LUT Size" 32.0 16.0 64.0 16.0
#pragma parameter WP "          Color Temperature %" 0.0 -100.0 100.0 5.0 
#pragma parameter wp_saturation "          Saturation Adjustment" 1.0 0.0 2.0 0.05 
#pragma parameter pre_bb "          Brightness Adjustment" 1.0 0.0 2.0 0.01
#pragma parameter contr "          Contrast Adjustment" 0.0 -2.0 2.0 0.05
#pragma parameter pre_gc "          Gamma Correct Adjustment" 1.0 0.5 1.75 0.025
#pragma parameter sega_fix "          Sega Brightness Fix" 0.0 0.0 1.0 1.0
#pragma parameter BP "          Raise Black Level" 0.0 -100.0 25.0 1.0
#pragma parameter vigstr "          Vignette Strength" 0.0 0.0 2.0 0.05
#pragma parameter vigdef "          Vignette Size" 1.0 0.5 3.0 0.10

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
uniform sampler2D SamplerLUT1;
#define SMP_SamplerLUT1(uv) texture(SamplerLUT1, uv)
uniform sampler2D SamplerLUT2;
#define SMP_SamplerLUT2(uv) texture(SamplerLUT2, uv)
uniform sampler2D SamplerLUT3;
#define SMP_SamplerLUT3(uv) texture(SamplerLUT3, uv)
uniform sampler2D SamplerLUT4;
#define SMP_SamplerLUT4(uv) texture(SamplerLUT4, uv)

#define OriginalSizeV vec4(OrigInputSize, 1.0 / OrigInputSize)

uniform float bogus_color;
uniform float TNTC;
uniform float LS;
uniform float WP;
uniform float wp_saturation;
uniform float pre_bb;
uniform float contr;
uniform float pre_gc;
uniform float sega_fix;
uniform float BP;
uniform float vigstr;
uniform float vigdef;

  

#define LUTLOW 5.0  // "Fix LUT Dark - Range" from 0.0 to 50.0 - RGB singletons

#define LUTBR 1.0   // "Fix LUT Brightness" from 0.0 to 1.0
 

// Color profile matrices

const mat3 ToSRGB = 
mat3(
 3.240970, -0.969244,  0.055630,
-1.537383,  1.875968, -0.203977,
-0.498611,  0.041555,  1.056972
);

// Color temperature matrices

const mat3 D65_to_D55 = mat3 (
           0.4850339153,  0.2500956126,  0.0227359648,
           0.3488957224,  0.6977914447,  0.1162985741,
           0.1302823568,  0.0521129427,  0.6861537456);

const mat3 D65_to_D93 = mat3 (
           0.3412754080,  0.1759701322,  0.0159972847,
           0.3646170520,  0.7292341040,  0.1215390173,
           0.2369894093,  0.0947957637,  1.2481442225);

vec3 fix_lut(vec3 lutcolor, vec3 ref)
{
	float r = length(ref);
	float l = length(lutcolor);
	float m = max(max(ref.r,ref.g),ref.b);
	ref = normalize(lutcolor + 0.0000001) * mix(r, l, pow(m,1.25));
	return mix(lutcolor, ref, LUTBR);
}

float vignette(vec2 pos) {
	vec2 b = vec2(vigdef, vigdef) *  vec2(1.0, OriginalSizeV.x/OriginalSizeV.y) * 0.125;
	pos = clamp(pos, 0.0, 1.0);
	pos = abs(2.0*(pos - 0.5));
	vec2 res = mix(vec2(0.0), vec2(1.0), smoothstep(vec2(1.0), vec2(1.0)-b, sqrt(pos)));
	res = pow(res, vec2(0.70));	
	return max(mix(1.0, sqrt(res.x*res.y), vigstr), 0.0);
}

vec3 plant (vec3 tar, float r)
{
	float t = max(max(tar.r,tar.g),tar.b) + 0.00001;
	return tar * r / t;
}

float contrast(float x)
{
	return max(mix(x, smoothstep(0.0, 1.0, x), contr),0.0);
}

vec3 pgc(vec3 c)
{
	float mc = max(max(c.r,c.g),c.b);
	float mg = pow(mc, 1.0/pre_gc);
	return c * mg/(mc + 1e-8);  
}

void main()
{
   vec4 imgColor = SMP_Source( vTexCoord.xy);
   
   float w = float ((imgColor.r + imgColor.g + imgColor.b) < 1.5/255.0);

   float bp = w * BP/255.0;
   
   if (sega_fix > 0.5) imgColor.rgb = imgColor.rgb * (255.0 / 239.0);
   
   imgColor.rgb = min(imgColor.rgb, 1.0);
   
   vec3 color = imgColor.rgb;
   
   if (int(TNTC) == 0)
   {
      color.rgb = imgColor.rgb;
   }
   else
   {
	  float lutlow = LUTLOW/255.0; float invLS = 1.0/LS;
	  vec3 lut_ref = imgColor.rgb + lutlow*(1.0 - pow(imgColor.rgb, vec3(0.333)));
	  float lutb = lut_ref.b * (1.0-0.5*invLS);	  
	  lut_ref.rg    = lut_ref.rg * (1.0-invLS) + 0.5*invLS; 
	  float tile1 = ceil (lutb * (LS-1.0));
	  float tile0 = max(tile1 - 1.0, 0.0);
	  float f = fract(lutb * (LS-1.0)); if (f == 0.0) f = 1.0;
	  vec2 coord0 = vec2(tile0 + lut_ref.r, lut_ref.g)*vec2(invLS, 1.0);
	  vec2 coord1 = vec2(tile1 + lut_ref.r, lut_ref.g)*vec2(invLS, 1.0);
	  vec4 color1, color2, res;
	  
      if (int(TNTC) == 1)
      {
         color1 = SMP_SamplerLUT1( coord0);
         color2 = SMP_SamplerLUT1( coord1);
         res = mix(color1, color2, f);
      }
      else if (int(TNTC) == 2)
      {
         color1 = SMP_SamplerLUT2( coord0);
         color2 = SMP_SamplerLUT2( coord1);
         res = mix(color1, color2, f);
      }	
      else if (int(TNTC) == 3)
      {
         color1 = SMP_SamplerLUT3( coord0);
         color2 = SMP_SamplerLUT3( coord1);
         res = mix(color1, color2, f);
      }	
      else if (int(TNTC) == 4)
      {
         color1 = SMP_SamplerLUT4( coord0);
         color2 = SMP_SamplerLUT4( coord1);
         res = mix(color1, color2, f);
      }	

      res.rgb = fix_lut (max(res.rgb, vec3(0.0001)), max(imgColor.rgb, vec3(0.0001))); // GLES: as the mpv port
	  
      color = mix(imgColor.rgb, res.rgb, min(TNTC,1.0));
   }

	vec3 c = clamp(color, 0.0, 1.0);
	
	vec3 scolor1 = plant(pow(color, vec3(wp_saturation)), max(max(color.r,color.g),color.b));
	float luma = dot(color, vec3(0.299, 0.587, 0.114));
	vec3 scolor2 = mix(vec3(luma), color, wp_saturation);
	color = (wp_saturation > 1.0) ? scolor1 : scolor2;

	color = plant(color, contrast(max(max(color.r,color.g),color.b)));

	float p = 2.2;
	color = clamp(color, 0.0, 1.0);	
	color = pow(color, vec3(p)); 
	
	vec3 warmer = D65_to_D55*color;
	warmer = ToSRGB*warmer;
	
	vec3 cooler = D65_to_D93*color;
	cooler = ToSRGB*cooler;
	
	float m = abs(WP)/100.0;
	
	vec3 comp = (WP < 0.0) ? cooler : warmer;
	
	color = mix(color, comp, m);
	color = pow(max(color, 0.0), vec3(1.0/p));
	color = pgc(color);
	
	if (BP > -0.5) color = color + bp; else
	{ 
		color = max(color + BP/255.0, 0.0) / (1.0 + BP/255.0*step(- BP/255.0, max(max(color.r,color.g),color.b)));
	}
	
	color = min(color * pre_bb, 1.0);

	FragColor = vec4(color * vignette(vTexCoord), 1.0); 
} 

#endif
