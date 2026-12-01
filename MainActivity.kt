name: Furniture Hisab APK

on:
  push:
    branches: [ main ]
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Extract Project & Patch App
        run: |
          ZIP_FILE=$(find . -maxdepth 3 -name "*.zip" | head -n 1)
          if [ -n "$ZIP_FILE" ]; then
            rm -rf extracted && mkdir -p extracted
            unzip -q -o "$ZIP_FILE" -d extracted
          fi
          APP_DIR=$(find . -maxdepth 5 -type d -name "app" | head -n 1)
          pip install -q pillow
          python3 - "$APP_DIR" << 'PYICON'
          import sys, os, glob
          from PIL import Image
          app = sys.argv[1]
          for p in glob.glob(f"{app}/src/main/res/mipmap*/ic_launcher*"):
              os.remove(p)
          im = Image.open("1795709308008.jpg").convert("RGBA")
          for d, sz in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
              out = f"{app}/src/main/res/mipmap-{d}"
              os.makedirs(out, exist_ok=True)
              im.resize((sz, sz), Image.Resampling.LANCZOS).save(f"{out}/zfh_icon.png")
          PYICON
          MANIFEST=$(find "$APP_DIR/src/main" -name "AndroidManifest.xml" | head -n 1)
          python3 - "$MANIFEST" << 'PYM'
          import sys, re
          p = sys.argv[1]
          s = open(p, encoding='utf-8').read()
          if 'android.permission.INTERNET' not in s:
              s = s.replace('<application', '<uses-permission android:name="android.permission.INTERNET"/>\n    <application', 1)
          if 'REQUEST_INSTALL_PACKAGES' not in s:
              s = s.replace('<application', '<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>\n    <application', 1)
          s = re.sub(r'android:icon="[^"]*"', 'android:icon="@mipmap/zfh_icon"', s)
          s = re.sub(r'android:roundIcon="[^"]*"', 'android:roundIcon="@mipmap/zfh_icon"', s)
          s = re.sub(r'android:label="[^"]*"', 'android:label="ZFH Ledger"', s)
          if 'android:icon=' not in s:
              s = s.replace('<application', '<application android:icon="@mipmap/zfh_icon"', 1)
          open(p, 'w', encoding='utf-8').write(s)
          PYM
          TARGET_KT=$(find "$APP_DIR/src/main" -name "MainActivity.kt" | head -n 1)
          cp ./MainActivity.kt "$TARGET_KT"

      - name: Build Debug APK
        run: |
          mkdir -p ~/.android
          base64 -d << 'KS' > ~/.android/debug.keystore
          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
          KS
          PROJECT_DIR=$(dirname "$(find . -maxdepth 5 -name 'settings.gradle*' | head -n 1)")
          printf 'allprojects {\n  tasks.configureEach { t ->\n    if (t.hasProperty("kotlinOptions")) { t.kotlinOptions.jvmTarget = "1.8" }\n  }\n}\n' > /tmp/fix-jvm.gradle
          cd "$PROJECT_DIR"
          if [ -f "./gradlew" ]; then
            chmod +x ./gradlew
            ./gradlew assembleDebug --init-script /tmp/fix-jvm.gradle
          else
            gradle assembleDebug --init-script /tmp/fix-jvm.gradle
          fi

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: FurnitureHisab-APK
          path: "**/build/outputs/apk/debug/*.apk"

      - name: Prepare Release APK
        run: cp $(find . -path "*/build/outputs/apk/debug/*.apk" | head -n 1) ZFH-Ledger.apk

      - name: Auto Release APK
        uses: softprops/action-gh-release@v2
        with:
          tag_name: latest
          files: ZFH-Ledger.apk
