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
./gradlew :app:assembleFullDebug
```

Nuvio TV is built with Kotlin, Jetpack Compose, TV Material 3, and Media3. Development requires Android Studio, a JDK, and the Android SDK.

For Zina-enabled builds, provide `ZINA_API_HASH`, `ZINA_API_KEY`, and `ZINA_APP_AUTH_TOKEN` as environment variables or in the untracked `local.dev.properties` file. Keep these credentials out of source control; builds without them omit the corresponding authentication fields. Optional local token decryption can be enabled with `ZINA_TOKEN_AES_KEY` and `ZINA_TOKEN_AES_IV` (hex or Base64); without both, tokenized content links are fetched directly. The GitHub Full Debug artifact is arm64-v8a-only and uses code/resource shrinking to avoid bundling other ABIs and unused code.

## License

[GNU General Public License v3.0](./LICENSE)
