#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.maestro/bin:$PATH"
APP_ID="io.appfactory.verdantpulse"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
  export PATH="$HOME/.maestro/bin:$PATH"
fi

maestro --version

# Prevent background system ANR dialogs (e.g. Pixel Launcher) from stealing focus on CI emulators
adb shell settings put secure anr_show_background 0 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not find fossDebug APK under app/build/outputs/apk/foss/debug"
  exit 1
fi
echo "Installing $APK..."
adb install -r "$APK"

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
MAESTRO_EXTRA_ARGS=""
if maestro test --help 2>&1 | grep -q -- "--test-output-dir"; then
  mkdir -p maestro-artifacts/raw
  MAESTRO_EXTRA_ARGS="--test-output-dir maestro-artifacts/raw"
fi
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  # shellcheck disable=SC2086
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug \
    $MAESTRO_EXTRA_ARGS || MAESTRO_EXIT=$?
else
  echo "ERROR: No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

# Collect all takeScreenshot PNGs from Maestro output directories, CWD, and ~/.maestro
for search_dir in maestro-artifacts/raw maestro-artifacts/debug "$HOME/.maestro" .maestro .; do
  if [ -d "$search_dir" ]; then
    find "$search_dir" -type f -name '*.png' \
      -not -path './maestro-artifacts/buttons/*' \
      -not -path './maestro-artifacts/i18n/*' \
      -not -name '*_contact_sheet.png' \
      -not -name 'final-screen.png' \
      -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
  fi
done
find . -maxdepth 1 -name '*.png' -exec rm -f {} \; || true
find .maestro -maxdepth 1 -name '*.png' -exec rm -f {} \; || true

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -INT screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-Language Real Emulator Screenshot Sweep
echo "Starting 13-language emulator screenshot sweep..."
adb shell pm clear "$APP_ID" || true
I18N_CRASH=0

for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb logcat -c || true
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

  # Screen 1: Home / Care Queue
  adb shell am force-stop "$APP_ID"
  adb shell am start -n "$APP_ID/.MainActivity"
  sleep 4
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # Screen 2: Settings & Herbarium
  adb shell am force-stop "$APP_ID"
  adb shell am start -n "$APP_ID/.MainActivity" --es extra_start_tab settings
  sleep 3
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected for locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    I18N_CRASH=1
  fi
done

# Restore default locale
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate contact sheets using Pillow while keeping all full-res PNGs
if ! python3 -c "import PIL" 2>/dev/null; then
  python3 -m pip install --quiet pillow || true
fi

python3 - <<'PYEOF'
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

def build_contact_sheet(src_dir: Path, out_path: Path, cols: int = 5):
    images = sorted(src_dir.glob("*.png"))
    if not images:
        print(f"No PNGs found in {src_dir}")
        return
    thumb_w, thumb_h = 360, 800
    label_h = 36
    cell_w, cell_h = thumb_w + 16, thumb_h + label_h + 16
    rows = (len(images) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (245, 242, 235))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, img_path in enumerate(images):
        r, c = divmod(idx, cols)
        x = c * cell_w + 8
        y = r * cell_h + 8
        try:
            with Image.open(img_path) as im:
                im = im.convert("RGB")
                im.thumbnail((thumb_w, thumb_h), Image.Resampling.LANCZOS)
                sheet.paste(im, (x, y + label_h))
        except Exception as exc:
            print(f"Warning: failed to load {img_path}: {exc}")
        draw.text((x + 4, y + 8), img_path.stem[:42], fill=(23, 34, 27), font=font)

    sheet.save(out_path, optimize=True)
    print(f"Saved contact sheet: {out_path} ({len(images)} screenshots)")

build_contact_sheet(Path("maestro-artifacts/buttons"), Path("maestro-artifacts/buttons_contact_sheet.png"), cols=6)
build_contact_sheet(Path("maestro-artifacts/i18n"), Path("maestro-artifacts/i18n_contact_sheet.png"), cols=6)
PYEOF

ls -la maestro-artifacts/buttons/ | head -n 60 || true
ls -la maestro-artifacts/i18n/ | head -n 40 || true

if [ "$I18N_CRASH" -ne 0 ]; then
  echo "ERROR: Crash occurred during 13-language screenshot sweep!"
  exit 1
fi

exit "$MAESTRO_EXIT"
