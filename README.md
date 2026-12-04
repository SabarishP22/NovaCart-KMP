<div align="center">

# NovaCart

**A production-style shopping app for Android and iOS, built once with Kotlin Multiplatform and Compose Multiplatform.**

Clean Architecture · MVVM · 32 screens · 38 use cases · motion-first UI · shared business logic, persistence and UI

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-1.12.2-4285F4?logo=jetpackcompose&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS-3DDC84)
![Architecture](https://img.shields.io/badge/architecture-Clean%20%2B%20MVVM-orange)
![License](https://img.shields.io/badge/license-MIT-blue)
<!-- After pushing, replace YOUR-USERNAME to show live build status: -->
<!-- ![CI](https://github.com/YOUR-USERNAME/NovaCart-KMP/actions/workflows/ci.yml/badge.svg) -->

</div>

---

## Why this project exists

NovaCart is a portfolio project that shows how a real e-commerce app can be built with **one Kotlin codebase** that ships native apps on **Android and iOS**. Everything above the platform drivers is shared: the domain rules, the use cases, the ViewModels, the SQLDelight database and the Compose UI with all of its animations.

It is deliberately built the way a production team would build it: layered architecture, dependency injection, a schema migration, R8 shrinking, release signing, deep links on both platforms, unit tests and CI. The backend, payment provider and identity provider are simulated behind interfaces, so swapping in real services touches only the data layer.

> **Demo login:** `avery@novacart.app` / `studio` — or tap **Enter with demo account**, or **Continue as guest**.

## Screenshots


<img width="1220" height="2712" alt="wishlist" src="https://github.com/user-attachments/assets/f7b26e6b-cbf4-4ebd-b4ea-48cf39287341" />
<img width="1220" height="2712" alt="profile" src="https://github.com/user-attachments/assets/9d35c995-0555-43e1-a760-b1c2397e3236" />
<img width="1220" height="2712" alt="product" src="https://github.com/user-attachments/assets/87cb0c82-2a7d-4ee4-9e15-7215631482a3" />
<img width="1220" height="2712" alt="home" src="https://github.com/user-attachments/assets/ce02a7d2-7779-4fb9-910b-3ffae02a40c3" />
<img width="1220" height="2712" alt="categories" src="https://github.com/user-attachments/assets/72f13ba2-3d31-4d04-bc94-f898c28a7e27" />
<img width="1220" height="2712" alt="cart" src="https://github.com/user-attachments/assets/7460b981-41e2-437b-b537-969012a55a9d" />



## Features

### Shopping
- **Home feed** — auto-playing hero carousel, category bubbles, **flash deals with a live countdown**, a 3D cover-flow "Trending now" carousel, new arrivals, recently viewed and an essentials grid. Pull to refresh.
- **Browse & search** — category listings, type-ahead suggestions with the match highlighted, recent and trending searches, grid/list toggle.
- **Filter & sort** — price bands, minimum rating, colour, size, in-stock, on-sale; sort by featured, newest, price, rating or biggest discount. Active filter count badge.
- **Product page** — swipeable gallery with thumbnails, full-screen **pinch / double-tap zoom** viewer, colour swatches, size chips with sold-out states, size guide sheet, **low-stock warning**, quantity limits, **PIN-code delivery estimate** (with pay-on-delivery availability), best coupon for the product, service badges, "Complete the look" quick-add, related products.
- **Ratings & reviews** — rating histogram, star filter, verified-buyer tags, **write a review** (persisted on device and merged into the product's average).
- **Wishlist** — heart anywhere, move to bag in one tap, undo on remove.

### Bag & checkout
- **Bag** — swipe-to-delete with **Undo**, live quantity stepper, **save for later** shelf, free-delivery progress meter (with confetti when unlocked), savings line, animated totals.
- **Offers** — coupon tickets showing eligibility and how much more to spend: `NOVA10`, `WELCOME`, `FLAT750`, `STYLE20`, `FREESHIP`.
- **4-step checkout** — address (add/edit/default), delivery speed with real arrival dates, payment method (card, UPI, wallet, net banking, pay on delivery — all simulated), review with coupon entry and acknowledgement.
- **Order confirmation** — self-drawing checkmark and confetti.

### After purchase
- **Orders** — filter by Active / Delivered / Cancelled, live progress per order.
- **Tracking** — animated timeline. Orders advance one stage every few minutes so the flow can be demoed live.
- **Cancel** (before shipping), **buy again**, **rate & review** delivered items.

### Account
- Sign in, sign up (with password-strength meter), guest mode, password reset (simulated), profile editing, saved addresses, notification inbox with unread badges, settings (light / dark / system theme, alert toggles, clear search & browsing history), help centre with FAQ and support tickets.

### Platform integration
- **Deep links on both platforms:** `novacart://product/{id}`, `novacart://category/{id}`, `novacart://order/{id}`, `novacart://offers`, `novacart://cart`, `novacart://search?q=linen`.
- **Reduced motion** follows Android's *Remove animations* and iOS *Reduce Motion*; every animation collapses to an instant change.
- Haptic feedback on add-to-bag, hearts and swipe thresholds.

## Motion & animation showcase

| Where | What it demonstrates |
|---|---|
| Hero carousel | Infinite `HorizontalPager`, auto-advance driven by a progress-filling indicator, **pause on drag**, per-page scale/alpha, **photo parallax** and faster-moving copy for depth |
| Trending | **3D cover-flow**: `rotationY` + `cameraDistance` + scale/alpha from page offset |
| Flash deals | Live countdown where **each digit rolls** independently (`AnimatedContent`) |
| Product page | Gallery parallax + zoom while swiping, collapsing top bar driven by scroll (`derivedStateOf`), pulsing low-stock dot, staggered rating bars |
| Add to bag | Button **morphs into a tick** (width spring + crossfade), haptic, Canvas **confetti** with gravity |
| Wishlist heart | Spring pop from 0.6×, expanding ring burst |
| Bag | **Swipe-to-delete** with threshold haptic and growing bin icon, animated rupee totals, free-delivery progress bar |
| Navigation | Custom transitions: push slides, pop shrinks, tab switches cross-fade; bottom bar slides away on pushed screens; spring-driven tab pill and badge pop |
| Confirmation | Checkmark that **draws itself** (arc sweep then two stroke segments) |
| Tracking | Timeline connector grows step by step, dots spring in, current step pulses |
| Everywhere | Staggered entrance (`enterRise`), press-scale on every card/button, shimmer skeletons, rotating search hint, floating empty-state icons |

All of it lives in [`core/designsystem`](shared/src/commonMain/kotlin/com/dev/novacart/core/designsystem) and respects `NovaTheme.motion.reduced`.

## Architecture

```mermaid
flowchart TB
  subgraph Platform["Platform hosts"]
    A[androidApp<br/>MainActivity] 
    I[iosApp<br/>SwiftUI ContentView]
  end
  subgraph Shared["shared (Kotlin Multiplatform)"]
    direction TB
    UI["Presentation<br/>Compose screens · ViewModels (MVVM) · Navigation"]
    UC["Domain<br/>Use cases · pure business rules · models · repository interfaces"]
    DATA["Data<br/>SQLDelight repositories · mock catalog · simulated payment · Ktor"]
    UI --> UC --> DATA
  end
  A --> UI
  I --> UI
  DATA --> DB[(SQLite)]
```

**Dependency rule:** presentation → domain ← data. The domain layer has no Compose, Koin or SQLDelight imports; it only declares interfaces that the data layer implements.

| Layer | Package | Responsibility |
|---|---|---|
| Presentation | `feature/*`, `navigation`, `core/presentation` | One `ViewModel` per screen exposing an immutable `StateFlow<UiState>`; one-off snackbar events through a channel; Compose screens are stateless renderers that send intents back to the ViewModel |
| Domain | `domain/usecase` | 38 single-purpose use cases (`ObserveHomeFeedUseCase`, `PlaceOrderUseCase`, `CancelOrderUseCase`, …) — the only thing ViewModels depend on |
| Domain | `domain/logic` | Pure, fully unit-tested rules: cart maths, coupon engine, filters, validation, delivery estimates, rating histograms, order tracking |
| Domain | `domain/model`, `domain/repository` | Models and repository contracts |
| Data | `data/repository` | SQLDelight-backed repositories with a `Mutex` per store, mock catalog and promotions, simulated payment gateway |
| Design system | `core/designsystem` | Tokens (colour, type, spacing, shape, motion), components, carousels and effects |
| DI | `di/Modules.kt` | Koin modules split by layer: `dataModule`, `domainModule`, `presentationModule` |

### MVVM data flow

```
Screen ──intent──▶ ViewModel ──calls──▶ UseCase ──▶ Repository ──▶ SQLDelight / mock API
  ▲                    │
  └──── StateFlow<UiState> (immutable) ◀── combine(...) of repository flows
```

### Production details
- **Money is `Long` paise** end to end; one `CartCalculator.quote` prices both the bag and checkout so totals can never disagree.
- **SQLDelight schema migration** (`migrations/1.sqm`) upgrades v1 installs to v2 without losing carts, orders or accounts.
- **Concurrency-safe repositories** — each store serialises writes with a `Mutex` and publishes state only after the transaction commits.
- **Cancellation-aware** catalog refresh (rethrows `CancellationException`).
- **R8 minify + resource shrinking** with keep rules for kotlinx.serialization and type-safe routes; release signing from `keystore.properties` or CI secrets.
- **Accessibility** — 48 dp touch targets, semantic headings, content descriptions, reduced-motion support.
- **Every function is documented** with KDoc.

## Deep links

A deep link is a URL that opens the app directly on a specific screen, the way a product link shared on WhatsApp opens a shopping app on that product instead of its home screen.

| Link | Opens |
|---|---|
| `novacart://product/{id}` | Product page |
| `novacart://category/{id}` | Category listing |
| `novacart://order/{id}` | Order details |
| `novacart://offers` | Offers & coupons |
| `novacart://cart` | Bag |
| `novacart://search?q=linen` | Search results |

**How it works.** Each platform only receives the URL; parsing and navigation are shared Kotlin code.

1. **Android** — `AndroidManifest.xml` registers the `novacart` scheme; `MainActivity` forwards the link on launch and on new intents.
2. **iOS** — `Info.plist` registers the scheme; `ContentView.swift` forwards it with `.onOpenURL`.
3. **Shared** — [`DeepLinks.kt`](shared/src/commonMain/kotlin/com/dev/novacart/navigation/DeepLinks.kt) turns the URL into a type-safe route, and `MainScaffold` navigates to it. A link opened before sign-in waits until the shopper is in.

**Why it matters in a shopping app:** push notifications ("your order shipped" → order screen), marketing emails and SMS (→ offers), and product sharing between friends. The parser is covered by unit tests.

## Continuous integration

Every push and pull request runs [`.github/workflows/ci.yml`](.github/workflows/ci.yml) on GitHub Actions:

| Job | Runner | What it checks |
|---|---|---|
| Android | Ubuntu | Shared unit tests (including SQLDelight on JVM), then builds the debug APK and uploads it with the test reports |
| iOS | macOS | Shared tests on the iOS simulator, links the `Shared` framework, then attempts a full Xcode simulator build |

**Why it matters:** a broken build or failing test shows up immediately as a ❌ on the commit, the iOS side is verified on a real Mac even when developing on Windows, and anyone can download a ready-to-install APK from the **Actions** tab without building the project.

## Tech stack

| Area | Library |
|---|---|
| Language | Kotlin 2.4.21 (Multiplatform) |
| UI | Compose Multiplatform 1.12.2, Material 3 |
| Navigation | Navigation Compose 2.10 (type-safe `@Serializable` routes) |
| DI | Koin 4.2 (`factoryOf` / `viewModelOf`) |
| Persistence | SQLDelight 2.4 (Android + native drivers) |
| Networking & images | Ktor 3.6, Coil 3.6 |
| Async | Kotlin Coroutines & Flow 1.11 |
| Serialization / time | kotlinx-serialization 1.13, kotlinx-datetime |
| Testing | kotlin-test, kotlinx-coroutines-test, SQLDelight JDBC driver |
| CI | GitHub Actions (Ubuntu + macOS) |

Versions are pinned in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Getting started

### Requirements
- **JDK 21** (the Gradle daemon is pinned to Azul Zulu 21 in `gradle/gradle-daemon-jvm.properties`)
- **Android Studio** (latest stable) with **Android SDK platform 37**
- For iOS: a **Mac** with **Xcode 16+** and the Kotlin Multiplatform plugin for Android Studio (optional but recommended)

### Run on Android
1. Clone the repo and open the root folder (the one with `settings.gradle.kts`) in Android Studio.
2. Let Gradle sync — the wrapper downloads Gradle 9.5.1.
3. Pick the **androidApp** run configuration and run on an emulator or device (API 24+).

From the command line:

```bash
./gradlew :androidApp:assembleDebug          # APK → androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug           # install on a connected device
```

### Run on iOS
1. On a Mac, open `iosApp/iosApp.xcodeproj` in Xcode (or pick the **iosApp** configuration in Android Studio).
2. Choose an iPhone simulator and press **Run**. The Xcode build phase calls `./gradlew :shared:embedAndSignAppleFrameworkForXcode` to build the shared framework.
3. For a physical device, set your `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`.

### Try the deep links

```bash
# Android
adb shell am start -W -a android.intent.action.VIEW -d "novacart://product/minimal-watch" com.dev.novacart.debug
# iOS simulator
xcrun simctl openurl booted "novacart://offers"
```

### Run the tests

```bash
./gradlew :shared:testAndroidHostTest       # common + SQLDelight tests on the JVM
./gradlew :shared:iosSimulatorArm64Test     # common tests on the iOS simulator (macOS only)
```

The suite covers the cart and coupon engine, filters and sorting, validators, delivery estimates, rating maths, deep-link parsing, the full checkout journey, cancel/re-order, save-for-later, and SQLDelight persistence against a real in-memory SQLite database.

### Release build

```bash
./gradlew :androidApp:assembleRelease
```

Create a git-ignored `keystore.properties` in the project root to sign with your own key (otherwise the debug key is used so the build still succeeds):

```properties
storeFile=/absolute/path/to/release.jks
storePassword=••••
keyAlias=novacart
keyPassword=••••
```

CI can supply the same values through `NOVACART_KEYSTORE_PATH`, `NOVACART_KEYSTORE_PASSWORD`, `NOVACART_KEY_ALIAS` and `NOVACART_KEY_PASSWORD`.

## Demo data

| | |
|---|---|
| Account | `avery@novacart.app` / `studio` (seeded with two Kochi addresses, a delivered order `NC-10428` and wishlist items) |
| Coupons | `NOVA10` 10% off · `WELCOME` ₹500 off over ₹2,000 · `FLAT750` ₹750 off over ₹7,500 · `STYLE20` 20% off over ₹10,000 (max ₹3,000) · `FREESHIP` free delivery |
| Delivery | Standard ₹149 (free over ₹5,000) · Express ₹249 · Overnight ₹399 |
| PIN codes | `682001` (2 days) · `560001` (3 days) · `110001` (4 days) · `781001` (5 days, prepaid only) |

## What is simulated

This is a showcase, not a live store. The **catalog** is an in-memory mock behind `CatalogRemoteDataSource` (product photos load from Unsplash, so images need internet), **payments** go through `SimulatedPaymentGateway` (no card data is ever collected), **accounts** are stored locally, and **order fulfilment** is time-based. Each of these is an interface, so a real backend can replace it without touching the domain or UI.

## Project structure

```text
NovaCart/
├── androidApp/                 Android host (MainActivity, Application, manifest, R8 rules)
├── iosApp/                     Xcode project and SwiftUI host
├── shared/
│   └── src/
│       ├── commonMain/kotlin/com/dev/novacart/
│       │   ├── core/           designsystem (tokens, components, carousels, effects), presentation, util, platform
│       │   ├── domain/         model, repository (interfaces), logic (pure rules), usecase
│       │   ├── data/           repository (SQLDelight), mock, payment, network
│       │   ├── feature/        entry, home, catalog, product, cart, offers, checkout, orders, profile
│       │   ├── navigation/     routes, NavHost + transitions, deep links
│       │   └── di/             Koin modules per layer
│       ├── commonMain/sqldelight/   schema + migrations
│       ├── androidMain/ · iosMain/  SQLite driver, HTTP engine, reduced-motion flag
│       └── commonTest/ · androidHostTest/
├── .github/workflows/ci.yml    Android + iOS CI
└── gradle/libs.versions.toml   version catalog
```

## Roadmap
- Real backend (Ktor client is already wired) and payment provider integration
- Shared-element transitions from product cards into the product page
- Compose UI tests for the checkout journey; screenshot tests
- Localisation (Hindi, Tamil) and right-to-left layout checks
- Tablet / foldable two-pane layouts

## Author

**Sabarish P** — Android & Kotlin Multiplatform developer (Kotlin, Jetpack Compose, Compose Multiplatform).

## License

Released under the [MIT License](LICENSE). Product photography is loaded from Unsplash and remains subject to the Unsplash licence.
