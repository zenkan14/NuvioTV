<div align="center">

  <img src="assets/brand/app_logo_wordmark.png" alt="Nuvio" width="300" />

  <p>
    A free, open-source media app for your phone, your desktop, and the TV you already own.
    <br />
    Bring your own sources. Nuvio turns them into a library with artwork, ratings, subtitles, and your place saved on every screen.
  </p>

  [Website](https://nuvio.tv) · [GitHub releases](https://github.com/NuvioMedia/NuvioTV/releases/latest) · [Support Nuvio](https://nuvio.tv/support)

</div>

## Get Nuvio TV

- [Android TV on Google Play](https://play.google.com/store/apps/details?id=com.nuvio.app)
- [Android TV APK](https://github.com/NuvioMedia/NuvioTV/releases/latest)

## Build from source

```bash
git clone https://github.com/NuvioMedia/NuvioTV.git
cd NuvioTV
# Full Nuvio app
./gradlew :app:assembleFullDebug
# Zina-focused Zen TV app
./gradlew :app:assembleZenDebug
```

Nuvio TV is built with Kotlin, Jetpack Compose, TV Material 3, and Media3. Development requires Android Studio, a JDK, and the Android SDK.

The `zen` flavor keeps the Live TV, Movies, and Series catalog UI and a Media3 HLS player while excluding the Nuvio plugin runtime and larger optional player runtimes. The PR workflow builds an arm64-v8a APK named `app-zen-arm64-v8a-debug.apk`.

For Zina-enabled builds, provide `ZINA_API_HASH`, `ZINA_API_KEY`, and `ZINA_APP_AUTH_TOKEN` as environment variables or in the untracked `local.dev.properties` file. Keep these credentials out of source control. The original Zina protocol encrypts login responses and catalog links, so configure `ZINA_RESPONSE_AES_KEY`/`ZINA_RESPONSE_AES_IV` for the response envelope, `ZINA_KEY_LOGIN_AES_KEY`/`ZINA_KEY_LOGIN_AES_IV` for the session key and category links, and `ZINA_TOKEN_AES_KEY`/`ZINA_TOKEN_AES_IV` as raw playback key/IV prefixes. The decoded session key's final eight characters are appended to each playback prefix. Response and key-login AES values accept raw strings, hex, or Base64; for unambiguous encoding, prefix a value with `hex:` or `base64:`. The token settings also accept older hex/Base64 full AES key/IV values as a fallback. Without the matching secrets, plaintext HTTP links still work, while encrypted responses/links cannot be decoded. Keep all Zina secrets out of source control.

For GitHub Actions builds, add the same `ZINA_*` settings as repository Actions secrets. The workflow passes them to Gradle without printing their values; if authentication secrets are absent, the build fails. Balancer-backed channel rows still require Zina's redirect-resolver behavior; until that contract is integrated, they show an unavailable explanation rather than silently doing nothing.

## License

[GNU General Public License v3.0](./LICENSE)
