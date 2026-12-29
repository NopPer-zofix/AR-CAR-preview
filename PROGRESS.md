# Progress

Tracks the phases in [the roadmap](DriveView_AR_Android_roadmap.pdf). Last updated: 2026-12-29.

| Phase | Status |
| --- | --- |
| 0. Foundations | Code done, gate open |
| 1. Skeleton and design system | Code done, gate open |
| 2. Backend and database | Code done, gate open |
| 3. Accounts and discovery | Done |
| 4. Car page and price intelligence | In progress |
| 5. AR preview | Not started |
| 6. Car recognition | Not started |
| 7. Alerts and contact | API done, app not started |
| 8. Hardening and release | Not started |

## Changes from the roadmap

- The backend uses Python (FastAPI) instead of plain Java.
- Kotlin is 2.4.21 because Hilt 2.61 does not support 2.5.
- Compose BOM is 2026.09.00 because Compose 1.13 needs SDK 37.1.

## Phase 0. Foundations

- [x] Android project builds with the Gradle wrapper
- [x] Version catalog
- [x] `docker compose up` starts the database, migrations and API
- [x] CI workflow and pull request template written
- [x] First commit pushed and CI green on GitHub
- [x] Backend setup, clean reset and toolchain written in the README
- [ ] Clean database reset tried once from the README
- [x] Google sign-in client IDs
- [ ] ARCore phone confirmed

## Phase 1. Skeleton and design system

- [x] Theme with the roadmap colours and Manrope
- [x] Shared buttons, chips, car card and bottom navigation
- [x] Six placeholder screens reachable, checked on the emulator
- [x] Hilt injects the search ViewModel
- [ ] Theme compared with Figma

## Phase 2. Backend and database

- [x] Schema and 34 demo cars
- [x] Register, login, refresh
- [x] Google sign-in endpoint, tested with mocked Google responses only
- [x] Car search, count, price histogram and details
- [x] Favourites, price alerts and viewing requests
- [x] Model and image serving, with placeholder files
- [x] One JSON error format and request logging
- [x] Cache headers on models and images
- [x] Main queries checked with EXPLAIN on 200,000 cars; index added for the newest-first sort
- [ ] Google sign-in tested with a real client ID
- [x] Backend tests green in CI
- [x] Example requests and responses in `docs/api`, checked by a test

## Phase 3. Accounts and discovery

- [x] Network module with error mapping (1.6); no fake API, because the real one is ready
- [x] Login and sign-up screens connected to the API (FR1)
- [x] Encrypted token storage, refresh and sign-out
- [x] Sign-up and sign-in checked on the emulator against the real API
- [x] Search filters, live match count and price histogram (FR2)
- [x] Search screen checked on a device
- [x] Listings from the API with photos, badges, sorting and paging (FR3)
- [x] Offline cache and saved filters with Room
- [x] Tests for the database, repository, ViewModels and listings screen
- [x] Acceptance check on a device: filters kept, offline start, sorting and paging

## Phase 4. Car page and price intelligence

- [x] Car page with gallery, full characteristics and dealer (FR4)
- [x] Car page checked on a device
- [x] Price compared with the market (FR5)
- [ ] Price thresholds confirmed with the supervisor
- [x] Favourites on the car page
- [x] Viewed cars open without a connection
- [x] Walk from login to car page checked on a device
- [ ] Walk recorded for M2

## Phase 5. AR preview (FR6)

- [ ] Licensed GLB car models to replace the placeholders
- [ ] ARCore availability check and camera permission
- [ ] Plane detection and 1:1 placement
- [ ] Colour, rotation, doors and interior controls
- [ ] Scale checked on a real phone

## Phase 6. Car recognition (FR10)

- [ ] Recognition screen added to Figma
- [ ] Classifier approach and accuracy target chosen
- [ ] At least 20 test photos per supported model
- [ ] Camera preview, car detection and make/model classifier
- [ ] Result sheet linked to matching listings

## Phase 7. Alerts and contact

- [x] Price alert and viewing request endpoints
- [ ] Background sync and local notifications (FR7)
- [ ] Contact and booking in the app (FR8)

## Phase 8. Hardening and release

- [ ] Email ownership check: today anyone can register an address they do not own
- [ ] Login limit behind a proxy: today a stranger may lock an account for 15 minutes
- [ ] HTTPS, limited database user, backup and restore test
- [ ] Accessibility and performance checks
- [ ] Hosting for the demo chosen
- [ ] Signed release APK tested on a fresh phone
- [ ] Privacy note and demo script
