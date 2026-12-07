# Plexo — منصة البث السينمائي والمباشر الخاصة | Private Cinema & Live TV Platform

[![Android CI](https://github.com/Mohamad3id/Plexo/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Mohamad3id/Plexo/actions/workflows/android-ci.yml)
**Repository:** https://github.com/Mohamad3id/Plexo.git  
**Target Android Compatibility:** Android 7.0 (API 24) – Android 16 (API 36)

---

## 🇸🇦 الوصف العام والمميزات (Arabic Documentation)

**Plexo** هو تطبيق بث ترفيهي متكامل منافس لمنصتي شاهد ونتفلكس، مصمم للاتصال بسيرفراتك الخاصة (Xtream Codes / M3U / كود 12 رقم) وتشغيل القنوات المباشرة، الأفلام، والمسلسلات بتجربة سينمائية فاخرة.

### المميزات الرئيسية
- **طرق تسجيل دخول مرنة ومتعددة:**
  - اسم المستخدم وكلمة المرور مع رابط السيرفر.
  - كود تفعيل من **12 رقم** (يتضمن كود العرض التجريبي الفوري `123456789012`).
  - استيراد قوائم **M3U / M3U8** عبر رابط مباشر أو اختيار ملف محلي من الجهاز.
  - إعدادات السيرفر الكاملة المتوافقة مع **Xtream Codes API** مع حفظ بيانات الدخول.
  - رسالة ترحيبية ودليل تشغيل تفاعلي مدمج داخل شاشة الدخول.
- **تعدد المستخدمين داخل الحساب الواحد:** إضافة وتبديل ملفات شخصية متعددة (مع وضع الأطفال الآمن)، لكل مستخدم مفضلة وقوائم مشاهدة وسجل مشاهدة وإعدادات تشغيل مستقلة.
- **مشغل Media3 ExoPlayer احترافي:**
  - دعم كامل لبث **HLS / DASH / MP4 / MKV** والقنوات المباشرة.
  - **تحسين دقة الصورة في القنوات المباشرة:** أوضاع جاهزة (*وضوح فائق*, *سينمائي زاهي*, *رياضي سلس*) مع التحكم بالسطوع والتباين ونسبة العرض ومؤشرات البث الحية (الدقة، معدل البت، الترميز).
  - اختيار مسارات **الصوت والدبلجة**، **الترجمة**، **جودة الفيديو** (`4K`, `1080p`, `720p`, `480p`, `Auto`)، و**سرعة التشغيل** (`0.5x` – `2.0x`).
- **تجميع النسخ المتعددة في السيرفر:** عرض جميع نسخ الفيلم أو المسلسل الموجودة في أقسام السيرفر المختلفة (مثل: *أفلام أجنبية* و*أفلام أجنبية متعددة اللغات*) مع توضيح الجودة والصيغة لكل نسخة.
- **البحث الذكي وقوائم أعمال الممثلين والمخرجين:** بحث وتصفية حسب النوع (دراما، رعب، أكشن، خيال علمي...)، سنة الإصدار، التقييم، مع عرض قائمة الأعمال الكاملة لأي ممثل أو مخرج عند الضغط على اسمه.
- **المشاهدة دون اتصال، السجل، والإشعارات:** مدير تحميلات حقيقية للمشاهدة بدون إنترنت، سجل مشاهدة كامل لاستئناف التشغيل، وإشعارات فورية عند توفر حلقات أو أفلام جديدة.

### طريقة التثبيت والتشغيل (Installation & Build)
1. استنساخ المستودع:
   ```bash
   git clone https://github.com/Mohamad3id/Plexo.git
   cd Plexo
   ```
2. فتح المشروع عبر **Android Studio** (إصدار Meerkat / Narwhal أو أحدث) مع JDK 11+.
3. مزامنة Gradle وبناء التطبيق:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. لتوليد نسخة الإصدار الموقعة:
   ```bash
   ./gradlew :app:assembleRelease
   ```

---

## 🇺🇸 Overview & Installation Guide (English Documentation)

**Plexo** is a next-generation Android streaming client built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, and **AndroidX Media3 ExoPlayer**, designed to stream Live TV, Movies, and Series from private servers.

### Key Capabilities
- **4-Way Server Authentication + Setup Guide:** Username & Password, 12-Digit Activation Code (`123456789012` for Open Showcase), M3U URL or Local File Picker (zero-permission Storage Access Framework), and Xtream Codes API Server Setup with persistent saved connections.
- **Multi-Profile Architecture:** Isolated profiles under one login with dedicated Favorites, Custom Watchlists, Watch History, and Player/Picture preferences.
- **Media3 ExoPlayer Engine:** Adaptive HLS/DASH/MP4 streaming, audio/dubbing track switching, subtitle track control, resolution caps, variable playback speed (`0.5x–2.0x`), and **Live Picture Enhancement** presets with real-time bitrate/resolution telemetry.
- **Multi-Version Server Grouping:** Automatically groups identical titles across server categories (e.g., Foreign Movies HD vs. Multi-Audio 4K UHD) with clear quality badges.
- **Smart Discovery & Person Filmography:** Filter by genre, release year, and viewer rating; tap any actor or director to browse all their titles available on the server.
- **Offline Downloads & Release Alerts:** Background HTTP file downloading to private storage for offline playback, full watch history resumption, and Android notification channel alerts (`POST_NOTIFICATIONS`).

### Requirements & Running
- **Android Studio:** Ladybug / Meerkat+ (AGP `9.1.1`, Gradle Kotlin DSL)
- **JDK:** 11+
- **Android SDK:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`

```bash
git clone https://github.com/Mohamad3id/Plexo.git
cd Plexo
./gradlew :app:assembleDebug
```

---

## 🔐 التوقيع الرقمي التقني للمشروع | Technical Digital Signature

```text
========================================================================
PLEXO MEDIA PLATFORM — OFFICIAL TECHNICAL DIGITAL SIGNATURE
========================================================================
Project        : Plexo (Private Streaming & Media3 Cinema Client)
Repository     : https://github.com/Mohamad3id/Plexo.git
Lead Maintainer: Mohamad Eid (mohamd3id@gmail.com)
Platform       : Android (Kotlin / Jetpack Compose / Media3 ExoPlayer)
Compatibility  : Android 7.0 (API 24) through Android 16 (API 36)
Build Integrity: Gradle Kotlin DSL + KSP + Material 3 Edge-to-Edge
Release Policy : Continuous OS compatibility & dependency maintenance
========================================================================
```
