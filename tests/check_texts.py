"""Checks that every text of the app exists in English and Spanish with the same placeholders."""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

RESOURCES = Path(__file__).parent.parent / "Altitudtracker/shared/src/commonMain/composeResources"
# Symbols and units that are the same in both languages.
SHARED = {"value_metres", "value_celsius", "value_hpa", "value_unknown", "metres_unit"}


def load(folder):
    root = ET.parse(RESOURCES / folder / "strings.xml").getroot()
    return {node.get("name"): " ".join(node.itertext()).strip() for node in root}


def placeholders(text):
    return set(re.findall(r"%\d\$[a-z]", text))


english, spanish = load("values"), load("values-es")
errors = [f"missing in Spanish: {name}" for name in sorted(english.keys() - spanish.keys() - SHARED)]
errors += [f"missing in English: {name}" for name in sorted(spanish.keys() - english.keys())]
for name in sorted(english.keys() & spanish.keys()):
    if not english[name] or not spanish[name]:
        errors.append(f"empty: {name}")
    if placeholders(english[name]) != placeholders(spanish[name]):
        errors.append(f"different placeholders: {name}")
print("\n".join(errors))
sys.exit(1 if errors else 0)
