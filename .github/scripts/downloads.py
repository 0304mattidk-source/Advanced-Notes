"""Refresh the marked README section using uploaded GitHub Release assets."""
import json
from pathlib import Path
import re
import subprocess

start = "<!-- downloads:start -->"
end = "<!-- downloads:end -->"
readme = Path("README.md")
before, section = readme.read_text().split(start)
_, after = section.split(end)
releases = map(json.loads, subprocess.check_output([
    "gh", "api", "--paginate", "--jq", ".[] | @json", "repos/{owner}/{repo}/releases?per_page=100"
]).splitlines())
rows = []
for release in releases:
    tag = re.fullmatch(r"build-(\d+)", release["tag_name"])
    if not tag or release["draft"] or release["prerelease"]:
        continue
    for asset in release["assets"]:
        jar = re.fullmatch(r"advanced-notes-([\d.]+)\+([\d.]+)\.jar", asset["name"])
        if jar and asset["state"] == "uploaded":
            mod, mc = jar.groups()
            rows.append((int(tag[1]), tuple(map(int, mc.split("."))), mod, asset["browser_download_url"]))
if not rows:
    raise SystemExit("No published JARs found")

latest = {}
archive = []
for build, version, mod, url in sorted(rows, reverse=True):
    mc = ".".join(map(str, version))
    row = f"| **{mc}** | {mod} | #{build} | [Download JAR]({url}) |"
    if version in latest:
        archive.append(row)
    else:
        latest[version] = row
header = ["| Minecraft | Advanced Notes | Build | Fabric |", "| --- | --- | --- | --- |"]
lines = [start, "## Downloads", "",
         "Choose **one JAR** for your Minecraft version. Install it with [Fabric API](https://modrinth.com/mod/fabric-api/versions) on both the client and server.", "",
         *header, *(latest[key] for key in sorted(latest, reverse=True)), "",
         "<details>", f"<summary>Previous builds ({len(archive)})</summary>", "",
         *header, *archive, "", "</details>", "", end]
readme.write_text(before + "\n".join(lines) + after)
