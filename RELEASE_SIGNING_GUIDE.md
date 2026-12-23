# Private Release Signing & Version Upgrade Guide

This project's `app/build.gradle.kts` is already configured to sign release builds with a private keystore using these environment variables:

- `KEYSTORE_PATH` (defaults to `my-upload-key.jks` in the project root)
- `STORE_PASSWORD`
- `KEY_PASSWORD`
- Key alias: `upload`

**Never commit `my-upload-key.jks` or passwords to GitHub.** Both `*.jks` and `*.keystore` are ignored by `.gitignore`.

## 1. Create your private release key (one time only)

Run this on your own computer:

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Back up `my-upload-key.jks` and both passwords in two safe places (for example, a password manager and an encrypted drive). If you lose this key, Android will refuse in-place updates on customer phones.

## 2. Register the release key fingerprints for Google Sign-In

Print your release key's SHA-1 and SHA-256:

```bash
keytool -list -v -keystore my-upload-key.jks -alias upload
```

Add both fingerprints to your Android app entry (`com.aistudio.gahwacafe.rkqmve`) in your cloud console before shipping the release build so Google Sign-In works smoothly on customer phones.

## 3. Add GitHub Secrets for automated signed builds

Base64-encode your keystore file:

- **macOS / Linux:** `base64 -i my-upload-key.jks | tr -d '\n'`
- **Windows PowerShell:** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))`

In GitHub, open **Settings → Secrets and variables → Actions** and add:

1. `RELEASE_KEYSTORE_BASE64` — the single-line Base64 output above
2. `RELEASE_STORE_PASSWORD` — your keystore password
3. `RELEASE_KEY_PASSWORD` — your key password

## 4. Bump versions before every update

Open `app/build.gradle.kts` and increment both fields before releasing:

```kotlin
versionCode = 2      // Always increase by +1 for every update (1 -> 2 -> 3 ...)
versionName = "1.1.0" // Human-readable version shown to customers
```

Then either run the **Build Signed Release APK & AAB** workflow manually in GitHub Actions, or push a version tag (e.g. `git tag v1.1.0 && git push origin v1.1.0`) to publish a signed release automatically.

> Note: Existing phones that currently have the **debug-signed** APK installed must uninstall once before switching to the **release-signed** APK (Android does not allow switching signing keys in place). After that, every future release-signed update with a higher `versionCode` will upgrade in place and preserve all local data.
