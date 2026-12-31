# Going live

Everything here works on Firebase's free Spark plan.

## 1. Firebase project

1. In the [Firebase console](https://console.firebase.google.com) create a **new project just for Terb**. Do not share it with Terit: one set of security rules applies to the whole database.
2. **Authentication → Sign-in method:** turn on *Email/Password*.
3. **Firestore Database → Create database:** production mode. Choose the location carefully, it cannot be changed later.
4. **Project settings → Your apps → Add app → Android.** Package name: `com.aistudio.terbdelivery.kxtrbz`
   Download `google-services.json` and put it in the `app/` folder. Git ignores this file because the repo is public; keep your own copy.
   To have GitHub build a test app that uses your project, also paste the file's contents into a
   repository secret named `GOOGLE_SERVICES_JSON` (GitHub → Settings → Secrets and variables → Actions).
   Without the file the app runs as a demo: sample shops, nothing saved online, a "DEMO" banner on top.

> The package name can never change after the first Play Store upload. If you want something like
> `com.terb.delivery`, change `applicationId` in `app/build.gradle.kts` **before** step 4.

## 2. Security rules and indexes

```
npm install -g firebase-tools
firebase login
firebase deploy --only firestore --project YOUR_PROJECT_ID
```

Do this before anyone uses the app. Without the rules nothing works; without the indexes order lists stay empty.

## 3. Fees and first shop

In the Firebase console: Project settings → Service accounts → Generate new private key. Save it as
`firebase/serviceAccount.json`. It gives full access to your data: never commit or share it.

```
cd firebase
npm install
GOOGLE_APPLICATION_CREDENTIALS=serviceAccount.json node seed.mjs
```

(PowerShell: `$env:GOOGLE_APPLICATION_CREDENTIALS="serviceAccount.json"; node seed.mjs`)

This creates `config/app` (fees, support phone, on/off switch) and six **sample** shops for testing.
Before launch, set `published` to `false` on the sample shops, or delete them. With `--config-only` no shops are created.

**`config/app` fields:** `acceptingOrders` (switches ordering off for everyone), `vehicleFees`,
`parcelPrices`, `supportPhone` (shows a call button), `privacyUrl` (shows a link). Fees are whole birr.

## 4. People

Everyone first creates an account in the app. Find their UID under Authentication → Users.

- **Shop owner:** add the UID to `ownerIds` in the shop's document. Until a shop has an owner it is shown as closed, because nobody could accept its orders. *My shop* then appears in their Account tab.
- **Courier:** they apply in the app. Check their ID, then set `approved` to `true` in `drivers/UID`.
- **Admin:** create a document `admins/UID` with any field. Admins can read all orders and correct them.

A new shop is a document in `stores` with the same fields as a sample shop, plus `published: true`.
Owners add dishes themselves.

## 5. Maps and routes

Without a key the app shows a real OpenStreetMap street map (OpenFreeMap tiles, free, no account).
Road routes, distance and minutes come from an OSRM server set in `ROUTER_URL`. The default is OSRM's
public demo server: fine for testing, not for launch. Run your own OSRM, or point `ROUTER_URL` at an
OSRM-compatible router, before going live.

For Google Maps instead:
1. In Google Cloud, create a project and turn on billing.
2. Enable *Maps SDK for Android*.
3. Create an API key and restrict it to *Android apps*: this package name and your signing
   certificate's SHA-1 (debug and release). Restrict its APIs to *Maps SDK for Android* only.
4. Copy `.env.example` to `.env`, set `MAPS_API_KEY`, and rebuild. Never commit `.env`.

The app then uses Google Maps for the shop map and order tracking, with the same road route drawn on it.

## 6. Test with three phones

Order → shop accepts → courier takes it → picked up → on the way → code → delivered. Also try: shop
rejects, customer cancels, no internet when ordering, courier drives with Google Maps open.

## 7. Release

```
keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:bundleRelease
```

Back up the key and passwords somewhere safe outside this repo. Google Play also asks for:

- a **privacy policy** page (put its address in `privacyUrl`)
- the **Data safety** form: email, name, phone, address, location, order history, messages
- a **foreground service (location)** declaration with a short video of a courier delivering
- a web page where people can ask for **account deletion** (the app already has the button)

After launch: Firebase console → App Check → register the app with *Play Integrity*, watch the
numbers for a week, then turn on enforcement for Firestore and Authentication.

## What needs the paid (Blaze) plan or a server

| Feature | Why |
|---|---|
| Notifications when the app is closed | a server must send them. Today shops and couriers must keep the app open. |
| Login by SMS code | Firebase charges per SMS |
| Paying in the app (Chapa, Telebirr) | a server must confirm each payment with the provider |
| Wallet | holding customers' money needs a server ledger and may need a licence; ask a lawyer and the National Bank first |
