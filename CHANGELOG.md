# Changelog

## 2.0.0 — December 2026

### Added
- Clean Architecture with 38 use cases; every ViewModel depends on use cases only.
- Shared `NovaViewModel` base with one-off snackbar events (including Undo actions).
- Home: auto-playing parallax hero carousel, flash deals with live countdown, 3D cover-flow trending carousel, recently viewed, pull to refresh.
- Product: thumbnails, zoomable full-screen gallery, colour swatches, size guide, low-stock warning, PIN-code delivery estimate, best coupon, "Complete the look", ratings histogram, write a review.
- Bag: swipe-to-delete with undo, save for later, free-delivery meter, animated totals.
- Offers screen with coupon engine (`NOVA10`, `WELCOME`, `FLAT750`, `STYLE20`, `FREESHIP`).
- Checkout: delivery dates, wallet and net-banking (simulated), coupon in review, self-drawing confirmation with confetti.
- Orders: filters, live time-based tracking, cancel before shipping, buy again, review delivered items.
- Search: highlighted suggestions, trending searches, clear history. Listing: grid/list toggle, rating and on-sale filters, discount sort.
- Settings: clear search and browsing history. Profile: stats header, inline edit, sign-out confirmation.
- Deep links on Android and iOS for product, category, order, offers, cart and search.
- SQLDelight migration `1.sqm` (saved items, recently viewed, reviews).
- R8 minify + resource shrinking, release signing, GitHub Actions CI for Android and iOS.
- Unit tests for rules, use cases and SQLDelight repositories.

### Changed
- Navigation transitions per destination type; bottom bar hides on pushed screens.
- KDoc on every function.

## 1.0.0

- Initial KMP shopping demo: catalog, search, product, wishlist, cart, checkout, orders, profile.
