@echo off
setlocal
cd /d "%~dp0"
title FragLab - staff console
echo Keep this window open for moderation. Do not share your key with players.
echo Android emulator: http://10.0.2.2:8080
python -B server\server.py
if errorlevel 1 pause
