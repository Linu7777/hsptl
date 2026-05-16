@echo off

echo Compiling...
javac -cp "lib/*" -d out -sourcepath src ^
src/app/Main.java src/config/*.java src/model/*.java ^
src/repository/*.java src/service/*.java ^
src/controller/*.java src/util/*.java

if %errorlevel% neq 0 (
    echo Compilation failed!
    pause
    exit /b 1
)

echo Copying resources...
xcopy /s /y src\view\*.fxml out\view\ >nul 2>&1
xcopy /s /y src\view\*.css out\view\ >nul 2>&1

echo Running...

:: 👉 SET THIS to your JavaFX lib folder
set PATH_TO_FX=C:\Users\linaa\Downloads\javafx-sdk-22\javafx-sdk-26.0.1\lib

java --module-path "%PATH_TO_FX%" ^
     --add-modules javafx.controls,javafx.fxml ^
     -cp "out;lib/*" ^
     app.Main
dir %PATH_TO_FX%
pause
