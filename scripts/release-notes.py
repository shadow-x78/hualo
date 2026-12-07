import re
import sys
from pathlib import Path

tag = sys.argv[1]
out = Path(sys.argv[2])
version = tag[1:] if tag.startswith("v") else tag
changelog = Path("CHANGELOG.md").read_text()
match = re.search(
    r"^## \[v" + re.escape(version) + r"\][^\n]*\n(.*?)(?=^## \[|\Z)",
    changelog,
    re.S | re.M,
)
if not match:
    raise SystemExit("missing changelog section for " + tag)
out.write_text(match.group(1).strip() + "\n")
