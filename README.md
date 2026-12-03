<p align="center">
  <img src="branding/logo.svg" width="112" alt="Nakhla Get">
</p>

<h1 align="center">Nakhla Get</h1>

<p align="center">
  مدير تحميل مجاني ومفتوح المصدر لويندوز بواجهة عربية<br>
  A free, open-source download manager for Windows with an Arabic interface
</p>

<p align="center">
  <a href="https://github.com/mr-kateba/Blazma-Get/releases/latest"><img src="https://img.shields.io/github/v/release/mr-kateba/Blazma-Get?label=release&color=F5C518" alt="release"></a>
  <a href="https://github.com/mr-kateba/Blazma-Get/actions/workflows/build.yml"><img src="https://github.com/mr-kateba/Blazma-Get/actions/workflows/build.yml/badge.svg" alt="build"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--2.0-0B0B0C" alt="GPL-2.0"></a>
</p>

<p align="center"><a href="#العربية">العربية</a> · <a href="#english">English</a></p>

<p align="center">
  <img src="docs/screenshots/main_ar.png" width="800" alt="Nakhla Get">
</p>
<p align="center">
  <img src="docs/screenshots/add_ar.png" width="390" alt="تحميل جديد / New download">
  <img src="docs/screenshots/settings_ar.png" width="390" alt="الإعدادات / Settings">
</p>
<p align="center">
  <img src="docs/screenshots/main_light_ar.png" width="600" alt="الوضع الفاتح / Light theme">
</p>

---

<div dir="rtl">

## العربية

كانت تسمى Blazma Get سابقاً.

**Nakhla Get** مدير تحميل مجاني ومفتوح المصدر، بديل نظيف لنسخ IDM المكركة. واجهته عربية من اليمين لليسار (والإنجليزية متاحة)، بوضع داكن وفاتح.

### ماذا يفعل

- يقسّم الملف لعدة أجزاء ويحمّلها معاً، ويكمل وحده لما يرجع الإنترنت
- يلتقط التحميلات والفيديو من المتصفح (Chrome وEdge وFirefox وBrave) عبر إضافة موجودة داخل البرنامج
- يحمّل من يوتيوب ومواقع الفيديو بالجودة التي تختارها أو صوت فقط، وقوائم تشغيل كاملة
- تحديد السرعة بضغطة، وجدولة التحميل، ومراقبة الروابط المنسوخة
- فحص SHA-256 للملفات المكتملة
- يتحدّث من داخل البرنامج: ينزّل التحديث ويتحقق من بصمته ثم يثبّته بعد موافقتك

### التحميل

- من [**آخر إصدار**](https://github.com/mr-kateba/Blazma-Get/releases/latest) نزّل `NakhlaGet-Setup-….exe` (ويندوز 10 و11، Java مضمّنة، بدون صلاحيات مسؤول)، أو `NakhlaGet-Portable-….zip` بدون تثبيت.
- أو ثبّته من [مُشغّل نخلة](https://github.com/mr-kateba/blazma-launcher-releases/releases/latest).
- لو ظهرت رسالة "Windows protected your PC" اضغط **More info** ثم **Run anyway** (البرنامج غير موقّع بعد).

التحديث من Blazma Get يحلّ محل النسخة القديمة في نفس المجلد، وتبقى تنزيلاتك وإعداداتك وإضافة المتصفح كما هي.

### إضافة المتصفح

من **الإعدادات ← المتصفح** اضغط على متصفحك واتبع الخطوات. الشرح الكامل: [docs/BROWSER-EXTENSION.md](docs/BROWSER-EXTENSION.md).

### الخصوصية

بدون إعلانات وبدون تتبع. البرنامج يتصل فقط بالروابط التي تحمّلها، وبـ GitHub للتحقق من التحديثات، وبمواقع yt-dlp وDeno عند تنزيلهما لأول مرة.

</div>

---

## English

Formerly Blazma Get.

**Nakhla Get** is a free, open-source download manager for Windows, a clean alternative to cracked copies of IDM. Arabic right-to-left interface (English available), dark and light themes.

### What it does

- Splits files into parts downloaded in parallel and resumes on its own when the internet comes back
- Catches downloads and videos from Chrome, Edge, Firefox and Brave through an extension shipped inside the app
- Downloads from YouTube and other video sites in the quality you pick, audio only, or whole playlists
- One-click speed limit, scheduler, clipboard monitor
- SHA-256 check of finished files
- Updates itself: downloads the new installer, checks its SHA-256 and installs it after you confirm

### Download

- From the [**latest release**](https://github.com/mr-kateba/Blazma-Get/releases/latest): `NakhlaGet-Setup-….exe` (Windows 10/11, Java included, no admin rights) or `NakhlaGet-Portable-….zip`.
- Or install it from the [Nakhla launcher](https://github.com/mr-kateba/blazma-launcher-releases/releases/latest).
- The installer is not code-signed yet: if SmartScreen warns, click **More info**, then **Run anyway**.

Upgrading from Blazma Get replaces the old copy in the same folder and keeps your downloads, settings and browser extension.

### Browser extension

**Settings > Browser**, click your browser and follow the steps. Full guide: [docs/BROWSER-EXTENSION.md](docs/BROWSER-EXTENSION.md#english).

### Build from source

Requires **JDK 21** and **Maven**.

```bash
mvn clean package                       # xdm-app/target/xdm-app.jar
mvn clean package -DskipTests=false     # with the tests
pwsh packaging/build-bundle.ps1 -Type app-image          # build/dist/NakhlaGet (app + Java runtime)
iscc /DAppVersion=1.4.0 packaging/windows/NakhlaGet.iss  # build/installer/NakhlaGet-Setup-1.4.0.exe
```

[GitHub Actions](.github/workflows/build.yml) builds and tests every push; a `v*` tag publishes a release.

### Privacy

No ads, no tracking. The app only connects to the links you download, to GitHub to check for updates, and to the yt-dlp and Deno sites when it fetches them the first time.

### Credits and license

- Nakhla Get by **kateba** ([@mr-kateba](https://github.com/mr-kateba))
- Based on [Xtreme Download Manager](https://github.com/subhra74/xdm) by Subhra Das Gupta
- [GNU General Public License v2.0](LICENSE), like XDM
- Fonts: [Readex Pro](https://github.com/ThomasJockin/readexpro) and [IBM Plex Sans Arabic](https://github.com/IBM/plex) (SIL Open Font License)
- Icons: [Remix Icon](https://remixicon.com); video sites: [yt-dlp](https://github.com/yt-dlp/yt-dlp), optionally [Deno](https://deno.com)
