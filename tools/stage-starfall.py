"""Attach this run's files to a new private playtest draft. No edits, deletions or tag writes."""
import hashlib
import json
import os
from pathlib import Path
import sys
from urllib.parse import quote
from urllib.request import Request, urlopen
from zipfile import ZipFile

env = os.environ
repo = "tianyichen404-coder/SpaceChickenKiller"
api = f"https://api.github.com/repos/{repo}/"
uploads = f"https://uploads.github.com/repos/{repo}/"
if (env["GITHUB_REPOSITORY"] != repo or env["GITHUB_REF"] != "refs/heads/codex/starfall-campaign"
        or env["GITHUB_EVENT_NAME"] != "push"):
    raise SystemExit("Only the independent playtest branch can stage this draft.")
sha = env["GITHUB_SHA"]
run = env["GITHUB_RUN_ID"]
tag = f"starfall-preview-{run}"
title = "Space Chicken Killer v0.6.0 - Starfall (Private Playtest)"


def request(url, data=None, mime="application/json"):
    headers = {"Authorization": "Bearer " + env["GH_TOKEN"], "Content-Type": mime,
               "Accept": "application/vnd.github+json", "User-Agent": "Starfall-playtest"}
    with urlopen(Request(url, headers=headers, data=data), timeout=180) as response:
        return json.load(response)


def check(draft):
    if not (draft["draft"] and draft["tag_name"] == tag and draft["name"] == title
            and draft["target_commitish"] == sha and draft["published_at"] is None):
        raise SystemExit("Refusing to use a different release.")


def attach(release_id, path, mime):
    current = request(api + f"releases/{release_id}")
    check(current)
    data = path.read_bytes()
    digest = "sha256:" + hashlib.sha256(data).hexdigest()
    existing = next((a for a in current["assets"] if a["name"] == path.name), None)
    asset = existing or request(uploads + f"releases/{release_id}/assets?name=" + quote(path.name), data, mime)
    if asset["state"] != "uploaded" or asset["size"] != len(data) or asset["digest"] != digest:
        raise SystemExit("Uploaded file mismatch: " + path.name)
    print("ASSET_OK", path.name, len(data), digest)


def stage_media():
    from PIL import Image
    archive = Path("build/Starfall-1080p-screenshots.zip")
    hashes = set()
    with ZipFile(archive, "w") as out:
        for sector in range(1, 6):
            for encounter in ("formation", "duel"):
                frame = Path(f"build/gameplay/sector-{sector}-{encounter}.png")
                with Image.open(frame) as img:
                    img.load()
                    if img.size != (1920, 1080) or img.convert("L").getextrema()[1] < 150:
                        raise SystemExit("Invalid gameplay frame: " + frame.name)
                hashes.add(hashlib.sha256(frame.read_bytes()).digest())
                out.write(frame, frame.name)
    if len(hashes) != 10:
        raise SystemExit("Duplicate gameplay frames")
    overview = Path("build/review/overview.jpg")
    if not overview.is_file():
        raise SystemExit("Missing QA contact sheet")
    body = ("Windows x64 private playtest. Extract the entire win64 ZIP and run SpaceChickenKiller.exe. "
            "The runtime is included. See README.txt inside for controls.\n\n"
            "Start Game: five campaign sectors, three difficulties, local medals and boss duels. "
            "Clear sectors for five cosmetic trails in Character. Game Mode: Training, Expedition and Daily Flight.\n\n"
            "The screenshots ZIP contains ten native 1080p gameplay frames. overview.jpg is a separate QA sheet.\n\n"
            f"Source: {sha}  •  [Build checks](https://github.com/{repo}/actions/runs/{run})\n\n"
            "Private draft only. Do not publish this slot.")
    if request(api + "git/matching-refs/tags/" + tag):
        raise SystemExit("Prospective draft name already exists as a tag")
    matches = [r for r in request(api + "releases?per_page=100") if r["tag_name"] == tag]
    draft = matches[0] if matches else request(api + "releases", json.dumps({
        "tag_name": tag, "target_commitish": sha, "name": title, "body": body,
        "draft": True, "prerelease": True
    }).encode())
    check(draft)
    print("DRAFT_OK", draft["id"], draft["html_url"])
    attach(draft["id"], archive, "application/zip")
    attach(draft["id"], overview, "image/jpeg")
    with open(env["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        print("release_id=" + str(draft["id"]), file=output)


def stage_game():
    release_id = int(env["PLAYTEST_DRAFT"])
    folder = Path("build/playtest")
    game, = folder.glob("SpaceChickenKiller-v*-playtest-win64.zip")
    checksum = folder / "SHA256SUMS.txt"
    if checksum.read_text().strip() != hashlib.sha256(game.read_bytes()).hexdigest() + "  " + game.name:
        raise SystemExit("Bad Windows checksum")
    attach(release_id, game, "application/zip")
    attach(release_id, checksum, "text/plain")
    draft = request(api + f"releases/{release_id}")
    check(draft)
    if {a["name"] for a in draft["assets"]} != {
            game.name, checksum.name, "Starfall-1080p-screenshots.zip", "overview.jpg"}:
        raise SystemExit("Unexpected draft contents")
    print("PLAYTEST_OK", draft["html_url"])


if sys.argv[1:] == ["media"]:
    stage_media()
elif sys.argv[1:] == ["windows"]:
    stage_game()
else:
    raise SystemExit("Expected media or windows")
