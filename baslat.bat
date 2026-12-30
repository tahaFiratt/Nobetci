@echo off
cd /d "%~dp0"
title Nobetci
where docker >nul 2>nul
if errorlevel 1 (
  echo Docker Desktop kurulu degil. Once onu kurun, sonra bu dosyayi yeniden calistirin.
  pause
  exit /b 1
)
docker info >nul 2>nul
if errorlevel 1 (
  echo Docker Desktop acik degil. Baslat menusunden acin, balina simgesi sabitlenince tekrar deneyin.
  pause
  exit /b 1
)
if not exist .env copy .env.example .env >nul
echo Nobetci hazirlaniyor. Ilk calistirmada indirmeler yuzunden uzun surebilir...
docker compose up -d --build
if errorlevel 1 (
  echo.
  echo Bir hata olustu. Yukaridaki yazilarin ekran goruntusunu alin.
  pause
  exit /b 1
)
set /a deneme=0
:bekle
curl -s -f -o nul http://localhost:8080/api/ben
if not errorlevel 1 goto hazir
set /a deneme+=1
if %deneme% geq 60 goto olmadi
timeout /t 2 /nobreak >nul
goto bekle
:hazir
start "" http://localhost:8080
echo Nobetci hazir: http://localhost:8080
echo Kapatmak icin durdur.bat dosyasini calistirin.
pause
exit /b 0
:olmadi
echo Uygulama acilmadi. Asagidaki yazilarin ekran goruntusunu alin.
docker compose logs --tail 60 nobetci
pause
exit /b 1
