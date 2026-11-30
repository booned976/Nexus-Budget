# Nourish

A very simple Android app for tracking what you eat and how much water you drink, with daily reminder alarms.

- **Water**: one tap adds a glass (or a bottle). The bar fills up toward your daily goal.
- **Food**: add what you ate with its calories (protein, carbs and fat are optional). Foods you've had before show up as one-tap suggestions.
- **Reminders**: daily alarms for water, meals or anything else. Water reminders have an "I drank a glass" button right in the notification, and every reminder can be snoozed for 10 minutes. One-tap quick start sets up water every 2 hours or three meal reminders.
- **Goals**: set your water goal, glass size, calorie goal, and ml or oz, from the gear icon.
- Use the arrows at the top to look back at earlier days. Everything stays on your phone; no account or internet needed.

Works on Android 8.0 and newer.

## Getting the app

Every push that changes this folder builds an APK on GitHub Actions (workflow **Nourish app**). Open the latest run, download the `nourish-apk` artifact, unzip it and open `nourish.apk` on your phone (allow installing from your browser or file manager when asked).

## Building it yourself

```
cd nutrition-tracker
./gradlew test assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

## Keeping your data when you update

Android only installs a new version over the old one if both were signed with the same key. Without a key, each build gets a temporary one and you'd have to uninstall first, which clears your logs. To fix that once:

```
keytool -genkeypair -storetype PKCS12 -keystore nourish.p12 -alias nourish \
  -keyalg RSA -keysize 2048 -validity 10000 -storepass nourish -dname "CN=Nourish"
base64 -w0 nourish.p12
```

Add the printed text as a repository secret named `NOURISH_SIGNING_KEY` (Settings → Secrets and variables → Actions). Keep `nourish.p12` somewhere safe and never commit it.
