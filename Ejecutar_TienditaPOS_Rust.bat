@echo off
cd /d "%~dp0"
if exist "rust\target\release\TienditaPOS_Rust.exe" (
    start "" "rust\target\release\TienditaPOS_Rust.exe"
) else (
    cd /d "%~dp0rust"
    cargo run --release
)
