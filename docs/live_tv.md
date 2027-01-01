# Live TV

## Reference DTO facts

The decompiled category fields are `id: Int`, `name: String`, `countStreamOn: Int`,
`countTimeShiftOn: Int`, `download: String`, `icon: String`, `icon2: String` (wire name
`icon_2`), and `sub: Int`. A subcategory has `id: Int`, `name: String`, `flag: String`, and
`languageId: Int`; it has no parent ID field. A channel has an integer `id`, name/url/icon
strings, favorite boolean, language/order/sub integers, `replayDelay: Long`, and string
`prefix`, `timeShift`, `type`, and `additional`, plus an integer `auth` whose purpose is
unknown. See [api_mapping.md](./api_mapping.md) for Retrofit and response details.

The existence of these fields is not an approved service contract. In particular, this
document does not assign semantics to `sub`, `auth`, `prefix`, `additional`, or any URL-like
field.

## Zen TV boundary

The neutral models and repository port are
[ContentModels.kt](../app/src/main/java/com/nuvio/tv/data/model/ContentModels.kt) and
[LiveRepository.kt](../app/src/main/java/com/nuvio/tv/data/repository/LiveRepository.kt).
`filterLiveChannels` combines category/subcategory, language, favorite, search, and optional
source-order filters. Equal sort positions retain input order; missing order values sort
after defined values. `ContentMapper.distinctByStableId` keeps the first item for each ID.

The repository port includes categories, subcategories, channels, favorites, recently
watched items, and playback-history writes. It has no network/local-storage implementation
yet. The backend does not document these operations in the workspace, and adding a Retrofit
request or persistence policy would guess behavior.

## Completion gates

To bind live data, provide the authorized origin and routes, category/subcategory parent
semantics, complete field/nullability rules, stable ID lifecycle, favorite/history ownership,
filter language values, ordering rules, paging support, and offline retention policy. The
current model does not resolve `channelUrl`; only a documented playback contract may do so.
