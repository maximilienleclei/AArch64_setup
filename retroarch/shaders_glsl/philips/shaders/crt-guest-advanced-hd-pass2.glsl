#version 130

// Scanlines and curvature.
// GLSL port of shaders_slang/crt/shaders/guest/hd/crt-guest-advanced-hd-pass2.slang
// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).

/*
   CRT - Guest - Advanced - HD - Pass2
   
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

#pragma parameter interm "          Interlace Mode: OFF, Normal 1-3,5; Interpolation 4" 4.0 0.0 5.0 1.0
#pragma parameter hiscan "          High Resolution Scanlines (prepend a scaler...)" 0.0 0.0 1.0 1.0
#pragma parameter bogus_vfiltering "[ VERTICAL/INTERLACING FILTERING OPTIONS ]: " 0.0 0.0 1.0 1.0
#pragma parameter VSHARPNESS "          Vertical Filter Range" 1.0 1.0 8.0 0.05
#pragma parameter SIGMA_VER "          Vertical Blur Sigma" 0.50 0.1 7.0 0.025
#pragma parameter S_SHARP "          Substractive Sharpness" 1.0 0.0 2.0 0.10
#pragma parameter HSHARP "          Sharpness Definition" 1.20 0.0 2.0 0.10
#pragma parameter MAXS "          Maximum Sharpness" 0.15 0.0 0.30 0.01
#pragma parameter HARNG "          Substractive Sharpness Ringing" 0.2 0.0 4.0 0.10
#pragma parameter bogus_screen "[ SCREEN OPTIONS ]: " 0.0 0.0 1.0 1.0
#pragma parameter intres "          Internal Resolution Y: 0.5...y-dowsample divider" 0.0 0.0 10.0 0.5 // Joint parameter with main pass, values must match
#pragma parameter IOS "          Integer Scaling: Odd:Y, Even:'X'+Y" 0.0 0.0 4.0 1.0
#pragma parameter warpX "          CurvatureX (default 0.03)" 0.0 0.0 0.25 0.01
#pragma parameter warpY "          CurvatureY (default 0.04)" 0.0 0.0 0.25 0.01
#pragma parameter c_shape "          Curvature Shape" 0.25 0.05 0.60 0.05
#pragma parameter overscanX "          Overscan X original pixels" 0.0 -200.0 200.0 1.0
#pragma parameter overscanY "          Overscan Y original pixels" 0.0 -200.0 200.0 1.0
#pragma parameter VShift "          Vertical shift Y original pixels" 0.0 -200.0 200.0 1.0
#pragma parameter csize "          Corner Size" 0.0 0.0 0.35 0.01
#pragma parameter bsize1 "          Border Size" 0.0 0.0 2.0 0.01
#pragma parameter sborder "          Border Intensity" 0.75 0.25 2.0 0.05
#pragma parameter barspeed "          Hum Bar Speed" 50.0 5.0 200.0 1.0
#pragma parameter barintensity "          Hum Bar Intensity" 0.0 -1.0 1.0 0.01
#pragma parameter bardir "          Hum Bar Direction" 0.0 0.0 1.0 1.0
#pragma parameter bogus_brightness "[ BRIGHTNESS SETTINGS ]:" 0.0 0.0 1.0 1.0
#pragma parameter glow "          (Magic) Glow Strength" 0.08 -2.0 2.0 0.01
#pragma parameter bloom "          Bloom Strength" 0.0 -2.0 2.0 0.05
#pragma parameter mask_bloom "          Mask Bloom" 0.0 -2.0 2.0 0.05
#pragma parameter bloom_dist "          Bloom Distribution" 0.0 -2.0 3.0 0.05
#pragma parameter halation "          Halation Strength" 0.0 -2.0 2.0 0.025
#pragma parameter bmask1 "          Bloom Mask Strength" 0.0 -1.0 1.0 0.025
#pragma parameter hmask1 "          Halation Mask Strength" 0.35 -1.0 1.0 0.025
#pragma parameter gamma_c "          Gamma correct" 1.0 0.50 2.0 0.025
#pragma parameter gamma_c2 "          Complementary Gamma correct" 1.0 1.0 2.0 0.025
#pragma parameter brightboost "          Bright Boost Dark Pixels" 1.40 0.25 10.0 0.05
#pragma parameter brightboost1 "          Bright Boost Bright Pixels" 1.10 0.25 3.00 0.025
#pragma parameter clips "          Clip Saturated Color Beams" 0.0 -1.0 1.0 0.05
#pragma parameter bogus_scanline "[ SCANLINE OPTIONS ]: " 0.0 0.0 1.0 1.0
#pragma parameter gsl "          Scanline Type" 0.0 -1.0 2.0 1.0
#pragma parameter scanline1 "          Scanline Beam Shape Center" 6.0 -20.0 40.0 0.5
#pragma parameter scanline2 "          Scanline Beam Shape Edges" 8.0 0.0 70.0 1.0 
#pragma parameter beam_min "          Scanline Shape Dark Pixels" 1.20 0.25 10.0 0.05
#pragma parameter beam_max "          Scanline Shape Bright Pixels" 1.00 0.2 3.5 0.025
#pragma parameter tds "          Thinner Dark Scanlines" 0.0 0. 1.0 1.0
#pragma parameter beam_size "          Increased Bright Scanline Beam" 0.60 0.0 1.0 0.05
#pragma parameter scans "          Scanline Saturation / Mask Falloff" 0.50 0.0 6.0 0.10
#pragma parameter scan_falloff "          Scanline Falloff" 1.0 0.10 2.0 0.025
#pragma parameter scangamma "          Scanline Gamma" 2.40 0.5 5.0 0.05
#pragma parameter rolling_scan "          Rolling Scanlines" 0.0 -1.0 1.0 0.01
#pragma parameter no_scanlines "          No-scanline mode" 0.0 0.0 1.5 0.05
#pragma parameter internal_res "          Internal Resolution" 1.0 0.5 8.0 0.10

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

uniform sampler2D HDPass1Texture;
uniform vec2 HDPass1TextureSize;
uniform vec2 HDPass1InputSize;
#define SMP_Pass1(uv) texture(HDPass1Texture, (uv) * (HDPass1InputSize / HDPass1TextureSize))
uniform sampler2D LinearizePassTexture;
uniform vec2 LinearizePassTextureSize;
uniform vec2 LinearizePassInputSize;
#define SMP_LinearizePass(uv) texture(LinearizePassTexture, (uv) * (LinearizePassInputSize / LinearizePassTextureSize))
uniform sampler2D BloomPassTexture;
uniform vec2 BloomPassTextureSize;
uniform vec2 BloomPassInputSize;
#define SMP_BloomPass(uv) texture(BloomPassTexture, (uv) * (BloomPassInputSize / BloomPassTextureSize))
uniform sampler2D PrePassTexture;
uniform vec2 PrePassTextureSize;
uniform vec2 PrePassInputSize;
#define SMP_PrePass(uv) texture(PrePassTexture, (uv) * (PrePassInputSize / PrePassTextureSize))

#define SourceSizeV vec4(InputSize, 1.0 / InputSize)
#define OriginalSizeV vec4(OrigInputSize, 1.0 / OrigInputSize)
#define OutputSizeV vec4(OutputSize, 1.0 / OutputSize)

uniform float interm;
uniform float hiscan;
uniform float bogus_vfiltering;
uniform float VSHARPNESS;
uniform float SIGMA_VER;
uniform float S_SHARP;
uniform float HSHARP;
uniform float MAXS;
uniform float HARNG;
uniform float bogus_screen;
uniform float intres;
uniform float IOS;
uniform float warpX;
uniform float warpY;
uniform float c_shape;
uniform float overscanX;
uniform float overscanY;
uniform float VShift;
uniform float csize;
uniform float bsize1;
uniform float sborder;
uniform float barspeed;
uniform float barintensity;
uniform float bardir;
uniform float bogus_brightness;
uniform float glow;
uniform float bloom;
uniform float mask_bloom;
uniform float bloom_dist;
uniform float halation;
uniform float bmask1;
uniform float hmask1;
uniform float gamma_c;
uniform float gamma_c2;
uniform float brightboost;
uniform float brightboost1;
uniform float clips;
uniform float bogus_scanline;
uniform float gsl;
uniform float scanline1;
uniform float scanline2;
uniform float beam_min;
uniform float beam_max;
uniform float tds;
uniform float beam_size;
uniform float scans;
uniform float scan_falloff;
uniform float scangamma;
uniform float rolling_scan;
uniform float no_scanlines;
uniform float internal_res;

#define scans_d        1.5*scans     // scanline saturation

#define internal_res_d internal_res * (1.0 / (1.0 + hiscan))

#define TEX0 vTexCoord

#define FragCoordV (vTexCoord * OutputSizeV.xy)

#define eps 1e-10 

float st(float x)
{
	return exp2(-10.0*x*x);
} 

 
vec3 sw0(float x, float color, float scanline, vec3 c)
{
	float tmp = mix(beam_min, beam_max, color);
	vec3 sat = mix(vec3(1.0) + scans_d, vec3(1.0), c);
	float ex = x*tmp;
	ex = (gsl > -0.5) ? ex*ex : mix(ex*ex, ex*ex*ex, 0.4);
	return exp2(-scanline*ex*sat);
} 

vec3 sw1(float x, float color, float scanline, vec3 c)
{	
	x = mix (x, beam_min*x, max(x-0.4*color,0.0));
	vec3 sat = mix(vec3(1.0) + scans_d, vec3(1.0), c);	
	float tmp = mix(1.2*beam_min, beam_max, color);
	float ex = x*tmp;
	return exp2(-scanline*ex*ex*sat);
}    

vec3 sw2(float x, float color, float scanline, vec3 c)
{
	float tmp = mix((2.5-0.5*color)*beam_min, beam_max, color);
	vec3 sat = mix(vec3(1.0) + scans_d, vec3(1.0), c);	
	tmp = mix(beam_max, tmp, pow(x, color+0.3));
	float ex = x*tmp;
	return exp2(-scanline*ex*ex*sat);
} 

vec3 gc(vec3 c)
{
	float mc = max(max(c.r,c.g),c.b);
	float mg = pow(mc, 1.0/gamma_c);
	return c * mg/(mc + eps);  
}

vec2 Overscan(vec2 pos, float dx, float dy){
	pos=pos*2.0-1.0;    
	pos*=vec2(dx,dy);
	return pos*0.5+0.5;
}  

vec2 Warp(vec2 pos)
{
	pos  = pos*2.0-1.0;    
	pos  = mix(pos, vec2(pos.x*inversesqrt(1.0-c_shape*pos.y*pos.y), pos.y*inversesqrt(1.0-c_shape*pos.x*pos.x)), vec2(warpX, warpY)/c_shape);
	return pos*0.5 + 0.5;
}

#define invsqrsigma (1.0/(2.0*SIGMA_VER*SIGMA_VER*internal_res_d*internal_res_d))
float gaussian(float x)
{
	return exp(-x*x*invsqrsigma);
} 

vec3 v_resample (vec2 tex0, vec4 Size) {

	float f = fract(Size.y * tex0.y);
	f = 0.5 - f;
	vec2 tex = tex0;
	tex.y = floor(Size.y * tex.y)*Size.w + 0.5*Size.w;
	vec3 color = vec3(0.0);
	vec2 dy  = vec2(0.0, Size.w);

	float w = 0.0;
	float wsum = 0.0;
	vec3 pixel;

	vec3 cmax = vec3(0.0);
	vec3 cmin = vec3(1.0);
	float vsharpness = max(VSHARPNESS*internal_res_d, 0.6);
	float sharp = gaussian(vsharpness) * S_SHARP;
	float maxsharp = MAXS;
	float FPR = vsharpness;
	float FPRi = 1.0/vsharpness;
	float fpx = 0.0;

	float LOOPSIZE = ceil(2.0*FPR);
	
	float n = -LOOPSIZE;
	
	do
	{
		pixel  = SMP_Pass1( tex + n*dy).rgb;

		w = gaussian(n+f) - sharp;
		fpx = (abs(n+f)-FPR)*FPRi;
		if (w < 0.0) w = max(w, mix(-maxsharp, 0.0, pow(clamp(fpx,0.0,1.0), HSHARP)));
		else { cmax = max(cmax, pixel); cmin = min(cmin, pixel); }

		color = color + w * pixel;
		wsum  = wsum + w;

		n = n + 1.0;
			
	} while (n <= LOOPSIZE);

	color = color / wsum;

	color = clamp(mix(clamp(color, cmin, cmax), color, HARNG), 0.0, 1.0);

	return color; 
}

vec3 plant (vec3 tar, float r)
{
	float t = max(max(tar.r,tar.g),tar.b) + 0.00001;
	return tar * r / t;
}

void main()
{
	vec2 prescalex = vec2(LinearizePassInputSize) / OriginalSizeV.xy;
	
	vec4 SourceSize = vec4(SourceSizeV.x, OriginalSizeV.y, SourceSizeV.z, OriginalSizeV.w);
	float gamma_in = 1.0/SMP_LinearizePass( vec2(0.25,0.25)).a;
	float intera = SMP_LinearizePass( vec2(0.75,0.25)).a;
	bool hscan = (hiscan > 0.5);
	bool inter6 = (intera < 0.35 && interm == 5.0);
	bool interb  = (((intera < 0.35 && !inter6) || (no_scanlines > 0.025)) && !hscan);
	bool vgascan = ((abs(intera-0.5) < 0.05) && (no_scanlines == 0.0));
	
	float SourceY = SourceSize.y;
	float sy = 1.0;
	if (intres == 1.0) sy = max(round(SourceY/224.0),1.0);
	if (intres > 0.25 && intres != 1.0) sy = intres;
	if (inter6) sy*=2.0;
	
	// VGA Scan Mode
	if (vgascan) sy = 0.5; else if (abs(intera-0.75) < 0.05) sy = 1.0;	
	
	SourceSize*=vec4(1.0, 1.0/sy, 1.0, sy);

	// Calculating texel coordinates
   
	vec2 texcoord = TEX0.xy;

	if (IOS > 0.0 && !interb){
		vec2 ofactor = OutputSizeV.xy/OriginalSizeV.xy;
		vec2 intfactor = (IOS < 2.5) ? floor(ofactor) : ceil(ofactor);
		vec2 diff = ofactor/intfactor;
		float scan = diff.y;
		texcoord = Overscan(texcoord, scan, scan);
		if (IOS == 1.0 || IOS == 3.0) texcoord = vec2(TEX0.x, texcoord.y);
	}

	texcoord.y = texcoord.y - VShift*OriginalSizeV.w;
	texcoord = Overscan(texcoord, (OriginalSizeV.x - overscanX)/OriginalSizeV.x, (OriginalSizeV.y - overscanY)/OriginalSizeV.y);
	
	vec2 pos  = Warp(texcoord);

	float ii = float(inter6)*(floor(mod(float(FrameCount), 2.0)));

	float coffset = 0.5 + 0.5*ii;
	
	vec2 ps = SourceSize.zw;
	float OGL2Pos = pos.y * SourceSize.y - coffset;
	float f = fract(OGL2Pos);
	
	vec2 dx = vec2(ps.x,0.0);
	vec2 dy = vec2(0.0, ps.y);
   
	// Reading the texels

	vec2 pC4;
	
	pC4.y = floor(OGL2Pos) * ps.y + 0.5*ps.y; pC4.y = pC4.y + float(inter6)*0.25*dy.y;
	pC4.x = pos.x;

	if ((intres == 0.5 && prescalex.y < 1.5) || vgascan) pC4.y = floor(pC4.y * OriginalSizeV.y)*OriginalSizeV.w + 0.5*OriginalSizeV.w;
	if (interb && no_scanlines > 0.025) pC4.y = pC4.y + smoothstep(0.40-0.5*no_scanlines, 0.60 + 0.5*no_scanlines, f)*SourceSize.w;
	
	vec3 color1 = SMP_Pass1( pC4      ).rgb;
	vec3 scolor1 = 	SMP_Pass1( pC4      ).aaa;

	float prescaley = float(LinearizePassInputSize.y) / OriginalSizeV.y;	
	
	if (interb && no_scanlines < 0.05 || hscan && vgascan || hscan) color1 = v_resample(pos, SourceSize * vec4(1.0, prescaley, 1.0, 1.0/prescaley));
	
	color1 = pow(color1, vec3(scangamma/gamma_in));
	
	pC4+=dy;

	if ((intres == 0.5 && prescalex.y < 1.5) || vgascan) pC4.y = floor((pos.y + 0.33*dy.y) * OriginalSizeV.y)*OriginalSizeV.w + 0.5*OriginalSizeV.w;
	
	vec3 color2 = SMP_Pass1( pC4      ).rgb;
	vec3 scolor2 = 	SMP_Pass1( pC4      ).aaa;
	
	color2 = pow(color2, vec3(scangamma/gamma_in));
	
	// calculating scanlines

	vec3 ctmp = color1; float w3 = 1.0; vec3 color = color1;
	vec3 one = vec3(1.0);

	if (hscan) { color2 = color1; scolor2 = scolor1; }

if (!interb || hscan)
{	
	float shape1 = mix(scanline1, scanline2, f);
	float shape2 = mix(scanline1, scanline2, 1.0-f);
	
	float wt1 = st(f);
	float wt2 = st(1.0-f);

	vec3 color00 = color1*wt1 + color2*wt2;
	vec3 scolor0 = scolor1*wt1 + scolor2*wt2;
	
	ctmp = color00/(wt1+wt2);
	vec3 sctmp = max(scolor0/(wt1+wt2), ctmp);
	
	vec3 w1, w2;

	if (abs(rolling_scan) > 0.005) 
	{ 
		color1 = ctmp; color2 = ctmp;
		scolor1 = sctmp; scolor2 = sctmp;
	}
	
	vec3 cref1 = mix(sctmp, scolor1, beam_size); float creff1 = pow(max(max(cref1.r,cref1.g),cref1.b), scan_falloff);
	vec3 cref2 = mix(sctmp, scolor2, beam_size); float creff2 = pow(max(max(cref2.r,cref2.g),cref2.b), scan_falloff);

	if (tds > 0.5) { shape1 = mix(scanline2, shape1, creff1); shape2 = mix(scanline2, shape2, creff2); }

	float scanpix = OriginalSizeV.y/OutputSizeV.y;
	float f1 = fract(f - rolling_scan*float(FrameCount)*scanpix);
	float f2 = 1.0 - f1;

	float mc1 = max(max(color1.r,color1.g),color1.b) + eps;
	float mc2 = max(max(color2.r,color2.g),color2.b) + eps;
	
	cref1 = color1 / mc1;
	cref2 = color2 / mc2;

	if (gsl <  0.5) { w1 = sw0(f1,creff1,shape1,cref1); w2 = sw0(f2,creff2,shape2,cref2);} else
	if (gsl == 1.0) { w1 = sw1(f1,creff1,shape1,cref1); w2 = sw1(f2,creff2,shape2,cref2);} else
	                { w1 = sw2(f1,creff1,shape1,cref1); w2 = sw2(f2,creff2,shape2,cref2);}

	vec3 w3 = w1+w2;
	float wf1 = max(max(w3.r,w3.g),w3.b);
	if (wf1 > 1.0) {wf1 = 1.0/wf1; w1*=wf1, w2*=wf1;}

	if (abs(clips) > 0.005)
	{
		sy = mc1; one = (clips > 0.0) ? w1 : vec3(1.0);
		float sat = 1.0001-min(min(cref1.r,cref1.g),cref1.b);
		color1 = mix(color1, plant(pow(color1, vec3(0.70)-0.325*sat),sy), pow(sat,0.3333)*one*abs(clips));
		sy = mc2; one = (clips > 0.0) ? w2 : vec3(1.0);
		sat =       1.0001-min(min(cref2.r,cref2.g),cref2.b);
		color2 = mix(color2, plant(pow(color2, vec3(0.70)-0.325*sat),sy), pow(sat,0.3333)*one*abs(clips));
	}	
	
	color = (gc(color1)*w1 + gc(color2)*w2);

	color = min(color, 1.0);
}
	
	if (interb) 
	{
		color = gc(color1);
	}

	float colmx = max(max(ctmp.r,ctmp.g),ctmp.b);

	color = pow( color, vec3(gamma_in/scangamma) );
  
	FragColor = vec4(color, colmx);
}

#endif
