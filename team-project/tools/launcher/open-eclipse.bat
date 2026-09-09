@echo off
setlocal
set "ECLIPSE=%LOCALAPPDATA%\Microsoft\WinGet\Packages\EclipseFoundation.Eclipse.Java_Microsoft.Winget.Source_8wekyb3d8bbwe\eclipse\eclipse.exe"
if not exist "%ECLIPSE%" set "ECLIPSE=%USERPROFILE%\eclipse\java-latest\eclipse\eclipse.exe"
if not exist "%ECLIPSE%" set "ECLIPSE=C:\eclipse\eclipse.exe"
if not exist "%ECLIPSE%" (
  echo Eclipse was not found.
  exit /b 1
)

pushd "%~dp0"
cd /d "%~dp0..\.."
set "ROOT=%CD%"
popd

set "WS=%LOCALAPPDATA%\AdminGen\eclipse-workspace"
if exist "%ROOT%\docs\konsultacije\eclipse-workspace\.metadata" (
  set "WS=%ROOT%\docs\konsultacije\eclipse-workspace"
)
if not exist "%WS%" mkdir "%WS%"

start "" "%ECLIPSE%" -data "%WS%" ^
  "%ROOT%\plugin\src\admingen\md\MainMenuConfigurator.java" ^
  "%ROOT%\plugin\src\admingen\md\AdminGenGenerateAction.java" ^
  "%ROOT%\generated\library\backend\src\main\java\com\ftn\library\model\Book.java" ^
  "%ROOT%\generated\library\backend\src\main\java\com\ftn\library\controller\BookController.java" ^
  "%ROOT%\generated\library\backend\src\main\java\com\ftn\library\service\generated\AbstractLoanService.java" ^
  "%ROOT%\generated\library\backend\src\main\java\com\ftn\library\service\LoanService.java" ^
  "%ROOT%\besser\models\student_office.py"
endlocal
