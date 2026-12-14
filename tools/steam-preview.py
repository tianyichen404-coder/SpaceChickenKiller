"""Write a local SteamPipe preview VDF, never run SteamCMD or upload a build."""
import argparse
from pathlib import Path
import re
import zipfile


def steam_id(value):
    if not re.fullmatch(r"[1-9][0-9]{0,9}", value) or int(value) > 4294967295:
        raise argparse.ArgumentTypeError("Use the numeric ID assigned by Steamworks.")
    return value


def vdf_path(path):
    value = path.resolve().as_posix()
    if any(c in value for c in '"\r\n\t'):
        raise SystemExit("Unsupported path in VDF.")
    return value


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("appid", type=steam_id)
    parser.add_argument("depotid", type=steam_id)
    parser.add_argument("--root", type=Path, default=Path("build/windows/SpaceChickenKiller"))
    args = parser.parse_args()
    content = args.root.resolve()
    output = Path("build/steam-preview").resolve()
    if content == output or content in output.parents:
        raise SystemExit("Build output must be outside of depot content.")
    for name in ("SpaceChickenKiller.exe", "app/SpaceChickenKiller.cfg",
                 "runtime/bin/server/jvm.dll", "runtime/lib/modules", "README.txt"):
        if not (content/name).is_file() or (content/name).stat().st_size == 0:
            raise SystemExit(f"Missing or empty package file: {name}")
    unwanted = [p.name for p in content.iterdir() if p.name not in {
        "app", "runtime", "SpaceChickenKiller.exe", "README.txt", "licenses"}
        and not (p.is_file() and p.suffix.lower() == ".dll")]
    if unwanted or any(p.is_symlink() for p in content.rglob("*")):
        raise SystemExit(f"Use an unmodified package without extra files or links: {unwanted}")
    jar, = (content/"app").glob("SpaceChickenKiller-*.jar")
    with zipfile.ZipFile(jar) as game:
        for entry in ("com/spacechickenkiller/game/Campaign.class", "audio/sfx/sector_clear.wav"):
            game.getinfo(entry)
    dest = output / f"app_{args.appid}_preview.vdf"
    data = f'''"AppBuild"
{{
    "AppID" "{args.appid}"
    "Desc" "Space Chicken Killer - Windows x64 mapping check"
    "Preview" "1"
    "ContentRoot" "{vdf_path(content)}"
    "BuildOutput" "{vdf_path(output/'cache')}"
    "Depots"
    {{
        "{args.depotid}"
        {{
            "FileMapping"
            {{
                "LocalPath" "*"
                "DepotPath" "."
                "recursive" "1"
            }}
        }}
    }}
}}
'''
    (output/"cache").mkdir(parents=True, exist_ok=True)
    dest.write_text(data, encoding="utf-8")
    print("PREVIEW_MAPPING_OK", dest, "(local VDF only)")


if __name__ == "__main__":
    main()
