@echo off
set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "ADB=C:\Users\Mini-PC\AppData\Local\Android\Sdk\platform-tools\adb.exe"

echo Building and installing app...
call .\gradlew.bat installDebug

if %ERRORLEVEL% EQU 0 (
    echo Launching app...
    "%ADB%" shell am start -n com.sagar.scrollaware/com.sagar.scrollaware.MainActivity
) else (
    echo Build failed. Please check the errors above.
    pause
)
