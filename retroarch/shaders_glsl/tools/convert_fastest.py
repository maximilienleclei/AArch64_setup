#!/usr/bin/env python3
"""Convert the crt-guest-advanced-fastest slang passes (crt/shaders/guest/fast)
to RetroArch's legacy GLSL format, for the Philips 27PS55 settings.
Adapted from the hd converter (shaders_glsl/tools/convert.py).

Usage: convert.py <slang-shaders root> <output dir>
"""
import os
import re
import shutil
import sys

SRC = sys.argv[1]
OUT = sys.argv[2]
HD = os.path.join(SRC, "crt/shaders/guest/fast")
LUTDIR = os.path.join(SRC, "crt/shaders/guest/advanced/lut")

# slang alias -> GLSL alias.  "Pass1" can't stay: RetroArch's GLSL backend
# names the first pass's output Pass1Texture already.
ALIAS = {}

# Feedback samplers: slang name -> RetroArch GLSL frame base.
# - Pass2Feedback (the last pass's previous output): the GL driver's one
#   feedback pass ("feedback_pass = 4"), read as FeedbackTexture.
# - PerfPassFeedback (pass 0's previous output, whose rgb is the previous
#   core frame): the previous core frame itself, PrevTexture (the GL driver
#   has only one feedback pass).
SPECIAL = {"Pass2Feedback": "Feedback", "PerfPassFeedback": "Prev"}

# Built-in sizes: slang name -> GLSL expression (vec4 size, 1/size).
def size4(v):
    return f"vec4({v}, 1.0 / {v})"

SIZES = {
    "SourceSize": size4("InputSize"),
    "OriginalSize": size4("OrigInputSize"),
    "OutputSize": size4("OutputSize"),
    "LinearizePassSize": size4("LinearizePassInputSize"),
}

LICENSE_RE = re.compile(r"/\*.*?\*/", re.S)


def strip_block(text, kind):
    """Remove the push-constant or UBO block, return (text, members)."""
    m = re.search(r"layout\s*\(([^)]*)\)\s*uniform\s+\w+\s*\{(.*?)\}\s*(\w+)\s*;",
                  text, re.S)
    members = []
    while m:
        body = m.group(2)
        for decl in body.split(";"):
            decl = decl.strip()
            if not decl:
                continue
            parts = decl.split(None, 1)
            members += [n.strip() for n in parts[1].split(",")]
        text = text[:m.start()] + text[m.end():]
        m = re.search(r"layout\s*\(([^)]*)\)\s*uniform\s+\w+\s*\{(.*?)\}\s*(\w+)\s*;",
                      text, re.S)
    return text, members


def scalar_swizzles(text):
    # 1.0.xxx -> vec3(1.0); identifier.xx on scalars handled per file
    def rep(m):
        n = len(m.group(2))
        return f"vec{n}({m.group(1)})"
    return re.sub(r"(?<![\w.])(\d+\.\d*)\.(x{2,4})\b", rep, text)


def convert(slang, out_name, desc, patches=(), drop_samplers=()):
    text = open(os.path.join(HD, slang)).read()
    text = text.replace("\r\n", "\n")
    text = re.sub(r"^#version 450\s*\n", "", text)
    licenses = LICENSE_RE.findall(text.split("layout(")[0])
    text, _members = strip_block(text, "push")

    common, rest = text.split("#pragma stage vertex", 1)
    vertex, fragment = rest.split("#pragma stage fragment", 1)
    for lic in licenses:
        common = common.replace(lic, "", 1)

    pragmas = re.findall(r"^#pragma parameter.*$", common + fragment, re.M)
    pnames = [re.match(r"#pragma parameter\s+(\w+)", p).group(1) for p in pragmas]
    common = re.sub(r"^#pragma parameter.*\n?", "", common, flags=re.M)
    fragment = re.sub(r"^#pragma parameter.*\n?", "", fragment, flags=re.M)

    # ---- vertex -------------------------------------------------------
    m = re.search(r"void main\(\)\s*\{(.*?)\}", vertex, re.S)
    vbody = m.group(1)
    vbody = vbody.replace("global.MVP * Position", "MVPMatrix * VertexCoord")
    vbody = re.sub(r"vTexCoord\s*=\s*TexCoord",
                   "vTexCoord = TexCoord.xy * (TextureSize / InputSize)", vbody)
    assert "* Position" not in vbody and "global." not in vbody, vbody

    # ---- fragment -----------------------------------------------------
    body = common + "\n" + fragment
    body = re.sub(r"^layout\(location = 0\) in vec2 vTexCoord;\n", "", body, flags=re.M)
    body = re.sub(r"^layout\(location = 0\) out vec4 FragColor;\n", "", body, flags=re.M)
    samplers = re.findall(r"^layout\([^)]*\) uniform sampler2D (\w+);", body, re.M)
    body = re.sub(r"^layout\([^)]*\) uniform sampler2D \w+;\n", "", body, flags=re.M)
    body = re.sub(r"^#define COMPAT_TEXTURE\(c,d\) texture\(c,d\)\n", "", body, flags=re.M)
    samplers = [s for s in samplers if s not in drop_samplers]

    for old, new in patches:
        if old not in body:
            raise SystemExit(f"{slang}: patch target not found: {old!r}")
        body = body.replace(old, new)

    for s in samplers + list(drop_samplers):
        body = body.replace(f"COMPAT_TEXTURE({s},", f"SMP_{s}(")
        body = body.replace(f"COMPAT_TEXTURE({s} ,", f"SMP_{s}(")
        body = re.sub(rf"(?<![\w])texture\({s},", f"SMP_{s}(", body)
        body = re.sub(rf"textureSize\({s},\s*0\)", f"{ALIAS.get(s, s)}InputSize", body)
    assert "COMPAT_TEXTURE" not in body and "texture(" not in body, slang
    assert "textureSize" not in body, slang

    # params.X / global.X
    def member(m):
        n = m.group(2)
        if n in SIZES:
            return n + "V"
        if n == "FrameCount":
            return "FrameCount"
        return n
    used = set(re.findall(r"\b(?:params|global)\.(\w+)", body))
    body = re.sub(r"\b(params|global)\.(\w+)", member, body)
    # macros redefining a size: '#define OutputSize OutputSizeV' -> drop,
    # and use the V names everywhere
    dropped = re.findall(r"^#define\s+(\w+)\s+\1V\b.*$", body, flags=re.M)
    body = re.sub(r"^#define\s+(\w+)\s+\1V\b.*\n", "", body, flags=re.M)
    for n in dropped:
        body = re.sub(rf"(?<![\w.]){n}\b(?!V)", n + "V", body)
    body = body.replace("#define gl_FragCoord", "#define FragCoordV")
    body = re.sub(r"\bgl_FragCoord\b", "FragCoordV", body)
    # self-referential '#define X X'
    body = re.sub(r"^#define\s+(\w+)\s+\1\b[ \t]*(//.*)?\n", "", body, flags=re.M)

    params = [p for p in dict.fromkeys(pnames + sorted(used))
              if p not in SIZES and p not in ("FrameCount", "MVP")]

    # A macro or global float whose name is a parameter and whose value uses
    # the parameter: rename it, the uniform keeps the parameter's name.
    derived = {}
    for n in params:
        dm = re.search(rf"^#define\s+{n}\b(.*)$", body, re.M)
        gm = re.search(rf"^float\s+{n}\s*=\s*(.*);\s*$", body, re.M)
        if dm and re.search(rf"\b{n}\b", dm.group(1)):
            derived[n] = (dm, "#define")
        elif gm:
            derived[n] = (gm, "float")
        elif dm:
            raise SystemExit(f"{slang}: macro {n} hides a parameter")
    for n, (m, kind) in derived.items():
        new = n + "_d"
        if kind == "#define":
            m = re.search(rf"^#define\s+{n}\b(.*)$", body, re.M)
        else:
            m = re.search(rf"^float\s+{n}\s*=\s*(.*);\s*$", body, re.M)
        start, end = m.span()
        head, line, tail = body[:start], body[start:end], body[end:]
        if kind == "#define":
            line = f"#define {new}{m.group(1)}"
        else:
            line = f"#define {new} ({m.group(1)})"
        head = re.sub(rf"\b{n}\b", new, head)  # nothing should use it before
        tail = re.sub(rf"\b{n}\b", new, tail)
        body = head + line + tail

    # Other global floats with non-constant initialisers (not allowed in
    # GLSL ES): turn them into macros.
    for m in list(re.finditer(r"^float\s+(\w+)\s*=\s*(.*);\s*$", body, re.M)):
        n = m.group(1)
        body = body.replace(m.group(0), f"#define {n} ({m.group(2)})", 1)

    body = scalar_swizzles(body)
    body = re.sub(r"\n{3,}", "\n\n", body).strip("\n")

    # ---- assemble -----------------------------------------------------
    hdr = []
    hdr.append("#version 130")
    hdr.append("")
    hdr.append(f"// {desc}")
    hdr.append(f"// GLSL port of shaders_slang/crt/shaders/guest/fast/{slang}")
    hdr.append("// (RetroArch GLSL format: '#version 130' becomes '#version 300 es' on GLES 3).")
    for lic in licenses:
        hdr.append("")
        hdr.append(lic.strip())
    hdr.append("")
    hdr += pragmas
    hdr.append("")
    hdr.append("#ifdef GL_ES")
    hdr.append("precision highp float;")
    hdr.append("precision highp int;")
    hdr.append("#endif")
    hdr.append("")
    hdr.append("uniform vec2 TextureSize;")
    hdr.append("uniform vec2 InputSize;")
    hdr.append("uniform vec2 OutputSize;")
    hdr.append("")
    hdr.append("#if defined(VERTEX)")
    hdr.append("")
    hdr.append("in vec4 VertexCoord;")
    hdr.append("in vec4 TexCoord;")
    hdr.append("out vec2 vTexCoord;")
    hdr.append("uniform mat4 MVPMatrix;")
    hdr.append("")
    hdr.append("// vTexCoord: 0..1 over the input image, as in slang (the GL driver's")
    hdr.append("// textures are larger than the image they hold).")
    hdr.append("void main()")
    hdr.append("{" + vbody.rstrip() + "\n}")
    hdr.append("")
    hdr.append("#elif defined(FRAGMENT)")
    hdr.append("")
    hdr.append("in vec2 vTexCoord;")
    hdr.append("out vec4 FragColor;")
    hdr.append("uniform int FrameCount;")
    hdr.append("uniform vec2 OrigInputSize;")
    hdr.append("")
    for s in samplers:
        if s.startswith("SamplerLUT"):
            hdr.append(f"uniform sampler2D {s};")
            hdr.append(f"#define SMP_{s}(uv) texture({s}, uv)")
        elif s in SPECIAL:
            a = SPECIAL[s]
            hdr.append(f"uniform sampler2D {a}Texture;")
            hdr.append(f"uniform vec2 {a}TextureSize;")
            hdr.append(f"uniform vec2 {a}InputSize;")
            hdr.append(f"#define SMP_{s}(uv) texture({a}Texture, (uv) * ({a}InputSize / {a}TextureSize))")
        elif s == "Source":
            hdr.append("uniform sampler2D Texture;")
            hdr.append("#define SMP_Source(uv) texture(Texture, (uv) * (InputSize / TextureSize))")
        else:
            a = ALIAS.get(s, s)
            hdr.append(f"uniform sampler2D {a}Texture;")
            hdr.append(f"uniform vec2 {a}TextureSize;")
            hdr.append(f"uniform vec2 {a}InputSize;")
            hdr.append(f"#define SMP_{s}(uv) texture({a}Texture, (uv) * ({a}InputSize / {a}TextureSize))")
    hdr.append("")
    for n, e in SIZES.items():
        if re.search(rf"\b{n}V\b", body):
            hdr.append(f"#define {n}V {e}")
    hdr.append("")
    for p in params:
        hdr.append(f"uniform float {p};")
    hdr.append("")
    src = "\n".join(hdr) + "\n" + body + "\n\n#endif\n"
    os.makedirs(os.path.join(OUT, "shaders"), exist_ok=True)
    with open(os.path.join(OUT, "shaders", out_name), "w") as f:
        f.write(src)


# --- the passes ---------------------------------------------------------

convert("perf-pass.slang", "perf-pass.glsl",
        "Pass 0 (alias PerfPass): the core's frame, alpha 1 where its rows are unchanged"
        " since the last frame (the last pass then keeps its previous output there)."
        " The previous frame is PrevTexture (slang: this pass's own feedback, whose rgb is"
        " the same previous frame).")
convert("pre-shadersf.slang", "pre-shadersf.glsl",
        "Color pre-processing (LUT, color temperature, saturation, ...; alias PrePassDontChange).",
        patches=[# From the mpv port, needed on the GLES devices: no zero vector
                 # into normalize() (black pixels turned NaN there).
                 ("res.rgb = fix_lut (res.rgb, imgColor.rgb);",
                  "res.rgb = fix_lut (max(res.rgb, vec3(0.0001)), max(imgColor.rgb, vec3(0.0001))); // GLES: as the mpv port")])
convert("linearizef.slang", "linearizef.glsl", "Linearize and interlacing (alias LinearizePass).")
convert("crt-guest-advanced-pass1f.slang", "crt-guest-advanced-pass1f.glsl",
        "Horizontal filtering.")
convert("crt-guest-advanced-pass2f.slang", "crt-guest-advanced-pass2f.glsl",
        "Scanlines, mask, halation, curvature and corners (last pass; slang alias Pass2,"
        " its feedback is the GL driver's feedback pass, FeedbackTexture).")

os.makedirs(os.path.join(OUT, "lut"), exist_ok=True)
for f in ("trinitron-lut.png", "inv-trinitron-lut.png", "nec-lut.png", "ntsc-lut.png"):
    shutil.copy(os.path.join(LUTDIR, f), os.path.join(OUT, "lut", f))
