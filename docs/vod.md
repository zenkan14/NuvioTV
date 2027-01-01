# Video on demand

## Reference DTO facts

The inspected movie DTO includes ID/name, favorite, genre, description, cover/poster/
thumbnail, trailer, subtitle list, and a string `url`. Series includes analogous metadata,
a string `season`, and trailer. Episodes expose an integer episode value, string link, and
subtitle list; subtitles expose language and link strings. Movie/series home wrappers contain
lists of `RemoteVodHome`; their list wrappers expose content and additional string/integer
fields. The season wrapper is a nested list of episode lists.

These are static type facts, not authorization or semantics. A string field named `url` or
`link` is not presumed to be playable, a `season` string is not parsed as a number, and the
position of a nested list is not interpreted as an official season number.

## Zen TV boundary

Zen models are in
[ContentModels.kt](../app/src/main/java/com/nuvio/tv/data/model/ContentModels.kt), with
repository ports in [MovieRepository.kt](../app/src/main/java/com/nuvio/tv/data/repository/MovieRepository.kt)
and [SeriesRepository.kt](../app/src/main/java/com/nuvio/tv/data/repository/SeriesRepository.kt).
Optional display metadata and references are nullable. Image references are represented as
parsed OkHttp `HttpUrl` values; subtitle/trailer/content references remain opaque until
their documented types are known.

The ports express movie/series categories, catalogs, details, seasons, episodes, and
playback progress writes. They are not bound to a backend, cache, or watch-history store.
No paging request is modeled because the reference's `next` string has no documented cursor
semantics in this workspace. The existing Zen TV watch-progress/player stack remains intact.

## Completion gates

Provide a versioned API schema, authorized endpoints, nullable/required field rules, stable
movie/series/season/episode IDs, category/detail relations, the meaning of list metadata,
trailer/subtitle URL formats, and watch-progress/resume semantics before adding a network
adapter or DTO serialization names.
