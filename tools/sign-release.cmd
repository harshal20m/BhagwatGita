@echo off
rem Double-click: signs the newest finished release with the owner's key. See docs/RELEASING.md.
powershell -NoProfile -ExecutionPolicy Bypass -STA -File "%~dp0sign-release.ps1"
pause
