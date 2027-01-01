# Player architecture

## Existing Zen TV player

Zen TV already uses an independent, custom Compose player in `ui/screens/player/`. The
screen hosts Media3 `PlayerView` with custom controls and overlays; `PlayerViewModel` owns
`PlayerRuntimeController`, which coordinates the ExoPlayer instance, media session,
track/subtitle preferences, recovery, watch progress, and provider integrations. The
runtime controller has an explicit lifecycle/release path. This implementation was not
replaced or duplicated with a second `ZenPlayer` tree.

The screen has D-pad and Enter/OK key handling, Back handling, and a lifecycle observer.
Existing overlays include audio/subtitle selection and episode navigation. The project also
contains extensive subtitle, track-selection, error-recovery, and engine lifecycle helpers.
These observations are from current Zen TV source; they do not imply that every requested
live-channel or Zina-specific UX path is integrated.

## Requested component mapping

| Requested component | Existing Zen counterpart / status |
|---|---|
| `ZenPlayer.kt` | `ui/screens/player/PlayerScreen.kt` (custom Compose screen) |
| `ZenPlayerController.kt` | `PlayerRuntimeController` and lifecycle/track/error extensions |
| `ZenPlayerState.kt` | State exposed by the existing player controller/ViewModel |
| `ZenTrackSelector.kt` | Existing track-selection controller and audio selection overlay |
| `ZenSubtitleManager.kt` | Existing subtitle repository, subtitle manager utilities, and selection overlay |
| `ZenPlaybackSession.kt` | Existing Media3 session/lifecycle/controller integration |
| `ZenPlaybackRepository.kt` | New `data/repository/PlaybackRepository.kt` interface only; no authorized backend resolver is bound |

No separate same-named classes were added: introducing a parallel player would risk duplicate
ExoPlayer instances and regressions in the existing player.

## Outstanding integration

Before connecting a live channel/movie/episode to the player, supply an authorized
`StreamResolver` implementation and documented MIME type, request-header, redirect, expiry,
subtitle, and retry rules. Validate hardware decoding, HLS/DASH/MP4, audio focus,
background/foreground behavior, rotation, and channel switching on both ARMv7 and ARM64
devices; source review alone does not establish runtime compatibility.
