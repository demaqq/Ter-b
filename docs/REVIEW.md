# Code review and changes (version 1.1.0)

## Found in version 1.0

**Stopped it from being a real service**
- No server or login. Orders stayed on the phone; every user was "Kebede Tadesse".
- Wallet started at 1,250 ETB on every restart; top-ups and promo codes created money; Telebirr, CBE and Chapa orders went through unpaid.
- Courier movement, chat replies, traffic, nearby couriers and turn-by-turn directions were scripted.
- Real businesses were listed with invented ratings, prices and menus.
- Shops had no way to see orders.

**Bugs**
- Delivery fee shown on the shop (for example 30 ETB) was not the one charged (50 ETB).
- A cart could mix shops; only the first was put on the order.
- 4-digit order numbers with "replace on conflict": a new order could overwrite an old one.
- Double tap on checkout ordered twice.
- An unknown address was silently placed in Bole.
- Parcels were pre-filled with example phone numbers.
- Couriers were paid on accepting, not delivering.
- Cart, language, theme and favourites were lost on restart. Back button lost its place or closed the app.
- Bold text never rendered bold, because the font files were declared wrongly.
- Most text was English for Oromo, Tigrinya and Somali users.

**Build and security**
- A fresh clone did not build (missing `debug.keystore`), and there was no `gradlew.bat`.
- App Check debug provider was included in release builds.
- Addresses and phone numbers were included in cloud backups.
- Location permission was requested in the manifest but never used.
- Database upgrades would have erased all data. Release builds were not shrunk.

## Second review: live mode

The first round of testing used demo mode. Running the live Firebase code with three accounts found and fixed:

- Screen titles sat under the phone's status bar once the demo banner was gone.
- One dish typed into the Firebase console with a missing field would have blocked orders for that dish.
- A slow connection could still place an order twice when the customer retried.
- Shops without an owner accepted orders nobody could see.
- Android could have closed the app when location sharing started in the background; sharing also kept running after an order was closed elsewhere.
- Lost connection during login said "Something went wrong"; after deleting an account the app briefly stayed signed in.

`FirebaseBackendTest` now replays the whole service against the Firebase emulators.

## Map and door pin (1.2.0)

- Customers can place a pin when they add an address. It wins over GPS and the chosen area. The area name is dropped when the pin is more than 1.5 km from it.
- Shop pins stand on the shop's exact position, and area names keep clear of pins and buttons.
- Without a Google Maps key the pin is placed on the OpenStreetMap street map (OpenFreeMap tiles), as everywhere else in the app.
- A pin outside the delivery area is refused when the address is saved, with a clear message, instead of failing later at checkout.
- Found in testing and fixed: on Android 15 and later the confirm button was off the screen; a late GPS answer could replace a placed pin; the clock was unreadable in the app's dark mode.
- Not tested: a successful GPS fix and Google Maps. The test phones have neither.

## Decisions worth knowing

- **Payment is at the door:** cash, Telebirr or CBE Birr to the courier. Nothing is charged in the app.
- **Delivery needs a code.** The customer sees a 4-digit code; the order closes only when the courier enters it. The courier cannot read it, and gets 5 tries per order (each guess is recorded before the order can close, so wrong guesses can't be retried for free). After 5 wrong codes, an admin closes the order in the Firebase console.
- **The shop must accept** before a courier is called. After 10 minutes without an answer the customer is told they can cancel.
- **Flat fees**, as before, now stored in the database. There is no distance pricing yet.
- **Up to 12 different items per order**, 50 of each. Firestore limits how much one rule check can do.
- **Private by default:** phone numbers and door instructions are visible only to the customer, the shop and the assigned courier.

## Known limits

- Shops and couriers get no alert when the app is closed (see SETUP.md).
- Ratings are saved on orders but not yet averaged or shown on shops.
- Shops open and close by hand; there are no opening hours. A shop that forgets to close keeps receiving orders.
- If no courier takes an order after the shop accepted it, only the shop (or an admin) can cancel.
- Saved addresses stay on the phone after signing out.
- Approving couriers and adding shops is done in the Firebase console.
- The Oromo, Tigrinya and Somali texts need a native speaker's check. Shop and courier screens are in Amharic and English only.
- Street detail in the free map depends on what OpenStreetMap has for that part of Addis.
