@echo off
setlocal

set "ROOT_DIR=%~dp0"
set "ANDROID_DIR=%ROOT_DIR%Android"
set "GRADLEW=%ANDROID_DIR%\gradlew.bat"

if not exist "%GRADLEW%" (
    echo [ERROR] Cannot find Gradle wrapper: "%GRADLEW%"
    exit /b 1
)

set "BUILD_TYPE=%~1"
set "MAP_TYPE=%~2"

if "%BUILD_TYPE%"=="" set "BUILD_TYPE=debug"
if "%MAP_TYPE%"=="" set "MAP_TYPE=osm"

if /I not "%BUILD_TYPE%"=="debug" if /I not "%BUILD_TYPE%"=="release" (
    echo [ERROR] Invalid build type: "%BUILD_TYPE%"
    echo Usage: build_apk.bat [debug^|release] [osm^|google_map]
    exit /b 1
)

if /I not "%MAP_TYPE%"=="osm" if /I not "%MAP_TYPE%"=="google_map" (
    echo [ERROR] Invalid map type: "%MAP_TYPE%"
    echo Usage: build_apk.bat [debug^|release] [osm^|google_map]
    exit /b 1
)

if /I "%BUILD_TYPE%"=="release" (
    set "GRADLE_TASK=assembleRelease"
    set "APK_REL_PATH=app\build\outputs\apk\release\app-release.apk"
) else (
    set "GRADLE_TASK=assembleDebug"
    set "APK_REL_PATH=app\build\outputs\apk\debug\app-debug.apk"
)

echo [INFO] Build type : %BUILD_TYPE%
echo [INFO] Map type   : %MAP_TYPE%
echo [INFO] Gradle task: %GRADLE_TASK%
echo.

pushd "%ANDROID_DIR%" >nul
call "%GRADLEW%" clean %GRADLE_TASK% -Porg.gradle.project.map=%MAP_TYPE%
if errorlevel 1 (
    popd >nul
    echo.
    echo [ERROR] APK build failed.
    exit /b 1
)
popd >nul

echo.
echo [OK] Build succeeded.
echo [OK] APK path: "%ANDROID_DIR%\%APK_REL_PATH%"

endlocal
exit /b 0
