@echo off
cd /d "%~dp0"

echo Starting CarbonDown Backend...
start "CarbonDown Backend" cmd /k "mvnw.cmd spring-boot:run"

timeout /t 5 /nobreak >nul

echo Starting CarbonDown Frontend...
start "CarbonDown Frontend" cmd /k "cd carbon-frontend && npm run dev"

timeout /t 5 /nobreak >nul

echo Starting ngrok...
start "CarbonDown Ngrok" cmd /k "ngrok http 5173"

echo CarbonDown services launched!
pause