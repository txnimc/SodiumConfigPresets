"""Runs a client playtest with Iris and a shader pack: python dev/playtest/shaders.py <target> <pack.zip> [script] [playtest options]

Sodium is in every target's dev mods already; this adds the Iris jar and the pack to the target's run folder, turns
the pack on in Iris's config, and takes the Iris jar out again afterwards. The pack's saved settings
(shaderpacks/<pack>.txt) are removed before the run, so it starts from the pack's defaults.
The script defaults to dev/playtest/client/shaders.txt, which expects the pack to be Complementary Reimagined.
"""
import json
import os
import shutil
import subprocess
import sys
import urllib.parse
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
# Iris for each target (Modrinth version numbers)
IRIS = {
    "26.4.1-fabric": "1.12.5+26.4.1-fabric",
    "26.4.1-neoforge": "1.12.5+26.4.1-neoforge",
    "26.1.2-fabric": "1.11.4+26.1-fabric",
    "26.1.2-neoforge": "1.11.4+26.1-neoforge",
    "1.21.1-fabric": "1.8.14-beta.1+1.21.1-fabric",
    "1.21.1-neoforge": "1.8.14-beta.1+1.21.1-neoforge",
}


def jar(slug, version):
    cache = os.path.join(HERE, "out", "jars")
    os.makedirs(cache, exist_ok=True)
    path = os.path.join(cache, f"{slug}-{version}.jar")
    if not os.path.isfile(path):
        url = f"https://api.modrinth.com/v2/project/{slug}/version/{urllib.parse.quote(version)}"
        with urllib.request.urlopen(url) as r:
            files = json.load(r)["files"]
        file = next((f for f in files if f["primary"]), files[0])
        with urllib.request.urlopen(file["url"]) as r, open(path, "wb") as out:
            shutil.copyfileobj(r, out)
    return path


def main():
    target, pack = sys.argv[1], sys.argv[2]
    rest = sys.argv[3:]
    script = rest.pop(0) if rest and rest[0].endswith(".txt") else os.path.join(HERE, "client", "shaders.txt")
    run = os.path.join(ROOT, "versions", target, "run")
    mods, packs, config = (os.path.join(run, d) for d in ("mods", "shaderpacks", "config"))
    for d in (mods, packs, config):
        os.makedirs(d, exist_ok=True)
    shutil.copy(pack, packs)
    settings = os.path.join(packs, os.path.basename(pack) + ".txt")
    if os.path.isfile(settings):
        os.remove(settings)
    placed = shutil.copy(jar("iris", IRIS[target]), os.path.join(mods, "shaders-iris.jar"))
    with open(os.path.join(config, "iris.properties"), "w") as f:
        f.write(f"enableShaders=true\nshaderPack={os.path.basename(pack)}\ndisableUpdateMessage=true\n")
    try:
        code = subprocess.call([sys.executable, os.path.join(HERE, "playtest.py"), "client", "--target", target, "--script", script, *rest])
    finally:
        os.remove(placed)
    sys.exit(code)


main()
