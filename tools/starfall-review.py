"""Create a small QA contact sheet from the real game framebuffers."""
from pathlib import Path
from PIL import Image, ImageOps

out = Path("build/review")
out.mkdir(parents=True, exist_ok=True)
frames = sorted(Path("build/screenshots").glob("*.png"))
if not frames:
    print("No rendered frames")
    raise SystemExit()
sheet = Image.new("RGB", (1280, 360 * ((len(frames)+1)//2)), "#000917")
for index, path in enumerate(frames):
    with Image.open(path) as source:
        shot = source.convert("RGB")
        shot.save(out / (path.stem + ".jpg"), quality=89)
        sheet.paste(ImageOps.pad(shot, (640, 360)), (index%2*640, index//2*360))
sheet.save(out / "overview.jpg", quality=88)
