$ErrorActionPreference = 'Stop'
Add-Type @'
using System;
using System.Runtime.InteropServices;
public class StarfallWindow {
  [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr hWnd, uint msg, IntPtr wParam, IntPtr lParam);
}
'@
$exe = (Resolve-Path build/windows/SpaceChickenKiller/SpaceChickenKiller.exe).Path
$launcher = Start-Process $exe -PassThru -WorkingDirectory $env:RUNNER_TEMP -RedirectStandardOutput build/exe-out.log -RedirectStandardError build/exe-err.log
try {
    $window = $null
    for ($i=0; $i -lt 75; $i++) {
        Start-Sleep -Seconds 1
        # jpackage may have a parent launcher as well as the process with the GLFW window.
        $window = Get-Process -Name SpaceChickenKiller -ErrorAction SilentlyContinue |
            Where-Object { $_.MainWindowTitle -eq 'SpaceChickenKiller' -and $_.Path -eq $exe } |
            Select-Object -First 1
        if ($window) { break }
        if ($launcher.HasExited) { throw "Launcher exited early: $($launcher.ExitCode)" }
    }
    if (!$window) { throw 'No matching GLFW window appeared' }
    Write-Host "Window: $($window.MainWindowTitle), PID $($window.Id), launcher $($launcher.Id)"
    Start-Sleep -Seconds 6
    $window.Refresh()
    if ($window.HasExited -or !$window.Responding) { throw 'Window stopped responding' }
    if (![StarfallWindow]::PostMessage($window.MainWindowHandle, 0x0010, [IntPtr]::Zero, [IntPtr]::Zero)) {
        throw 'WM_CLOSE was not delivered'
    }
    if (!$launcher.WaitForExit(30000)) { throw 'Timed out during exit' }
    $launcher.Refresh()
    Write-Host "Launcher exit: $($launcher.ExitCode)"
    if ($launcher.ExitCode -ne 0) { throw 'Game exited with a nonzero status' }
    Write-Host 'WINDOWS_EXE_SMOKE_OK'
} finally {
    Get-Process -Name SpaceChickenKiller -ErrorAction SilentlyContinue |
        Select-Object Id,MainWindowTitle,Responding | Format-Table
    if (!$launcher.HasExited) { $launcher.Kill($true) }
    Get-Content build/exe-*.log -Tail 40
}
