# Terb Delivery (ተርብ ዴሊቨሪ)

Android app for food, grocery and parcel delivery in Addis Ababa. One app, three roles:

| Role | What they do |
|---|---|
| Customer | Browse shops, order, send parcels, follow the courier, rate |
| Shop | Accept or reject orders, mark them ready, edit the menu, open/close |
| Courier | Apply, go online, take jobs, share live location, deliver with a 4-digit code |

Languages: Amharic, English, Afaan Oromoo, Tigrinya, Somali.

## Try it now (demo mode)

```
./gradlew :app:assembleDebug      # Windows: gradlew.bat :app:assembleDebug
```

Without a Firebase project the app runs in demo mode: a red banner is shown, orders stay on
the phone, and one person can play all three roles. Release builds refuse to run this way.

**To go live, follow [docs/SETUP.md](docs/SETUP.md).** What was found and changed: [docs/REVIEW.md](docs/REVIEW.md).

## How it fits together

```
app/src/main/java/com/example/
  data/Backend.kt          what the app needs from a server
  data/FirebaseBackend.kt  the real one (Firebase Auth + Firestore)
  data/DemoBackend.kt      in-memory stand-in
  data/OrderMapper.kt      app models <-> Firestore documents
  ui/viewmodel/            all app state and actions
  ui/screens/              one file per screen
  location/                courier live location (foreground service)
firebase/
  firestore.rules          who may do what; re-checks every price
  test/                    rule tests
  seed.mjs                 loads fees and sample shops
```

The app is never trusted with money. `firestore.rules` recalculates each order from the shop's
own menu and the fees in `config/app`, and ties every status change to one role.

## Checks

```
./gradlew :app:testDebugUnitTest :app:lintDebug
cd firebase && npm install && npm test          # needs Java 25+

# Live backend, three people, on a phone or emulator:
firebase emulators:start --only auth,firestore --project demo-terb
./gradlew :app:connectedDebugAndroidTest
```

If you change how an order is written, run the unit tests once with `UPDATE_FIXTURES=1`; the
rule tests then replay the new order against the security rules.
