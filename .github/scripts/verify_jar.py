"""Check the actual remapped artifact before uploading it to a release."""
import json
from pathlib import Path
import sys
from zipfile import ZipFile

mc = sys.argv[1]
jar = max(Path("build/libs").glob(f"advanced-notes-*+{mc}.jar"), key=lambda f: f.stat().st_mtime_ns)
with ZipFile(jar) as archive:
    metadata = json.loads(archive.read("fabric.mod.json"))
    assert metadata["depends"]["minecraft"] == mc
    assert jar.name == f"advanced-notes-{metadata['version']}.jar"
    assert archive.testzip() is None
    for name in ("CopyRecipe", "CopyGrid", "Editor", "Notes"):
        archive.getinfo(f"notes/{name}.class")
    suffix = "s" if mc == "1.20.6" else ""
    for recipe in ("advanced_noteblock", "noteblock", "copy_note"):
        json.loads(archive.read(f"data/advancednotes/recipe{suffix}/{recipe}.json"))
        if recipe != "copy_note":
            json.loads(archive.read(f"data/advancednotes/advancement{suffix}/recipes/{recipe}.json"))
    mixin = json.loads(archive.read("advancednotes.client.mixins.json"))
    assert json.loads(archive.read(mixin["refmap"]))["mappings"]
print("Verified", jar)
