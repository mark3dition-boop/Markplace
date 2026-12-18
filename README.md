# BINUS Marketplace Android (Kotlin)

Native Android port of `binus_marketplace` for Mobile Programming (`COSC6108001`).

## Features

- Authentication with registration validation, salted SHA 256 passwords, and 5 attempt lockout.
- Four main tabs using Fragments and a floating Liquid Glass capsule dock: Marketplace, My Listings, Inbox (with unread badge), and Account.
- Product detail screen with `ViewPager2` photo carousel, seller contact dial intent, owner actions (edit, mark sold, delete), and live comments with automatic seller notifications.
- Create and edit listing flow supporting 1 to 10 photos from device gallery or sample photos.
- Dual data source: local Room SQLite database with seeded campus demo data (`budi` / `Secret123`, `siti` / `Secret123`) and optional Retrofit REST API mode connecting to `bmart.API`.

## Notable Libraries

- AndroidX Room (`androidx.room`) for SQLite persistence.
- Retrofit 2 + OkHttp 4 + Gson for REST API integration with JWT Bearer auth.
- BlurView (`com.github.Dimezis:BlurView:version-3.2.0`) for hardware `RenderEffect` Liquid Glass backdrop blur.
- AndroidX DynamicAnimation (`androidx.dynamicanimation`) for Apple spring press physics and sliding tab indicator.
- AndroidX Fragment, RecyclerView, ViewPager2, SwipeRefreshLayout, ViewBinding, and Material 3.
- Kotlin Coroutines for asynchronous database and network work.
- Coil for image loading.

## Build

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew testDebugUnitTest assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`.
