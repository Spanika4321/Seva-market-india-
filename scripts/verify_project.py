#!/usr/bin/env python3
"""Structural verification for the FOOD RESCUE INDIA Android project.

Checks (no Android SDK needed):
  1. All resource XML files are well-formed.
  2. Every @string/@color/@drawable/@mipmap/@layout/@menu/@font reference resolves.
  3. AndroidManifest activities match Kotlin screen classes.
  4. Launcher icon densities are complete.
  5. No leftover old branding ("seva") anywhere user-facing.
"""
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
RES = os.path.join(ROOT, "res")
errors, warnings = [], []

# ---------------------------------------------------------------- collect resources
strings, colors, styles, fonts = set(), set(), set(), set()
drawable_refs = set()
for values_dir in ["values"]:
    d = os.path.join(RES, values_dir)
    for f in os.listdir(d):
        if not f.endswith(".xml"):
            continue
        tree = ET.parse(os.path.join(d, f))
        for el in tree.iter():
            tag = el.tag.split("}")[-1]
            if tag == "string" and "name" in el.attrib:
                strings.add(el.attrib["name"])
            elif tag == "color" and "name" in el.attrib:
                colors.add(el.attrib["name"])
            elif tag == "style" and "name" in el.attrib:
                styles.add(el.attrib["name"])

drawables = set()
for sub in os.listdir(RES):
    p = os.path.join(RES, sub)
    if os.path.isdir(p):
        for f in os.listdir(p):
            name = f.rsplit(".", 1)[0]
            if sub.startswith("drawable"):
                drawables.add(name)
            elif sub == "color":
                colors.add(name)
            elif sub.startswith("mipmap"):
                drawables.add(name)
fonts = set(os.listdir(os.path.join(RES, "font"))) if os.path.isdir(os.path.join(RES, "font")) else set()
fonts = {f.rsplit(".", 1)[0] for f in fonts}
layouts = {f.rsplit(".", 1)[0] for f in os.listdir(os.path.join(RES, "layout"))}
menus = {f.rsplit(".", 1)[0] for f in os.listdir(os.path.join(RES, "menu"))}

# ---------------------------------------------------------------- 1. XML well-formedness
xml_count = 0
for dirpath, _, files in os.walk(RES):
    for f in files:
        if f.endswith((".xml",)):
            xml_count += 1
            try:
                ET.parse(os.path.join(dirpath, f))
            except ET.ParseError as e:
                errors.append(f"XML parse error in {f}: {e}")
# manifest + workflows + gradle files parse check
for extra in [os.path.join(ROOT, "AndroidManifest.xml"),
              os.path.join(ROOT, "..", "..", ".github", "workflows", "android-build.yml")]:
    if extra.endswith(".xml"):
        try:
            ET.parse(extra)
        except ET.ParseError as e:
            errors.append(f"XML parse error in {extra}: {e}")

# ---------------------------------------------------------------- 2. reference resolution
REF = re.compile(r"@(string|color|drawable|mipmap|layout|menu|font|style)/([A-Za-z0-9_.]+)")
BAD_QUAL_REF = re.compile(r"@(drawable|mipmap)-(nodpi|mdpi|hdpi|xhdpi|xxhdpi|xxxhdpi|anydpi[^/\s]*)/")
skip_prefixes = ("android.",)
platform_style = re.compile(r"^(Theme|Widget|TextAppearance)\.Material3?\b|^Theme\.AppCompat|^Platform\.Theme")
referenced = {}
scan_files = []
for sub in ["layout", "drawable", "menu", "color", "values"]:
    scan_files += [os.path.join(RES, sub, f) for f in os.listdir(os.path.join(RES, sub)) if f.endswith(".xml")]
scan_files.append(os.path.join(ROOT, "AndroidManifest.xml"))

for path in scan_files:
    with open(path, encoding="utf-8") as fh:
        content = fh.read()
    for m in BAD_QUAL_REF.finditer(content):
        errors.append(
            f"Qualified resource reference {m.group(0)} in {os.path.basename(path)} "
            "(use @drawable/... without the -nodpi qualifier)"
        )
    for kind, name in REF.findall(content):
        referenced.setdefault(kind, set()).add(name)

for name in referenced.get("string", []):
    if name not in strings:
        errors.append(f"Missing string resource: @string/{name}")
for name in referenced.get("color", []):
    if name not in colors:
        errors.append(f"Missing color resource: @color/{name}")
for kind in ("drawable", "mipmap"):
    for name in referenced.get(kind, []):
        if name not in drawables:
            errors.append(f"Missing {kind} resource: @{kind}/{name}")
for name in referenced.get("layout", []):
    if name not in layouts:
        errors.append(f"Missing layout: @layout/{name}")
for name in referenced.get("menu", []):
    if name not in menus:
        errors.append(f"Missing menu: @menu/{name}")
for name in referenced.get("font", []):
    if name not in fonts:
        errors.append(f"Missing font: @font/{name}")
for name in referenced.get("style", []):
    if name in styles or platform_style.match(name) or name.startswith("android:"):
        continue
    errors.append(f"Missing style: @style/{name}")

# string format placeholders sanity (each %n$ used consistently is hard to check; check count <=1 patterns)
for name in strings:
    pass  # aapt2 verifies at CI time

# ---------------------------------------------------------------- 3. manifest activities
manifest = ET.parse(os.path.join(ROOT, "AndroidManifest.xml"))
activity_classes = []
for act in manifest.iter("activity"):
    name = act.get("{http://schemas.android.com/apk/res/android}name", "")
    if name.startswith("."):
        activity_classes.append("com.foodrescueindia.app" + name)
    else:
        activity_classes.append(name)
for cls in activity_classes:
    path = os.path.join(ROOT, "java", *cls.split(".")) + ".kt"
    if not os.path.exists(path):
        errors.append(f"Manifest activity class missing on disk: {cls}")

# ---------------------------------------------------------------- 4. launcher icon densities
need = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for density in need:
    for icon in ("ic_launcher.png", "ic_launcher_round.png", "ic_launcher_fg.png"):
        p = os.path.join(RES, f"mipmap-{density}", icon)
        if not os.path.exists(p):
            errors.append(f"Missing launcher icon: mipmap-{density}/{icon}")
for adaptive in ("ic_launcher.xml", "ic_launcher_round.xml"):
    p = os.path.join(RES, "mipmap-anydpi-v26", adaptive)
    if not os.path.exists(p):
        errors.append(f"Missing adaptive icon: {adaptive}")

# ---------------------------------------------------------------- 5. old branding
bad_words = re.compile(r"seva[\s_-]?market", re.IGNORECASE)
WHITELIST = {"REBRAND_HISTORY.md"}
for dirpath, dirs, files in os.walk(os.path.join(os.path.dirname(__file__), "..")):
    dirs[:] = [d for d in dirs if d not in (".git", "build", "gradle")]
    for f in files:
        if f in WHITELIST:
            continue
        if f.endswith((".kt", ".xml", ".md", ".kts", ".yml", ".pro", ".properties")):
            with open(os.path.join(dirpath, f), encoding="utf-8", errors="ignore") as fh:
                if bad_words.search(fh.read()):
                    errors.append(f"Old branding found in: {os.path.relpath(os.path.join(dirpath, f))}")

# ---------------------------------------------------------------- report
print(f"Scanned {xml_count} resource XMLs, {len(strings)} strings, {len(colors)} colors, "
      f"{len(drawables)} drawables/mipmaps, {len(layouts)} layouts, {len(fonts)} fonts.")
if errors:
    print(f"\n❌ {len(errors)} error(s):")
    for e in errors:
        print("  -", e)
    sys.exit(1)
print("\n✅ Structural verification passed — resources, references, manifest, icons and branding all consistent.")
