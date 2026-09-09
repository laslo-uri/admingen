@echo off
setlocal
set "MD="
if exist "C:\MagicDraw1703\bin\mduml.exe" set "MD=C:\MagicDraw1703\bin\mduml.exe"
if not defined MD if exist "C:\MagicDraw UML\bin\mduml.exe" set "MD=C:\MagicDraw UML\bin\mduml.exe"
if not defined MD (
  echo MagicDraw was not found.
  exit /b 1
)

pushd "%~dp0"
cd /d "%~dp0..\.."
set "ROOT=%CD%"
popd

set "MODEL=%ROOT%\metamodel\Biblioteka.mdzip"
if not exist "%MODEL%" (
  echo Biblioteka.mdzip was not found at:
  echo   %MODEL%
  echo Start MagicDraw empty, then File - New Project, AdminGen - Create Demo Biblioteka Model.
  start "" "%MD%"
  exit /b 1
)

start "" "%MD%" "%MODEL%"
endlocal
