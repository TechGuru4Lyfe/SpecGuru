# SpecGuru

Kendi markanla bir cihaz spec görüntüleyici (Inware tarzı). Kotlin + Jetpack
Compose + Material 3. Salt-okunur, özel izin gerektirmez; Google taklidi veya
root bileşeni içermez.

## Açmak için
Android Studio (Ladybug veya üstü) ile `SpecGuru/` klasörünü aç → Gradle sync
→ Run. En düşük Android 7.0 (API 24), hedef Android 15 (API 35).

## Yapı
- `data/DeviceInfoRepository.kt` — tüm spec okuma mantığı tek yerde. Yeni bir
  spec eklemek istediğinde burada ilgili bölüme bir `SpecItem` ekle.
- `data/Models.kt` — `SpecCategory` enum'u kategorileri ve rotaları tanımlar.
- `ui/navigation/SpecApp.kt` — ana ekran + kategori detay ekranları.
- `ui/components/SpecList.kt` — kart listesi bileşeni.
- `ui/theme/Theme.kt` — marka renkleri (placeholder'ları kendi paletinle değiştir).

## Yeni kategori ekleme
1. `SpecCategory` enum'una bir giriş ekle (route + başlık).
2. `DeviceInfoRepository.section()` içindeki `when` bloğuna karşılığını ekle.
Ekran ve navigasyon otomatik oluşur.

## Notlar
- Kamera specleri `CameraManager.getCameraCharacteristics` ile okunur; CAMERA
  izni gerekmez.
- Gradle wrapper (`gradlew`) dahil değil — Android Studio ilk açılışta oluşturur,
  ya da `gradle wrapper` çalıştır.
