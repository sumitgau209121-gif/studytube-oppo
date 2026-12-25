# StudyTube Guard — Oppo Android Native App (.APK Project)

Ye complete Android Kotlin project hai jo aapki **YouTube ReadingGuard** extension aur **Official YouTube App Guard** dono ko ek lightweight (~3.2 MB) zero-lag Oppo app me combine karta hai.

## Is Project Se Ready .APK Kaise Banayein?

### Tarika 1: Free Cloud APK (GitHub Actions — Bina Android Studio)
1. [github.com/new](https://github.com/new) par ek free Private repository banayein.
2. Is folder ki saari files (including .github/workflows/build-oppo-apk.yml) us repo me upload/push karein.
3. GitHub par **Actions** tab kholein -> **Build Oppo Android APK** run karein.
4. ~2 minute baad **Artifacts** me **ReadingGuard-Oppo-Android-APK** download karein -> andar **StudyTube-Guard-Oppo.apk** mil jayega!

### Tarika 2: MacBook / Android Studio Se
1. Android Studio kholein -> **Open** -> is folder ko select karein.
2. Top menu me **Build -> Build Bundle(s) / APK(s) -> Build APK(s)** click karein.
3. APK app/build/outputs/apk/debug/app-debug.apk par ban jayega.

## Oppo Phone (ColorOS) Me Install & Setup
1. StudyTube-Guard-Oppo.apk ko Oppo phone me bhejein aur tap karke **Install** karein (*Allow from this source* ON karein).
2. App kholein — Study YouTube aur Shorts Blocker turant active ho jayega!
3. **Official YouTube App** me bhi Shorts/Non-Study block karne ke liye upar **YT Guard** tap karein -> Accessibility me **StudyTube Guard** ON kar dein.
4. Oppo **App Info -> Battery Usage -> Allow background activity** ON kar dein (0% idle CPU lag).