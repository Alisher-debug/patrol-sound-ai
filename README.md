# PATROL SOUND AI

**SMART ENVIRONMENTAL NOISE MONITORING**

PATROL SOUND AI — telefonning o'z mikrofoni orqali atrofdagi shovqin darajasini real vaqtda kuzatuvchi Android ilova. Shovqin belgilangan chegaradan oshsa, ilova ogohlantirish beradi. Qo'shimcha qurilma (Arduino, ESP32, tashqi mikrofon) kerak emas.

---

## Imkoniyatlar

- **Animatsiyali splash ekran**: tovush to'lqini, radar halqalari, logo va shior. Faqat ilova birinchi ochilganda ko'rsatiladi.
- **LIVE dashboard**: doiraviy o'lchagich, real vaqt grafigi, NORMAL / WARNING / CRITICAL holatlari, joriy, maksimal va o'rtacha daraja, monitoring davomiyligi, bugungi ogohlantirishlar soni.
- **Mikrofon dvigateli**: `AudioRecord`, 16 kHz, mono, 16-bit PCM. 100 ms li buferlar, RMS → dBFS → taxminiy dB, eksponensial silliqlash.
- **Ogohlantirish mexanizmi**: daraja chegaradan **2 soniya uzluksiz** yuqori tursa ishga tushadi. Ikki ogohlantirish orasida **30 soniya** tanaffus (cooldown) bo'ladi. Daraja pasaysa, taymer nolga qaytadi. Ogohlantirishda qizil banner chiqadi, telefon tebranadi, yuqori ustuvorlikdagi bildirishnoma keladi va hodisa Room bazasiga yoziladi.
- **Fon xizmati** (`foregroundServiceType="microphone"`): ekran qulflanganda ham ishlaydi va doimiy bildirishnomada TO'XTATISH tugmasi bor.
- **Tarix**: sana bo'yicha guruhlash, filtrlar (Bugun / 7 kun / aniq sana / jiddiylik), hodisa tafsilotlari, tasdiq bilan tozalash.
- **Statistika**: bugungi maksimal va o'rtacha daraja, soatlik grafik, haftalik ko'rinish, CSV eksport.
- **Sozlamalar**: chegara (40–100 dB), ogohlantirish davomiyligi, cooldown, tebranish, bildirishnomalar, kalibrlash ofseti, mavzu (Tungi ko'k / AMOLED), DEMO rejimi va "Ogohlantirishni sinash" tugmasi.
- **DEMO rejimi**: mikrofonsiz simulyatsiya. Taxminan har 25 soniyada baland shovqin hosil qiladi va barcha joyda **DEMO** deb belgilanadi.
- Original adaptiv ikonka (qalqon, radar va tovush to'lqini) hamda bildirishnoma ikonkasi.

## Maxfiylik

- Audio **yozib olinmaydi va saqlanmaydi**. PCM bufer faqat xotirada dB hisoblash uchun ishlatiladi.
- Bazada faqat ogohlantirish vaqti, dB, chegara, jiddiylik, davomiylik va daqiqalik o'rtacha/maksimal darajalar saqlanadi.
- Internetga hech narsa yuborilmaydi: ilova to'liq oflayn ishlaydi, `INTERNET` ruxsati ham yo'q.

---

## APK'ni yuklab olish (eng oson yo'l)

Har safar `main` branchiga kod yuklanganda GitHub Actions APK'ni avtomatik yig'adi.

1. Repozitoriyning **Releases** bo'limini oching, so'ng **latest** relizni tanlang.
2. `PatrolSoundAI-debug.apk` faylini telefoningizga yuklab oling.

APK, shuningdek, **Actions → Build APK → oxirgi run → Artifacts** bo'limida ham bor.

## Telefonga o'rnatish

1. APK faylini telefonda oching.
2. Android "Noma'lum manbalardan o'rnatish"ga ruxsat so'raydi. Brauzer yoki fayl menejeri uchun ruxsat bering.
3. **O'rnatish** tugmasini bosing.
4. Ilovani oching, **MONITORINGNI BOSHLASH** tugmasini bosing va mikrofon hamda bildirishnoma ruxsatlarini bering.

> Bu debug APK, Google Play'ga joylash uchun emas. Play Protect ogohlantirish ko'rsatishi mumkin: "Baribir o'rnatish" tugmasini tanlang.

## O'zingiz yig'ish (Android Studio)

Talablar: Android Studio (Ladybug yoki yangiroq), JDK 17, Android SDK 35.

1. Android Studio'da **File → Open** orqali loyiha papkasini oching.
2. Gradle sinxronizatsiyasi tugashini kuting (birinchi safar internet kerak).
3. **Build → Build App Bundle(s) / APK(s) → Build APK(s)** ni tanlang.
4. Natija quyidagi joyda paydo bo'ladi: `app/build/outputs/apk/debug/app-debug.apk`

Buyruq qatori orqali:

```bash
./gradlew testDebugUnitTest   # unit testlar
./gradlew assembleDebug       # debug APK
```

## Loyiha tuzilishi

```
app/src/main/java/uz/patrol/soundai/
  PatrolApp.kt, AppContainer.kt, MainActivity.kt
  audio/          AudioMonitor, SoundLevelAnalyzer, DemoSoundSource
  data/
    database/     Room: NoiseEventEntity, LevelSampleEntity, DAO, PatrolDatabase
    preferences/  DataStore: SettingsRepository
    repository/   EventRepository, MonitoringRepository (StateFlow)
  domain/
    model/        NoiseEvent, AppSettings, LiveState, ...
    usecase/      AlertEngine (sof mantiq, unit testlar bilan)
  service/        SoundMonitorService (foreground, microphone)
  notifications/  NotificationHelper, AlertVibrator
  ui/
    splash/ dashboard/ history/ statistics/ settings/ about/
    components/   GlassCard, SoundGauge, LiveGraph, BarChart, AlertBanner, PatrolLogo...
    navigation/   NavHost + bottom bar
    theme/        ranglar, tipografiya
```

Arxitektura: MVVM. ViewModel'lar `StateFlow` chiqaradi, xizmat esa `MonitoringRepository` orqali UI bilan bog'lanadi. Coroutine'lar xizmat yoki ViewModel bilan birga bekor qilinadi, `AudioRecord` esa `finally` blokida bo'shatiladi.

## Testlash bo'yicha tavsiyalar

| Tekshiruv | Qanday |
|---|---|
| Ruxsat berilgan/rad etilgan | START → dialog → "Ruxsat berish" / rad etish. Rad etilsa xato kartasi va "Sozlamalarni ochish" tugmasi chiqadi |
| Monitoring boshlanishi/to'xtashi | LIVE indikatori, doimiy bildirishnoma va mikrofon indikatori |
| Chegara oshishi | Chegarani 50 dB ga qo'ying, qarsak chaling yoki 2+ soniya baland gapiring |
| Room'ga yozilishi | TARIX ekrani va dashboard hisoblagichi |
| Tebranish/bildirishnoma | Sozlamalar → "Ogohlantirishni sinash" |
| Ekran qulflanganda | Monitoringni boshlab ekranni qulflang va shovqin qiling |
| Qo'ng'iroq paytida | Monitoring vaqtida qo'ng'iroq qiling: "Mikrofon vaqtincha band" kartasi chiqadi, keyin ish davom etadi |
| Mikrofonsiz | DEMO rejimini yoqing |

Unit testlar: `AlertEngineTest` (2 s qoidasi, taymerni nolga qaytarish, cooldown, jiddiylik) va `SoundLevelAnalyzerTest`.

## Ma'lum cheklovlar

- **Qiymatlar taxminiy.** Telefon mikrofoni kalibrlangan SPL bermaydi. `dBFS + 90` yaqinlashtirishi ishlatiladi. Qurilmalar orasidagi farq ±10 dB va undan ko'p bo'lishi mumkin. Aniqroq natija uchun etalon shovqin o'lchagich bilan kalibrlash ofsetini sozlang. Bu professional dB(A) o'lchov emas: A-vaznlash qo'llanmaydi.
- Ba'zi telefonlarda avtomatik kuchaytirish (AGC) o'chirilmaydi, shuning uchun baland tovushlar "siqilishi" mumkin.
- Ishlab chiqaruvchining agressiv batareya tejash rejimlari (Xiaomi, Huawei va boshqalar) fon xizmatini to'xtatishi mumkin. Ilova uchun batareya cheklovini o'chiring.
- Qo'ng'iroq paytida Android mikrofonni boshqa ilovalarga bermaydi, shuning uchun monitoring vaqtincha pauza qiladi.
- Cooldown oxirgi ogohlantirishdan boshlab hisoblanadi: 30 s ichida takroriy ogohlantirish bo'lmaydi, hatto shovqin pasayib, qayta ko'tarilgan bo'lsa ham.
- DEMO rejimi oddiy (foreground bo'lmagan) xizmatda ishlaydi va ilova uzoq vaqt fonda qolsa, tizim uni to'xtatishi mumkin.
- Repozitoriydagi `app/debug.keystore` faqat debug imzosi uchun. Release versiya uchun alohida, maxfiy kalit yarating.
