$ErrorActionPreference = 'Stop'
$version = (Get-Content gradle.properties | ConvertFrom-StringData).projectVersion
$jar = "SpaceChickenKiller-$version.jar"
$out = "build/windows/SpaceChickenKiller"
$stage = 'build/playtest'
if (Test-Path $out) { throw "Use a clean build directory: $out already exists" }
New-Item -ItemType Directory -Force $stage,build/jpackage-input | Out-Null
Copy-Item "lwjgl3/build/libs/$jar" build/jpackage-input/
jpackage --type app-image --input build/jpackage-input --main-jar $jar --main-class com.spacechickenkiller.game.lwjgl3.Lwjgl3Launcher --name SpaceChickenKiller --app-version $version --dest build/windows --icon lwjgl3/icons/starfall.ico --java-options '--enable-native-access=ALL-UNNAMED'
if ($LASTEXITCODE) { throw 'jpackage failed' }
Copy-Item docs/STARFALL.txt "$out/README.txt"
New-Item -ItemType Directory -Force "$out/licenses" | Out-Null
foreach ($font in 'Pixelify_Sans', 'Silkscreen', 'VT323') {
    Copy-Item "assets/ui/fonts/$font/OFL.txt" "$out/licenses/$font-OFL.txt"
}
$zip = "$stage/SpaceChickenKiller-v$version-playtest-win64.zip"
Compress-Archive -Path $out -DestinationPath $zip
@'
import hashlib, io, sys, zipfile
from pathlib import Path
path, jar = sys.argv[1:]
root = 'SpaceChickenKiller/'
with zipfile.ZipFile(path) as package:
    assert package.testzip() is None
    for entry in ('SpaceChickenKiller.exe', 'runtime/bin/java.dll', 'runtime/bin/server/jvm.dll', 'runtime/lib/modules', 'README.txt'):
        assert package.getinfo(root+entry).file_size > 0, entry
    with zipfile.ZipFile(io.BytesIO(package.read(root+'app/'+jar))) as game:
        assert game.read('audio/sfx/sector_clear.wav') == Path('assets/audio/sfx/sector_clear.wav').read_bytes()
        assert game.read('starfall.png') == Path('lwjgl3/src/main/resources/starfall.png').read_bytes()
        for name in ('Campaign', 'DailyFlight', 'BossCrest', 'SectorAttack', 'DriveTrail'):
            assert f'com/spacechickenkiller/game/{name}.class' in game.namelist()
        for font in ('Pixelify_Sans', 'Silkscreen', 'VT323'):
            assert package.read(root+'licenses/'+font+'-OFL.txt') == Path('assets/ui/fonts', font, 'OFL.txt').read_bytes()
p = Path(path)
digest = hashlib.sha256(p.read_bytes()).hexdigest()
p.with_name('SHA256SUMS.txt').write_bytes((digest+'  '+p.name+chr(10)).encode('ascii'))
print('PACKAGE_OK', p.name, p.stat().st_size, digest)
'@ | python - $zip $jar
if ($LASTEXITCODE) { throw 'Package verification failed' }
