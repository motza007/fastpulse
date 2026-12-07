# FastPulse — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.fastpulse` (v1.0.0, `targetSdk 36`)
- **Signing Keystore:** `fastpulse-release-upload.jks` (`alias: upload_key`, SHA-256 `00:F7:2F:97:A8:A7:2A:F8:3F:A0:C3:72:2F:60:78:67:7A:D4:84:55:95:0E:1E:15:EE:6B:DD:FC:A6:DA:D0:4F`)

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostFastLogicTest`):** `4 / 4 PASSED` (timer elapsed/remaining math, HMS formatter, metabolic stages `FED`->`FAT_BURN`->`KETOSIS`->`AUTOPHAGY`, water progress clamping, streak counting, `.xlsx` ZIP binary output).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 41s (R8 minified + resource shrinking + Google Play Billing `8.0.0` `ProductType.SUBS` + `FastWidgetProvider` + `ic_app_logo_3d` + adaptive mipmaps).
   - `release_out/fastpulse-release.aab`: 4,133,988 bytes (`jarsigner -verify` exit 0).
   - `release_out/fastpulse-release.apk`: 2,342,619 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Real-Device Install & Launch Check (`220333QAG`, `adb-fae1903e-lAK3vV._adb-tls-connect._tcp`):**
   - `adb install -r release_out/fastpulse-release.apk`: `Performing Streamed Install` -> `Success`.
   - `adb shell am start -n com.pmdeveloper.fastpulse/.MainActivity`: Started cleanly; `logcat` (`AndroidRuntime:E FATAL:E`) showed zero app crashes (note: physical lockscreen active during session).
4. **Visual Assets Inspection:** Inspected [icon_512.png](file:///C:/Users/pmand/Documents/Codex/fastpulse/playstore_assets/icon_512.png) and refined [screen_01_th.png](file:///C:/Users/pmand/Documents/Codex/fastpulse/playstore_assets/screen_01_th.png) — coral ring + water drop icon with zero text, crisp Thai typography inside ring without edge overlap.
