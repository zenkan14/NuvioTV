# API mapping and reference audit

## Evidence and authorization

This is a static map of the named APKTool Smali classes, not an API specification. The
decompiled Retrofit interfaces use caller-supplied full URLs; they do not establish approved
Zen TV endpoint paths, query parameters, authentication, rate limits, or request ownership.
No written backend authorization or versioned API contract was found in the inspected
workspace. The table therefore records interface shapes but deliberately does not reproduce
route or authentication values.

## Live

### `ResponseService`

Every listed method is a Retrofit `GET` with `@Url String`; all are Kotlin suspend functions.

| Method | Declared result |
|---|---|
| `getResponse(url)` | `RemoteResponse` |
| `getChannelsResponse(url)` | `Response<JsonElement>` |
| `getTime(url)` | `RemoteTime` (`time: Long`) |
| `addToFavorite(url)` / `deleteFromFavorite(url)` | `RemoteFavoriteResponse` (`message: String`, `status: Int`) |
| `getHostUpdate(url)` | `Response` of an obfuscated model; concrete type not established |
| `getSubCategoryList(url)` | `List<RemoteSubCategory>` |

`RemoteResponse` is an optional-field aggregate containing live category data, a subcategory
configuration value, VOD home/list configuration, and filter/configuration data. It also
contains account/auth-related fields; those fields are intentionally not copied into Zen TV
models or enumerated here. Relevant content types include nullable `List<RemoteCategory>`,
`RemoteMovieResponse?`, and `RemoteSeriesResponse?`. `RemoteMovieResponse` has
`movieHome: List<RemoteVodHome>` and `movieList: String`; the series counterpart has
`seriesHome: List<RemoteVodHome>` and `seriesList: String`. Their exact response fields do
not define the destinations' semantics or authorization.

### Live model fields

| Class | Declared fields and Kotlin types | Notes |
|---|---|---|
| `RemoteCategory` | `id: Int`, `name: String`, `countStreamOn: Int`, `countTimeShiftOn: Int`, `download: String`, `icon: String`, `icon2: String`, `sub: Int` | `icon2` serializes as `icon_2`; the other listed fields use their property names. |
| `RemoteSubCategory` | `id: Int`, `name: String`, `flag: String`, `languageId: Int` | No parent-category ID is present in this DTO. |
| `RemoteChannel` | `id: Int`, `channelName: String`, `channelUrl: String`, `favorite: Boolean`, `icon: String`, `language: Int`, `order: Int`, `prefix: String`, `replayDelay: Long`, `sub: Int`, `timeShift: String`, `type: String`, `additional: String`, `auth: Int` | JSON names include `channel_name`, `channel_url`, `reply` for `replayDelay`, and `timeshift`. `auth` is only an observed integer field; its meaning is unknown and is not implemented. |

The DTOs declare these values non-null. That is not evidence that the actual server always
supplies them: the DTOs may fail or receive defaults during deserialization. The neutral Zen
models make non-identity metadata nullable; an authorized adapter must define missing-ID
handling and mapping.

### Repository and UI relationships

- No standalone `LiveRepositoryImpl.smali` was found. Generated coroutine/lambda classes
  whose names include `LiveRepositoryImpl` exist, but do not recover its complete source.
- The `LiveRepository` domain interface is present, but its four method names and return
  metadata are R8-obfuscated.
- `CategorySynchronizer` is a Hilt-assisted `CoroutineWorker`; its implementation details
  are obfuscated and provide no authorized schedule/API contract.
- `ChannelsFragment` is a Hilt Android fragment extending an obfuscated base, with view
  binding plus action-header and heartbeat listener interfaces.

## VOD

### `VodResponseService`

All five are suspend Retrofit `GET @Url String` methods returning `JsonObject`:
`getMovieResponse`, `getMovieDetails`, `getSeriesResponse`,
`getSeriesSeasonsResponse`, and `getSeriesDetails`. No route, request parameters, or typed
error schema is declared at this boundary.

| Class | Declared fields and types |
|---|---|
| `RemoteMovie` | `id: String`, `favorite: Boolean`, `genre: String?`, `name: String`, `cover: String`, `trailer: String?`, `poster: String`, `subtitle: List<RemoteSubtitle>`, `thumbnail: String`, `url: String`, `description: String` |
| `RemoteSeries` | `id: String`, `favorite: Boolean`, `genre: String?`, `name: String`, `cover: String`, `trailer: String?`, `poster: String`, `season: String`, `thumbnail: String`, `description: String` |
| `RemoteEpisode` | `episode: Int`, `link: String`, `subtitle: List<RemoteSubtitle>` |
| `RemoteSubtitle` | `language: String`, `link: String` |
| `RemoteSeasonResponse` | `season` serializes to `seasons: List<List<RemoteEpisode>>` |
| `RemoteMovieResponse` | `movie-home: List<RemoteVodHome>`, `movie-list: String` |
| `RemoteSeriesResponse` | `series-home: List<RemoteVodHome>`, `series-list: String` |
| `RemoteMovieListResponse` | `content: List<RemoteMovie>`, `count: Int`, `id`, `limit`, `name`, `next`: `String` |
| `RemoteSeriesListResponse` | `content: List<RemoteSeries>`, `count: Int`, `id`, `limit`, `name`, `next`: `String` |

The list wrappers' presence does not establish paging behavior. A field named `url`, `link`,
`next`, or `season` is not treated as a resolved playback URL, next-page token, or season
number without the backend contract.

`MoviesRepository` and `SeriesRepository` are domain interfaces extending `VodRepository`;
their method names are obfuscated in the inspected interface files. No readable
implementation class or authorized mapping was established. `MoviePlayerFragment` and
`SeriesPlayerFragment` are Zina UI fragments based on obfuscated Android fragment classes;
the decompile does not provide an independent Zen contract.

## Playback

`PlayerService.getRedirectLink(url)` is a suspend Retrofit `GET @Url String` returning
`Response<Lu52>`, where `Lu52` is an obfuscated response type. This declaration alone does
not prove that a redirect occurs, how a `Location` value is consumed, what response codes are
accepted, or how authentication/expiry is handled. No redirect behavior is copied.

## Zen TV binding status

Zen TV already has Retrofit/OkHttp clients for its existing integrations and a pre-existing
Zina catalog path. This task adds only neutral repository contracts; no new API methods,
credentials, endpoint configuration, or Zina-specific DTO parser are introduced. A signed
backend contract and authorization are required before binding any repository.

The requested `LiveApi`, `VodApi`, and `PlaybackApi` Retrofit methods are intentionally not
created: without approved URLs, schemas, and an authorized origin, even a generic
caller-supplied-URL client would not satisfy the requirement to integrate only approved
operations. The repository interfaces are integration ports, not a claim that the backend
operations exist or have been authorized.
