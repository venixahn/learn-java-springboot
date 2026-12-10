#!/usr/bin/env python3
"""Add or refresh the prev/next navigation bars in every lesson.

Reads the lesson order from lectures/ROADMAP.md. Ticked lessons that have a
link (e.g. part-1-core-java/01-....md) get nav bars; links are made relative to
each lesson's own folder, so they work across part folders. Safe to re-run: the bars sit between <!-- nav --> markers.
Usage: python3 tools/update-nav.py
"""
import os
import re
from pathlib import Path

LECTURES = Path(__file__).resolve().parent.parent / "lectures"
ITEM = re.compile(r"^- \[[ x]\] (?:\[(?P<title>[^\]]+)\]\((?P<file>[^)]+)\)|(?P<plain>.+))$")
NAV = re.compile(r"<!-- nav -->.*?<!-- /nav -->\n", re.S)

entries = []  # (title, file or None)
for line in (LECTURES / "ROADMAP.md").read_text().splitlines():
    m = ITEM.match(line)
    if m:
        entries.append((m["title"], m["file"]) if m["file"] else (m["plain"], None))

def bar(i):
    here = os.path.dirname(entries[i][1])
    rel = lambda target: os.path.relpath(target, here or ".")
    prev = entries[i - 1] if i > 0 else None
    nxt = entries[i + 1] if i + 1 < len(entries) else None
    left = f"[← {prev[0]}]({rel(prev[1])})" if prev else "← Start"
    if nxt and nxt[1]:
        right = f"[{nxt[0]} →]({rel(nxt[1])})"
    elif nxt:
        right = f"{nxt[0]} (coming soon) →"
    else:
        right = "The end 🎉"
    return f"<!-- nav -->\n{left} · [📋 Roadmap]({rel('ROADMAP.md')}) · {right}\n<!-- /nav -->\n"

for i, (title, file) in enumerate(entries):
    if not file:
        continue
    path = LECTURES / file
    text = NAV.sub("", path.read_text())
    text = re.sub(r"\n+---\n+\Z", "\n", text)        # drop old bottom rule
    lines = text.rstrip("\n").split("\n")
    nav = bar(i)
    # top: right after the "# NN — Title" line
    assert lines[0].startswith("# "), file
    body = "\n".join(lines[1:]).lstrip("\n")
    text = f"{lines[0]}\n\n{nav}\n{body}\n\n---\n\n{nav}"
    path.write_text(text)
    print("nav:", file)
