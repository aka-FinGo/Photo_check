# PhotoCheck Kids — Loyiha Holati va Arxitekturasi (HANDOFF)

> **Last Updated**: 2027-01-02
> **Status**: v2.4 funksional paketi tayyor (1 martalik Onboarding, 2 daqiqa oldin yumshoq ogohlantirish + yoqish/o'chirish, +5/+10 daqiqa uzaytirish + yoqish/o'chirish, Video Touch Lock 2s hold, Video Resume Position). Push uchun tasdiq kutilmoqda.

---

## 1. Loyiha Holati va Umumiy Ma'lumot
* **Loyiha nomi:** PhotoCheck (Bolalar uchun Xavfsiz Galereya + Ota-ona Nazorati)
* **Paket nomi:** `com.fingo.photocheck`
* **Git holati:** `origin/main` bilan sinxron (`1979c65` ustida yangi v2.1 o'zgarishlar — hali push qilinmagan).
* **Jonli Havolalar (GitHub Pages):**
  - Asosiy Landing Page: [https://aka-fingo.github.io/Photo_check/](https://aka-fingo.github.io/Photo_check/)
  - Mobil Interaktiv Demo: [https://aka-fingo.github.io/Photo_check/web-demo/](https://aka-fingo.github.io/Photo_check/web-demo/)

---

## 2. Bajarilgan v2.1 O'zgarishlar

### 2.1. Slidebox rejimini vaqtincha yashirish (Zero-Deletion)
- `android-app/.../ui/config/AppFeatures.kt` yaratildi (`const val ENABLE_SLIDEBOX = false`).
- `PhotoCheckApp.kt`, `MainActivity.kt` va `ParentSettingsScreen.kt` shu flag orqali boshqariladi — ilova to'g'ridan-to'g'ri **Bolalar uchun xavfsiz galereya** da ochiladi, Slidebox kodi o'chirilmagan (istalgan payt `true` qilib qaytarish mumkin).
- `web-demo/app.js` va `web-demo/index.html` da ham `ENABLE_SLIDEBOX = false` va tegishli kartalar yashirildi.

### 2.2. Yagona Dizayn Tizimi (`OLED Dark` + `Soft Light`)
- `ui/theme/Theme.kt`: haqiqiy **OLED Dark** (`#05070B`) va **Soft Light** (`#F6F7FA`) palitralari, `PhotoCheckColors` (`LocalPhotoCheckColors`), `PhotoCheckTypography` va `PhotoCheckShapes` qo'shildi.
- `res/values/themes.xml` (Light) va `res/values-night/themes.xml` (Dark) yaratildi.
- `res/values/strings.xml`: Kids Gallery, Sleep Screen va Parent Settings asosiy matnlari chiqarildi.
- `MainActivity.kt`: `MaterialTheme.colorScheme.background` ulandi, toastlardagi emojilar tozalandi.

### 2.3. Bolalar Galereyasi (Kids Safe Gallery v2.1)
- **Yangi modullar:**
  - `ui/kids/KidsFloatingNavBar.kt` — shaffof suzuvchi pastki kapsula bar (`Lentasi` | `Albomlar` | `Qulf`, `48dp` bosish hududi).
  - `ui/kids/KidsAlbumCardsView.kt` — qatlamli (stacked) albom kartalari (real muqova, video kadr decoder, gradient scrim, soni nishoni).
  - `ui/kids/KidsSleepLockedScreen.kt` — sokin tungi uxlash ekrani (nol-emoji vektor oy + barmoq izi tugmasi).
- `ui/kids/KidsSafeGalleryScreen.kt`: minimal editorial header, sana bo'yicha guruhlash (`Bugun`, `Kecha`, oy/yil), birinchi guruhda 2x2 Bento hero qatori, `KidsSystemGalleryViewer` tepa paneli va yon tugmalari `48dp` frosted glass uslubiga o'tkazildi (mavjud swipe/pinch/double-tap/back-scroll mantiqi to'liq saqlangan).

### 2.4. Ota-ona Sozlamalari (`ParentSettingsScreen.kt`)
- 3 ustunli Bento KPI (`Albom` · `Fayl` · `Taymer`), real albom muqovalari (44dp thumbnail), qo'lda taymer kiritish dialogida tekshiruv va inline xato (`0..1440`), Slidebox tugma/yo'riqnomasi `showSlideboxOption` ortida yashirilgan, emojilar o'rniga `Icons.Rounded.*`.

### 2.5. Web Demo (`web-demo/`)
- `web-demo/index.html`, `style.css`, `app.js`: OLED Dark / Soft Light almashtirish tugmasi, suzuvchi glass pill bar, qatlamli albom kartalari ekrani, Slidebox kartalari yashirildi, structural emojilar tozalandi.

---

## 2.6. v2.2 Mantiqiy va UX Audit Tuzatishlari
- **Yashirin 1.5s bosib turish (v2.3):** `KidsSafeHeader` dagi ko'rinadigan Shield tugmasi butunlay olib tashlandi; Ota-ona sozlamalari `"Galereya"` / `"Albomlar"` sarlavhasini 1.5 soniya bosib turish (ingichka chiziqli indikator + haptik tebranish + biometrika) orqali ochiladi. `web-demo/` da ham aynan shunday ishlaydi.
- **Qadalmaganda barmoq izi bilan bloklanish bartaraf etildi (`MainActivity.kt`):**
  - `isScreenPinned == false` bo'lsa boshqa ilovaga o'tib qaytishda va Back bosganda barmoq izi so'ralmaydi.
  - `ActivityManager.lockTaskModeState` bilan `onResume()` da real OS pinning holati sinxronlanadi (qo'lda unpin qilinsa UI qotib qolmaydi).
- **Biometrik qulflanib qolish himoyasi (`BiometricAuthManager.kt`):** Qurilmada PIN/barmoq izi o'rnatilmagan bo'lsa abadiy qulflanib qolmaydi; xato bo'lsa jim yopilmasdan Toast chiqariladi.
- **Tabiiy Back navigatsiyasi:** `ParentSettingsScreen.kt` (avval Drawer yopiladi, keyin `onClose()`) va `KidsSafeGalleryScreen.kt` (`Albomlar` -> `Lentasi`) ga `BackHandler` qo'shildi.
- **Immersive rejim to'g'rilandi (`PhotoCheckApp.kt` + `KidsSafeGalleryScreen.kt`):** OS status/nav bari faqat `isScreenPinned` yoki to'liq ekran tomoshabinda yashiriladi.
- **Albom filtri va scroll tuzatishi (`KidsSafeGalleryScreen.kt`):** Olib tashlangan albomda qotib qolish bartaraf etildi; tomoshabin yopilganda date header va Bento qatorini hisobga olgan aniq `mediaIndexToGridSlot` bo'yicha qaytadi.

---

## 2.7. v2.4 Funksional Paketi
- **1 martalik Onboarding (`ui/kids/KidsOnboardingOverlay.kt`):** Faqat birinchi ochilishda (`kidsPrefs.isFirstLaunch`) 3 ta qisqa eslatma (1.5s bosib turish, xavfsiz qadash va taymer, tanlangan albomlar).
- **2 daqiqa qolganda yumshoq ogohlantirish:** `KidsPreferencesManager.isTwoMinWarningEnabled` (default `true`) va `ParentSettingsScreen` da Switch. Galereya hamda to'liq ekran tomoshabinda `01:59..00:01` oralig'ida yumshoq amber ogohlantirish ko'rinadi.
- **Uxlash ekranida `+5 / +10 daqiqa` uzaytirish:** `KidsPreferencesManager.isQuickExtendEnabled` (default `true`) va `ParentSettingsScreen` da Switch. Ikkala tugma ham barmoq izi/PIN bilan himoyalangan.
- **Video Touch Lock (Ekranni muzlatish):** `KidsVideoPlayer` pastki panelida `TouchApp` tugmasi. Faollashganda barcha tap, seek, swipe (`userScrollEnabled = false`) va Back bloklanadi; yuqori o'ngdagi indikatorni **2 soniya bosib turish** orqali ochiladi.
- **Video to'xtagan joyini eslab qolish (Resume):** `KidsPreferencesManager` da `video_positions_ms` (ko'pi bilan 100 ta video). Har 2 soniyada ijro payti va chiqishda saqlanadi; oxirgi 3 soniyada tugasa `0` ga tushiriladi.

---

## 3. Tekshiruv Natijalari
- `node -c web-demo/app.js`: **OK**.
- Python Kotlin lexer (barcha 9 ta tahrirlangan/yangi `.kt` faylda qavs/figurali qavs balansi): **0 / 0 OK**.
- **Cheklov:** Lokal mashinada `java`, `gradle` va Android SDK o'rnatilmagan. Shu sababli APK build faqat **GitHub Actions CI/CD** orqali tekshiriladi.

---

## 4. Keyingi Qadamlar
1. `iRealBy_3D` ruxsati bilan v2.1 o'zgarishlarni GitHub `main` ga commit/push qilish va GitHub Actions APK build natijasini tekshirish.
2. Kerak bo'lsa, real telefondagi `OLED Dark` va `Soft Light` ko'rinishini sinab, mayda sayqallar kiritish.
3. Agar kelajakda iOS + Android uchun Flutter varianti qurilsa, `@aka_FinGo` yuborgan `flutter-native-interop-imkoniyatlar.md` (JNIgen / FFIgen / Pigeon preview) qo'llanmasidan foydalanish.
