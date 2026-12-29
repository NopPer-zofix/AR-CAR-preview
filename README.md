# DriveView AR

An Android app for finding a car and seeing it in your own space, with a REST API on PostgreSQL.
[PROGRESS.md](PROGRESS.md) shows what is done.

## Run the backend

You need Docker.

1. Copy `.env.example` to `.env` and fill in `DB_PASSWORD` and `JWT_SECRET`. The file says where each value comes from.
2. Run `docker compose up --build`. This starts PostgreSQL, applies the migrations and demo data, then starts the API.
3. Open <http://localhost:8080/api/v1/health>. It should show `{"status":"ok"}`.

If you change `API_PORT` in `.env`, use that port instead of 8080 in these addresses.

The API documentation is at <http://localhost:8080/docs>. To browse the database, run
`docker compose --profile tools up -d adminer` and open <http://localhost:8081> (server `db`).

### Start again with a clean database

This deletes all local data, including accounts, and loads the demo data again:

```
docker compose down -v
docker compose up --build
```

Afterwards <http://localhost:8080/api/v1/cars/count> should show `{"count":34}`.

### Change the database

Add a new file to `backend/migrations`, such as `V6__what_changes.sql`. Never edit a migration that is already on `main`.

## Run the app

Open the project in Android Studio and run it on an emulator with Google Play, with the backend running. The build reads
`API_PORT` and `GOOGLE_CLIENT_ID` from `.env`, so sync Gradle after changing them.

On Android 17, debug builds ask to access devices on the local network. Allow it, or the app cannot reach the backend.

For a real phone on the same network, set `APP_API_URL` in `.env` to your PC's address, such as
`http://192.168.1.20:8080/api/v1/`.

Check the app with:

```
./gradlew ktlintCheck detekt lintDebug testDebugUnitTest assembleDebug
```

### How sign-in works

- `DriveViewContent` shows the login screen or the app, depending on whether tokens are stored. Screens never check this
  themselves.
- `EncryptedTokenStore` keeps the access and refresh tokens, encrypted with a key from the Android Keystore.
- `TokenInterceptor` adds the access token to every request. When the API answers 401, `TokenRefresher` gets new tokens
  and repeats the request once. If the API refuses the refresh token, the user is signed out.
- For a new API, add a Retrofit interface and create it from the injected `Retrofit`. Tokens are then handled for you.
  Only `AuthApi` has its own client.
- Wrap calls in `apiCall { }`. It returns `Success`, `Rejected` with the status and invalid fields, or `Unreachable`.
- Unit tests answer with the examples in `docs/api`, so they fail when the app and the API disagree.

If Logcat shows `[28444] Developer console is not set up correctly`, `GOOGLE_CLIENT_ID` in `.env` is probably the Android
client ID. It must be the Web one. Restart the backend and rebuild the app after changing it.

If Google's window closes by itself, check the SHA-1 and package name of the Android client ID. Logcat shows the reason
under `GoogleSignIn`.

### How search and listings share data

- `SavedSearchRepository` keeps the last filters and sort order in Room. The search screen writes the filters, the
  listings screen writes the order, and both stay when the app is closed.
- `CarRepository.search` loads one page from the API and keeps it in Room. When the API cannot be reached, the listings
  show those cars with an explanation.
- The database holds only copies. After changing a table, raise the version in `AppDatabase`. The old data is then
  dropped, so no migration is needed.
- The last 50 opened car pages are kept too and shown when the API cannot be reached. A car that the API no longer has is
  removed.
- Favourites are never kept on the phone, so they cannot leak to the next user who signs in.
- `GetPriceVerdictUseCase` decides between "Great price" (10 percent or more below the market) and "Good price" (3
  percent or more).
- Database and screen tests run without a device, with Robolectric. Their first run downloads about 200 MB.

## Test the backend

You need Python 3.13, and Docker running, because the tests start their own PostgreSQL.

```
cd backend
pip install -r requirements-dev.txt
ruff check .
ruff format --check .
pytest
```

## API examples

`docs/api` holds an example request and response for every JSON endpoint, for the app's contract tests. A backend test
fails when an example no longer matches the API. After a deliberate API change, run the tests once with the environment
variable `UPDATE_EXAMPLES=1` and review the diff.

## Errors

Every error has a `detail` text. Invalid requests (422) also list the fields; `field` is `null` when the problem
is not about one field.

```json
{"detail": "Invalid request", "errors": [{"field": "email", "message": "..."}]}
```

## Google sign-in

1. In the [Google Cloud console](https://console.cloud.google.com/apis/credentials), create an OAuth client ID of type
   Web application and put it in `.env` as `GOOGLE_CLIENT_ID`.
2. Create a second one of type Android with package `com.driveview.ar` and the debug SHA-1 from
   `./gradlew signingReport`. The API does not need this ID.
3. Restart the API with `docker compose up -d`.

## Backend toolchain

The backend uses Python 3.13 with FastAPI, not the plain Java named in the roadmap. Packages are installed with pip
from pinned versions, and Flyway runs the migrations as its own Compose service.
