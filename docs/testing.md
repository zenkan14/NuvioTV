# Content and playback testing

## Added focused tests

`app/src/test/java/com/nuvio/tv/data/mapper/ContentMapperTest.kt` covers malformed/blank
image URLs, empty input, stable duplicate-ID handling, and combined live filtering by
category, language, favorite, and query.

## Not run in this environment

The requested Gradle suite was attempted, but the wrapper could not start because this
machine has neither `JAVA_HOME` nor `java` on `PATH`. No compilation or unit-test pass is
claimed. Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.nuvio.tv.data.mapper.ContentMapperTest"
```

## Required tests before backend release

After an authorized API adapter and fixtures are supplied, add parser tests for missing and
null fields, malformed JSON, empty categories, invalid URLs, duplicate stable IDs,
pagination (only if documented), structured HTTP/timeout/offline results, and coroutine
cancellation. Verify stale cache behavior, favorites and playback history persistence, and
offline UI states.

Playback instrumentation requires authorized fixtures for HLS, DASH, MP4, external
subtitles, audio/subtitle track selection, documented request headers/redirects, and expired
sessions. On Android TV, test D-pad focus and Back/OK/left/right/up/down controls, control
auto-hide/reveal, channel and episode navigation, activity lifecycle, audio focus, rotation,
network recovery, hardware decoding, and player release/leak behavior. Run on both
`armeabi-v7a` and `arm64-v8a` hardware or emulators where the codec stack is representative.

No live backend, private stream, credential, or invented playback URL is used by these
tests.
