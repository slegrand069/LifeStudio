#!/usr/bin/env python3
"""Build the bundled LifeStudio emoji catalog from Unicode and CLDR source data."""
from __future__ import annotations
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "tools" / "emoji-data"
OUT = ROOT / "app" / "src" / "main" / "assets" / "emoji" / "catalog_fr.json"
GROUPS = {
    "Smileys & Emotion": "Visages et émotions",
    "People & Body": "Personnes et gestes",
    "Animals & Nature": "Animaux et nature",
    "Food & Drink": "Alimentation et boissons",
    "Activities": "Activités",
    "Travel & Places": "Voyages et lieux",
    "Objects": "Objets",
    "Symbols": "Symboles",
    "Flags": "Drapeaux",
}
annotations = json.loads((DATA / "cldr-fr-49.0.0.json").read_text(encoding="utf-8"))["annotations"]["annotations"]
entries = []
group = None
for line in (DATA / "emoji-test-18.0.txt").read_text(encoding="utf-8").splitlines():
    if line.startswith("# group: "):
        group = GROUPS.get(line.removeprefix("# group: "))
        continue
    if not line or line.startswith("#") or ";" not in line or group is None:
        continue
    codes, rest = line.split(";", 1)
    qualification, comment = rest.split("#", 1)
    if qualification.strip() != "fully-qualified":
        continue
    emoji = "".join(chr(int(cp, 16)) for cp in codes.split())
    parts = comment.strip().split(maxsplit=1)
    fallback = parts[1] if len(parts) == 2 else "emoji"
    fallback = re.sub(r"^E[0-9.]+\s+", "", fallback).split(":")[0].strip()
    record = annotations.get(emoji, {})
    name = (record.get("tts") or [fallback])[0]
    keywords = [word for word in record.get("default", []) if word != name]
    if not keywords:
        keywords = [fallback]
    entries.append({"emoji": emoji, "name": name, "keywords": keywords, "group": group})
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps({"unicodeVersion": "18.0", "cldrVersion": "49.0.0", "locale": "fr", "entries": entries}, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
print(f"{len(entries)} qualified sequences -> {OUT}")
