@echo off
rem Usage: dev help. The logic lives in dev.ps1 (background apps + dashboard).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0dev.ps1" %*
