@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Nobetci testleri
if not exist .env copy .env.example .env >nul
echo === 1/2 Yapay zeka modeli ===
docker compose run --rm --no-deps --build -T anomali python -m pytest -q
if errorlevel 1 goto hata
echo.
echo === 2/2 Kabul kriterleri (KK) ===
docker run --rm -v "%cd%\arka-uc:/u" -v nobetci-maven:/root/.m2 -w /u maven:3.9-eclipse-temurin-17 mvn -q -B test
if errorlevel 1 goto hata
echo.
echo TUM TESTLER GECTI
pause
exit /b 0
:hata
echo.
echo BAZI TESTLER KALDI. Yukaridaki yazilarin ekran goruntusunu alin.
pause
exit /b 1
