$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force build | Out-Null
Add-Type @'
using System;
using System.Runtime.InteropServices;
public class NormalWindowCheck {
  [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr hWnd, uint msg, IntPtr wParam, IntPtr lParam);
}
'@
$launcher = Start-Process cmd.exe -ArgumentList '/c gradlew.bat lwjgl3:run --console=plain' -PassThru -RedirectStandardOutput build/desktop-out.log -RedirectStandardError build/desktop-error.log
$window = $null
for ($attempt = 0; $attempt -lt 90; $attempt++) {
  $window = Get-Process java,javaw -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -eq 'SpaceChickenKiller' } | Select-Object -First 1
  if ($window) { break }
  if ($launcher.HasExited) { Get-Content build/desktop-*.log; throw 'Desktop launcher exited before a game window appeared' }
  Start-Sleep -Seconds 1
}
if (!$window) { Stop-Process -Id $launcher.Id -Force; Get-Content build/desktop-*.log; throw 'Game window did not appear' }
Start-Sleep -Seconds 4
[NormalWindowCheck]::PostMessage($window.MainWindowHandle, 0x0010, [IntPtr]::Zero, [IntPtr]::Zero) | Out-Null
if (!$launcher.WaitForExit(30000)) { Stop-Process -Id $launcher.Id -Force; throw 'Desktop did not close normally' }
Get-Content build/desktop-*.log
if ($launcher.ExitCode -ne 0) { throw "Desktop task exited $($launcher.ExitCode)" }
Write-Output 'WINDOWS_DESKTOP_RUN_OK: visible native window, graceful close, exit 0'
