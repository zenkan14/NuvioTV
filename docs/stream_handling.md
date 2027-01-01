# Stream handling

## Evidence boundary

The decompiled `PlayerService` exposes one suspend `GET @Url` call that returns an
obfuscated response wrapper. This does not establish redirect behavior, media-type metadata,
request headers, expiry signals, or retry rules. The VOD DTO's `url` and episode's `link`
strings do not prove that they are direct stream sources.

## Zen TV contract

[PlaybackRepository.kt](../app/src/main/java/com/nuvio/tv/data/repository/PlaybackRepository.kt)
defines `AuthorizedPlaybackSource`, `ResolvedPlaybackSource`, `StreamResolver`, and
`PlaybackRepository`. The source has a parsed HTTP(S) URL, optional caller-documented MIME
type, documented request headers, and subtitle metadata. The resolver is an injected
boundary only: there is no default implementation, URL rewriting, redirect following, or
access-control behavior.

Only a backend adapter that has verified authorization and source provenance should create
`AuthorizedPlaybackSource`. Implementations must not log raw URLs or headers, must map HTTP
and transport failures to `ContentError`, must preserve cancellation, and may handle
redirects/session expiry only as specified by the backend contract. Media3 receives a
resolved item only after this boundary succeeds.

The existing Zen player and provider-specific source handlers are unchanged. They are not
evidence for the Zina backend's redirect protocol.

## Validation and tests

OkHttp `HttpUrl` parsing excludes malformed and non-HTTP(S) URLs at this boundary. It does
not validate host authorization, response redirects, HLS/DASH/MP4 content, or session
validity; those require an approved resolver policy and integration fixtures. No fabricated
stream URL is included.
