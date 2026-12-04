#!/usr/bin/env python3
"""Keep translucent colors in the theme and translations in sync."""
from pathlib import Path
import re
import xml.etree.ElementTree as xml

base = Path(__file__).resolve().parents[1] / "app/src/main"
ui = base / "java/de/umstieg/launcher/ui"
for path in ui.rglob("*.kt"):
    if "theme" in path.relative_to(ui).parts:
        continue
    for number, line in enumerate(path.read_text().splitlines(), 1):
        if re.search(r"Color\(\s*0x(?!ff)[0-9a-f]{8}\b", line, re.IGNORECASE):
            raise SystemExit(f"{path.name}:{number}: move translucent color into the theme")


def resources(folder):
    result = {}
    for path in sorted(folder.glob("*.xml")):
        for item in xml.parse(path).getroot():
            if item.tag not in {"string", "plurals", "string-array"} or item.get("translatable") == "false":
                continue
            parts = list(item) if item.tag in {"plurals", "string-array"} else [item]
            for index, part in enumerate(parts):
                key = (item.attrib["name"], part.get("quantity", str(index)))
                if key in result:
                    raise SystemExit(f"{path}: duplicate translation: {key}")
                result[key] = sorted(re.findall(r"%(?:\d+\$)?[sd%]", "".join(part.itertext())))
    return result


for module in ("app", "extras"):
    res = Path(__file__).resolve().parents[1] / module / "src/main/res"
    de, en = resources(res / "values"), resources(res / "values-en")
    errors = sorted(key for key in de.keys() | en.keys() if de.get(key) != en.get(key))
    if errors:
        raise SystemExit(f"{module}: missing strings or mismatched format arguments: {errors}")
    print(f"Checked {len(de)} translations in {module}.")
print("Checked UI color literals.")
