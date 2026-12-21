@echo off
setlocal
cd /d "%~dp0"

if not exist ".venv\Scripts\python.exe" (
    py -3 -m venv .venv
    if errorlevel 1 goto :failed
)

call ".venv\Scripts\activate.bat"
python -m pip install -r requirements-build.txt
if errorlevel 1 goto :failed

python -m PyInstaller --clean --noconfirm --onefile --windowed --name JOYController --add-data "profiles.json;." main.py
if errorlevel 1 goto :failed

echo.
echo EXE hazir: %~dp0dist\JOYController.exe
pause
exit /b 0

:failed
echo.
echo Derleme basarisiz oldu. Yukaridaki hata mesajlarini kontrol edin.
pause
exit /b 1
