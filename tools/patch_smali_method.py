#!/usr/bin/env python3
import pathlib
import sys

path = pathlib.Path(sys.argv[1])
method_name = sys.argv[2]
text = path.read_text()

start = text.index(".method", text.index(method_name) - 200)
end = text.index(".end method", start) + len(".end method")

signature = text[start:text.index("\n", start)]
replacement = (
    f"{signature}\n"
    "    .locals 1\n"
    "    const/4 v0, 0x1\n"
    "    return v0\n"
    ".end method"
)
path.write_text(text[:start] + replacement + text[end:])
print(f"patched {method_name} in {path}")
