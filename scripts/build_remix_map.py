#!/usr/bin/env python3
"""Extract Remix Icon CSS class/codepoint pairs into a tiny Android asset map."""
import re
import sys
from pathlib import Path

if len(sys.argv) != 3:
    raise SystemExit("usage: build_remix_map.py remixicon.css output.txt")
css = Path(sys.argv[1]).read_text(encoding="utf-8")
# The package's generated CSS has entries like .ri-home-line:before { content: "\\ee2b"; }
pattern = re.compile(r"\.ri-([a-z0-9-]+):before\s*\{\s*content:\s*[\"']\\([0-9a-fA-F]+)[\"']", re.MULTILINE)
matches = pattern.findall(css)
if not matches:
    raise SystemExit("Could not find Remix Icon glyph definitions in remixicon.css")
out = Path(sys.argv[2])
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text("".join(f"{name}={code}\n" for name, code in matches), encoding="utf-8")
print(f"Wrote {len(matches)} Remix Icon glyphs to {out}")
