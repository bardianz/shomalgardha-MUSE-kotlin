# شمال گرد ها — Shomalgardha Android

Premium **native** Android app (Kotlin + Jetpack Compose). No WebView anywhere —
every screen is built natively from the live WordPress REST API of
<https://www.shomalgardha.ir/>.

- Package / applicationId: `ir.shomalgardha.android`
- App name: **شمال گرد ها**
- minSdk 24 · target/compileSdk 35 · JDK 17 · AGP 8.7.3 · Kotlin 2.0.21
- Fully RTL Persian UI with bundled Vazirmatn font (OFL).

## Build

Open the project in Android Studio (it will fetch the Gradle 8.9 wrapper and
dependencies), or from a terminal with JDK 17 + Android SDK 35 installed:

```bash
./gradlew :app:assembleDebug      # Windows: gradlew.bat :app:assembleDebug
./gradlew :app:installDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## API (verified live)

| Data | Endpoint | Notes |
|---|---|---|
| Cafes | `GET /wp-json/shomalgardha/v1/cafes?per_page=100` | `{items,total,pages}`; `lat`/`lng` are numeric strings or `null`; fields: city, features (with emoji icons), phone, instagram, hours, address, menu_url, pros/cons, featured… |
| Places | `GET /wp-json/shomalgardha/v1/places?per_page=100` | same shape |
| Cities | `GET /wp-json/shomalgardha/v1/cities` | `cafe_count`, `place_count`, … |
| Config | `GET /wp-json/shomalgardha/v1/config` | site info + cities + blog categories |
| Articles | `GET /wp-json/wp/v2/posts?per_page=20&page=N&_embed=1` | featured image + categories via `_embedded`; `date_fa` included |
| Fallback | `GET /wp-json/wp/v2/cafes|places?…&_embed=1` | used automatically if a custom endpoint fails; reads `meta.sg_lat/sg_lng/…` |

> Gotcha found during verification: on the custom endpoints `?page=2` **without**
> `per_page` returns an empty items list — the app always sends both.

Content is never hardcoded: cafes, places, articles and cities are fetched at
runtime, cached in memory (10 min TTL) layered over OkHttp's disk cache, with
loading / error / pull-retry states. WordPress HTML (`content.rendered`) is
parsed with Jsoup into native Compose blocks (headings, rich paragraphs with
clickable links, images, quotes, lists).

## Screens

1. **Home** — forest-gradient hero pager (featured cafes), live stats, city
   chips, cafe & place rails, nearby CTA, latest articles.
2. **Cafe List** — search (name/address/features) + city filter + featured-only.
3. **Cafe / Place Details** — hero image, info card (address, hours, phone,
   best-for), feature chips, pros/cons, native article body, sticky actions:
   routing (geo intent → Maps), call, menu, Instagram, website, share.
4. **Nearby Cafes** — foreground location requested **only on this screen**;
   cafes without valid coordinates are excluded; haversine distance in Persian,
   sorted nearest-first, radius filters (5/20/50 km), states for denied
   permission, GPS off (falls back to last known fix), and no-fix.
5. **Articles** — paginated WP posts with category filter + search + load-more.
6. **Article Details** — native reader (no WebView), external site link.
7. **Places** — tourist attractions, same list/detail experience.
8. **Cities** — directory with counts; tapping a city shows its cafes & places.

## Structure

```
app/src/main/java/ir/shomalgardha/android/
  MainActivity.kt            (ShomalgardhaApp + entry activity)
  data/api/ApiClient.kt      Retrofit services + OkHttp cache
  data/model/Models.kt       verified DTOs, domain Venue/Article, WP fallback mapping
  data/model/HtmlContent.kt  Jsoup -> Compose content blocks
  data/repository/           ContentRepository (TTL cache + fallback), PostRepository (paging)
  location/LocationProvider.kt  Fused location (foreground only)
  ui/Navigation.kt           NavHost + floating forest bottom bar (center = Nearby)
  ui/ViewModels.kt           MVVM view models + UiState
  ui/components/             cards, chips, HTML reader, Persian number/distance utils
  ui/screens/                Home, lists, details, nearby, articles, cities
  ui/theme/Theme.kt          Shomal palette (forest/sea-glass/amber/paper) + Vazirmatn
```

## Permissions

`INTERNET`, `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (foreground only,
runtime-requested from Nearby; **no background location**).
