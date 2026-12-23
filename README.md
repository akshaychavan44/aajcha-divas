# आजचा दिवस (Aajcha Divas)

A simple Android app that speaks the day, the date and today's festival in Marathi when the phone is unlocked. It is made for people who would rather listen than read a calendar.

> शुभ सकाळ! आज बुधवार, तेवीस डिसेंबर आहे. आज श्री दत्त जयंती आहे.

## What it does

- Speaks once a day, at the first unlock after 5:00 in the morning. It can also speak at every unlock.
- Says only the greeting, the day, the date, and today's festival or Ekadashi if there is one.
- Stays silent when the phone is on silent, vibrate or Do Not Disturb, during a call, or while music is playing.
- Shows today's tithi, today's festival and the next Ekadashi in large Marathi text.
- Sends a silent notification the evening before a festival or Ekadashi. This can be turned off.
- Includes the calendar for 2026 to 2036, so it works without internet. Internet is needed only for updates, and for some Marathi voices.
- Has no ads and no account, and collects no personal data.

## Set up on a phone

The app needs Android 8.0 or newer and a Marathi text-to-speech voice (Google's is free).

1. Open the app and tap **आजचे ऐका** to check the voice.
2. In **सेटिंग्ज**, tap **बॅटरीची परवानगी द्या** and allow it. If the phone has an auto start setting, turn that on too.
3. On the phone's own page for this app, turn off **Pause app activity if unused**, if it is there.

## Update

Open **सेटिंग्ज**, scroll to the bottom and tap **अपडेट करा**. Do not uninstall the old version first, or your settings will be lost.

## If it does not speak

- Tap **आजचे ऐका**. If you hear nothing, check the volume and the Marathi voice in **सेटिंग्ज**.
- Check that **फोन उघडल्यावर बोला** is on, the phone is on ring, and it is past the start time.
- It speaks once a day. To test it again on the same day, turn on **प्रत्येक वेळी उघडल्यावर बोला**.
- Check that the battery permission is still on. Some phones close background apps without it.

## About the dates

Tithis, Ekadashis and festivals are calculated for Mumbai, using Maharashtra's amanta months and India time. When the Smarta and Bhagwat Ekadashi fall on different days, the app announces both. Printed calendars can sometimes differ by a day, so please check important fasts with your own calendar.

## The code

The app is written in Kotlin with plain Android views and has no third-party libraries.

- `app/` is the Android app.
- `app/src/main/assets/panchang.db` is the calendar the app reads.
- `tools/panchang/` is the Python code that calculates that calendar, with its tests.
- `latest.json` and the `AajchaDivas-*.apk` files are what the **अपडेट करा** button downloads. Keep them in this folder, or updates stop working.

To build it, you need JDK 17 or newer and the Android SDK:

```
./gradlew testDebugUnitTest assembleRelease
```

The build output goes to `.aajcha-divas-build` in your home folder. An app you build yourself is signed with your own key, so it will not install over a copy signed with another key.
