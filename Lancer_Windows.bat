@echo off
setlocal
cd /d "%~dp0"
echo RevisIA - mode demonstration, sans appel a un modele IA.
echo.

docker --version >nul 2>&1
if errorlevel 1 (
  echo ERREUR : Docker est introuvable. Installez Docker Desktop puis relancez ce fichier.
  goto :error
)
docker compose version >nul 2>&1
if errorlevel 1 (
  echo ERREUR : Docker Compose est indisponible. Verifiez votre installation Docker Desktop.
  goto :error
)
docker info >nul 2>&1
if errorlevel 1 (
  echo ERREUR : Docker ne repond pas. Demarrez Docker Desktop, attendez qu'il soit pret, puis relancez.
  goto :error
)

set "PYTHON_CMD="
py -3 -c "import sys; sys.exit(sys.version_info.major != 3)" >nul 2>&1
if not errorlevel 1 set "PYTHON_CMD=py -3"
if not defined PYTHON_CMD (
  python -c "import sys; sys.exit(sys.version_info.major != 3)" >nul 2>&1
  if not errorlevel 1 set "PYTHON_CMD=python"
)
if not defined PYTHON_CMD (
  echo ERREUR : Python 3 est introuvable. Installez Python 3 puis relancez ce fichier.
  goto :error
)

%PYTHON_CMD% "scripts\setup.py"
if errorlevel 1 (
  echo ERREUR : La preparation de la configuration a echoue. Consultez le message ci-dessus.
  goto :error
)
echo Construction et demarrage des services. Le premier lancement peut prendre plusieurs minutes.
docker compose -f compose.yml -f compose.demo.yml up --build -d
if errorlevel 1 (
  echo ERREUR : Le demarrage a echoue. Consultez le message Docker ci-dessus.
  goto :error
)
echo.
echo Demarrage lance. Ouvrez http://localhost:4200
echo Si la page ne repond pas encore, attendez la fin du demarrage des services.
pause
exit /b 0

:error
pause
exit /b 1
