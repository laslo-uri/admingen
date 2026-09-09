@echo off
start "AdminGen" powershell.exe -NoProfile -STA -WindowStyle Hidden -ExecutionPolicy Bypass -File "%~dp0AdminGen.ps1"
