#!/usr/bin/env python3
"""Check literal Compose route names and navigation parent targets. Not an Android UI test."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
src = ROOT / "app/src/main/java/ru/amen/telegram"
main = (src / "MainActivity.kt").read_text(encoding="utf-8")
layout = (src / "LayoutPolicy.kt").read_text(encoding="utf-8")
pages = set()
for match in re.finditer(r'^\s*((?:"[^"]+"\s*,\s*)*"[^"]+")\s*->ScreenContent\s*\{', main, re.M):
    pages.update(re.findall(r'"([^"]+)"', match.group(1)))
targets = set(re.findall(r'\bnav\("([^"]+)"\)', main))
parent_section = layout.split("fun parent(", 1)[1].split("fun tab(", 1)[0]
parents = set(re.findall(r'->\s*"([^"]+)"', parent_section))
missing = (targets | parents) - pages
if missing:
    raise SystemExit("Unknown navigation routes: " + ", ".join(sorted(missing)))
print(f"Navigation static check OK: {len(pages)} pages, {len(targets)} literal targets, {len(parents)} parent destinations.")
