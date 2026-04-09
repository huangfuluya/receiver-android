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

if "%BUILD_TYPE%"=="" set "BUILD_TYPE=all"
if "%MAP_TYPE%"=="" set "MAP_TYPE=osm"

if /I "%BUILD_TYPE%"=="both" set "BUILD_TYPE=all"

if /I not "%BUILD_TYPE%"=="debug" if /I not "%BUILD_TYPE%"=="release" if /I not "%BUILD_TYPE%"=="all" (
    echo [ERROR] Invalid build type: "%BUILD_TYPE%"
    echo Usage: build_apk.bat [debug^|release^|all] [osm^|google_map]
    exit /b 1
)

if /I not "%MAP_TYPE%"=="osm" if /I not "%MAP_TYPE%"=="google_map" (
    echo [ERROR] Invalid map type: "%MAP_TYPE%"
    echo Usage: build_apk.bat [debug^|release^|all] [osm^|google_map]
    exit /b 1
)

if /I "%BUILD_TYPE%"=="debug" (
    set "GRADLE_TASKS=assembleDebug"
) else if /I "%BUILD_TYPE%"=="release" (
    set "GRADLE_TASKS=assembleRelease"
) else (
    set "GRADLE_TASKS=assembleDebug assembleRelease"
)

echo [INFO] Build type : %BUILD_TYPE%
echo [INFO] Map type   : %MAP_TYPE%
echo [INFO] Gradle task: %GRADLE_TASKS%
echo.

pushd "%ANDROID_DIR%" >nul
call "%GRADLEW%" clean %GRADLE_TASKS% -Porg.gradle.project.map=%MAP_TYPE%
if errorlevel 1 (
    popd >nul
    echo.
    echo [ERROR] APK build failed.
    exit /b 1
)
popd >nul

echo.
echo [OK] Build succeeded.
if /I "%BUILD_TYPE%"=="debug" (
    echo [OK] APK path: "%ANDROID_DIR%\app\build\outputs\apk\debug\PogoDroneID.apk"
) else if /I "%BUILD_TYPE%"=="release" (
    echo [OK] APK path: "%ANDROID_DIR%\app\build\outputs\apk\release\PogoDroneID.apk"
) else (
    echo [OK] Debug APK path  : "%ANDROID_DIR%\app\build\outputs\apk\debug\PogoDroneID.apk"
    echo [OK] Release APK path: "%ANDROID_DIR%\app\build\outputs\apk\release\PogoDroneID.apk"
)

endlocal
exit /b 0
