@echo off
echo Starting NX Microfrontend Dev Servers...
cd /d D:\Claude_Coding\nx-microfrontend

start "Auth Remote (4201)" cmd /k "npx nx serve auth --port=4201"
timeout /t 5 /nobreak >nul
start "Dashboard Remote (4202)" cmd /k "npx nx serve dashboard --port=4202"
timeout /t 5 /nobreak >nul
start "Shell Host (4200)" cmd /k "npx nx serve shell --port=4200"

echo.
echo All 3 servers started! Wait ~60 seconds for compilation.
echo Then open: http://localhost:4200
echo.
pause
