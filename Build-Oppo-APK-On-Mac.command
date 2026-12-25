#!/bin/bash
set -e
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "================================================================"
echo "  ReadingGuard Oppo Android APK Builder (MacBook)"
echo "================================================================"

if command -v gradle >/dev/null 2>&1; then
  echo "[OK] System Gradle mil gaya - Debug APK build kar raha hoon..."
  gradle assembleDebug --no-daemon
else
  echo "[INFO] Local gradle CLI nahi mila."
  echo "Aapke paas 2 super easy options hain:"
  echo "  1. Android Studio me is folder ko open karein -> Build -> Build APK(s)"
  echo "  2. Ya GitHub par upload karein -> Actions tab se 2 min me Free Cloud APK download karein!"
  exit 1
fi

APK_PATH="$SCRIPT_DIR/app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$APK_PATH" ]; then
  cp -f "$APK_PATH" "$SCRIPT_DIR/StudyTube-Guard-Oppo.apk"
  echo ""
  echo "SUCCESS! Ready Oppo APK ban gaya hai:"
  echo "  $SCRIPT_DIR/StudyTube-Guard-Oppo.apk"
  open "$SCRIPT_DIR" 2>/dev/null || true
fi