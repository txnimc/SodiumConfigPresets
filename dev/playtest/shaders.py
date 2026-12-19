"""Runs a client playtest with Iris and a shader pack: python dev/playtest/shaders.py <target> <pack.zip> [script] [playtest options]

Adds the Iris jar and the pack to the target's run folder, turns the pack on in Iris's config, and takes the jars
out again afterwards. The pack's saved settings (shaderpacks/<pack>.txt) are removed before the run, so it starts
from the pack's defaults. Where the newest Iris does not accept the Sodium in the target's dev mods (Sodium declares
it as breaking), the run gets the Sodium named here as its dev mod instead: that is the pair a player with Iris
has, and it also shows the mod works on that older Sodium.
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
# Iris for each target (Modrinth version numbers), and the Sodium to run it with where the dev mods' one is too new
MODS = {
    "26.4.1-fabric": {"iris": "1.12.5+26.4.1-fabric"},
    "26.4.1-neoforge": {"iris": "1.12.5+26.4.1-neoforge"},
    "26.1.2-fabric": {"iris": "1.11.4+26.1-fabric", "sodium": "mc26.1.2-0.9.2-fabric"},
    "26.1.2-neoforge": {"iris": "1.11.4+26.1-neoforge", "sodium": "mc26.1.2-0.9.2-neoforge"},
    "1.21.1-fabric": {"iris": "1.8.14-beta.1+1.21.1-fabric", "sodium": "mc1.21.1-0.8.13-fabric"},
    "1.21.1-neoforge": {"iris": "1.8.14-beta.1+1.21.1-neoforge", "sodium": "mc1.21.1-0.8.13-neoforge"},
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
    placed = [shutil.copy(jar("iris", MODS[target]["iris"]), os.path.join(mods, "shaders-iris.jar"))]
    env = dict(os.environ)
    if "sodium" in MODS[target]:
        # the run gets this Sodium as its dev mod instead of the target's own (the mod is still compiled against that one)
        gradle = os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew")
        env["PLAYTEST_GRADLE"] = f"{gradle} -Pdeps.dev_mods_client=maven.modrinth:sodium:{MODS[target]['sodium']}"
    with open(os.path.join(config, "iris.properties"), "w") as f:
        f.write(f"enableShaders=true\nshaderPack={os.path.basename(pack)}\ndisableUpdateMessage=true\n")
    try:
        code = subprocess.call([sys.executable, os.path.join(HERE, "playtest.py"), "client", "--target", target, "--script", script, *rest], env=env)
    finally:
        for p in placed:
            os.remove(p)
    sys.exit(code)


main()
