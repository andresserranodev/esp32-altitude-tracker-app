"""Prints one line per platform and the first lines of each failure from the JUnit reports."""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

for platform in sorted(path for path in Path(sys.argv[1]).glob("*") if path.is_dir()):
    cases = [case for file in platform.glob("*.xml") for case in ET.parse(file).getroot().iter("testcase")]
    failures = [(case, case.find("failure")) for case in cases if case.find("failure") is not None]
    if cases:
        print(f"{platform.name}: {len(cases) - len(failures)} of {len(cases)} passed")
    for case, failure in failures:
        print(f"- {case.get('name')}")
        lines = [line for line in (failure.text or "").splitlines() if line.strip()]
        print("\n".join(f"    {line[:200]}" for line in lines[:3]))
