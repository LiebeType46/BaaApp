# B&A System Repository

[言語対応一覧](docs/language-support.md)

## Debug build information

Run `./gradlew assembleDebug` (Windows: `.\gradlew.bat assembleDebug`) to build the APK
and generate `app/build/reports/apk/debug/build-info.json`.
The report records the APK filename, version code, version name and SHA-256, plus the
Git commit and whether the working tree has uncommitted changes. Git fields are null
when Git information is unavailable. The report and APK are local build outputs.
