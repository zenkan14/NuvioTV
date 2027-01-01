# Content architecture

## Ownership and boundary

Zen TV already has its own Kotlin/Compose data and playback architecture. The inspected
catalog implementation lives under `data/zina/` and `ui/screens/zina/`; the playback
implementation lives under `ui/screens/player/` and uses a custom Compose surface with
Media3. These remain unchanged.

The new neutral domain boundary is under:

- `app/src/main/java/com/nuvio/tv/data/model/ContentModels.kt`
- `app/src/main/java/com/nuvio/tv/data/mapper/`
- `app/src/main/java/com/nuvio/tv/data/repository/`

It does not depend on Zina classes or credentials. Models keep optional metadata nullable,
image URLs are accepted only when OkHttp parses them as HTTP(S), duplicate IDs can be
removed in stable first-seen order, and an empty collection remains a valid result.
`ContentMapper.requireStableId` fails explicitly for a missing/blank ID without including
payload data in its error.

```text
Authorized backend adapter (not bound; contract required)
           │
           ├── LiveRepository ─── LiveCategory / LiveSubCategory / LiveChannel
           ├── MovieRepository ── CatalogCategory / Movie / MovieDetails
           ├── SeriesRepository ─ Series / Season / Episode
           └── PlaybackRepository ─ StreamResolver ─ Media3 player
                  │
             ContentResult<T>
             success / stale success / typed failure
```

Repository APIs are suspend functions so coroutine cancellation can propagate. Implementors
must preserve cancellation, use the app's configured OkHttp timeouts, return cached data as
`Success(isStale = true)` when policy permits, and avoid logging credentials, headers, raw
playback URLs, or private content metadata. No route, backend adapter, cache implementation,
or background worker is bound until the API contract and authorization are supplied.

## Existing implementation to preserve

Zen TV already contains a `ZinaCatalogRepository`, parser, view model, and catalog screen.
That implementation has protocol-specific assumptions and must not be used as evidence that
the decompiled Zina contract is authorized or complete. It was not changed in this task.
Likewise, Zen TV already has a large Media3/Compose player and player lifecycle controller;
adding a parallel player would duplicate working behavior.

## Unresolved design inputs

- Written authorization for the backend and the production/test origins.
- Versioned request/response schema, nullability rules, error and pagination semantics.
- Stable IDs and relations for live categories, subcategories, channels, seasons, and episodes.
- Approved device/account enrollment, request headers, and expiry/revocation behavior.
- Documented playback source types, redirects, request headers, expiry/retry behavior, and
  subtitle rules.
- Cache retention, favorite/history synchronization, offline conflict, and privacy policies.

## ARM and build

Zen TV's current Android build supports `armeabi-v7a` and `arm64-v8a` (as well as x86 ABIs).
The new model/contracts are pure Kotlin plus existing OkHttp types and add no native code.
No NDK or ABI changes are required.
