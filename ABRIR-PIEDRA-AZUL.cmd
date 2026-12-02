@echo off
setlocal
pushd "%~dp0" || exit /b 1
node scripts/iniciar-demo.mjs
if errorlevel 1 (
  popd
  pause
  exit /b 1
)
start "" "http://localhost:13000/"
popd
