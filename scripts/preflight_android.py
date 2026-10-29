#!/usr/bin/env python3
"""Dependency-free Android/JDK readiness check for Sholat Bro.

Run this before Gradle on a Windows/Linux PC:
    python scripts/preflight_android.py

It only inspects the local machine. It never downloads an SDK or changes
ANDROID_HOME/ANDROID_SDK_ROOT/local.properties automatically.
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REQUIRED_JAVA_MAJOR = 17
REQUIRED_ANDROID_PLATFORM = "android-34"
REQUIRED_BUILD_TOOLS_PREFIX = "34."


def status(level: str, message: str) -> None:
    print(f"[{level}] {message}")


def parse_local_properties_sdk() -> Path | None:
    path = ROOT / "local.properties"
    if not path.is_file():
        return None
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if line.startswith("sdk.dir="):
            raw = line.split("=", 1)[1].strip()
            # Gradle local.properties escapes Windows backslashes.
            return Path(raw.replace("\\\\", "\\"))
    return None


def candidate_sdk_paths() -> list[Path]:
    candidates: list[Path] = []
    for key in ("ANDROID_SDK_ROOT", "ANDROID_HOME"):
        value = os.environ.get(key)
        if value:
            candidates.append(Path(value))

    local_properties_sdk = parse_local_properties_sdk()
    if local_properties_sdk:
        candidates.append(local_properties_sdk)

    home = Path.home()
    candidates.extend((
        home / "Android" / "Sdk",
        home / "Library" / "Android" / "sdk",
    ))
    local_app_data = os.environ.get("LOCALAPPDATA")
    if local_app_data:
        candidates.append(Path(local_app_data) / "Android" / "Sdk")

    unique: list[Path] = []
    for candidate in candidates:
        if candidate not in unique:
            unique.append(candidate)
    return unique


def java_major() -> int | None:
    java = shutil.which("java")
    if not java:
        status("FAIL", "Java tidak ditemukan di PATH.")
        return None
    completed = subprocess.run(
        [java, "-version"],
        capture_output=True,
        text=True,
        check=False,
    )
    output = (completed.stderr or completed.stdout).strip()
    first_line = output.splitlines()[0] if output else "versi tidak terbaca"
    match = re.search(r'"(\d+)(?:\.|\")', output)
    if not match:
        status("WARN", f"Java ditemukan tetapi versinya tidak terbaca: {first_line}")
        return None
    major = int(match.group(1))
    level = "PASS" if major == REQUIRED_JAVA_MAJOR else "WARN"
    status(level, f"Java {major} ditemukan ({first_line}). Proyek membutuhkan JDK {REQUIRED_JAVA_MAJOR}.")
    return major


def find_sdk() -> Path | None:
    for candidate in candidate_sdk_paths():
        if candidate.is_dir():
            status("PASS", f"Android SDK ditemukan: {candidate}")
            return candidate
    status("FAIL", "Android SDK tidak ditemukan. Atur SDK location di Android Studio atau local.properties.")
    return None


def check_sdk_contents(sdk: Path) -> bool:
    ok = True
    platform = sdk / "platforms" / REQUIRED_ANDROID_PLATFORM
    if platform.is_dir():
        status("PASS", f"Android SDK Platform {REQUIRED_ANDROID_PLATFORM} tersedia.")
    else:
        status("FAIL", f"Android SDK Platform {REQUIRED_ANDROID_PLATFORM} belum terpasang.")
        ok = False

    build_tools_root = sdk / "build-tools"
    matching_build_tools = sorted(
        (path.name for path in build_tools_root.iterdir() if path.is_dir() and path.name.startswith(REQUIRED_BUILD_TOOLS_PREFIX)),
        reverse=True,
    ) if build_tools_root.is_dir() else []
    if matching_build_tools:
        status("PASS", f"Build Tools kompatibel tersedia: {matching_build_tools[0]}.")
    else:
        status("WARN", f"Build Tools 34.x belum ditemukan di {build_tools_root}.")

    adb_name = "adb.exe" if os.name == "nt" else "adb"
    if (sdk / "platform-tools" / adb_name).is_file():
        status("PASS", "Platform Tools / adb tersedia untuk pengujian perangkat.")
    else:
        status("WARN", "Platform Tools / adb belum ditemukan; pengujian HP nyata akan terhambat.")
    return ok


def main() -> int:
    print("Sholat Bro — Android SDK preflight")
    print(f"Project: {ROOT}")
    print(f"Expected: JDK {REQUIRED_JAVA_MAJOR}, compile SDK {REQUIRED_ANDROID_PLATFORM}, Gradle wrapper 8.7")
    print()

    java = java_major()
    sdk = find_sdk()
    sdk_ok = check_sdk_contents(sdk) if sdk else False

    print()
    if java == REQUIRED_JAVA_MAJOR and sdk_ok:
        status("READY", "Lingkungan dasar siap. Berikutnya jalankan: ./gradlew testDebugUnitTest assembleDebug")
        return 0

    status("NOT READY", "Lengkapi JDK/SDK di atas sebelum menjalankan Gradle.")
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
