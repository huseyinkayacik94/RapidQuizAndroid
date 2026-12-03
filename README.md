# RapidQuiz — Android

Canlıdaki [RapidQuiz](https://rapidquiz.vercel.app) web oyununun Android sürümü (Kotlin + Jetpack Compose).
Aynı API'yi (`https://rapidquiz-api-liard.vercel.app/api/v1`) ve aynı skor tablosunu kullanır. Ayrıntılı proje dökümanı: [CLAUDE.md](CLAUDE.md).

- Paket adı: `com.huseyink.rapidquiz` · minSdk 26 · compile/targetSdk 37
- Hesap, reklam, analitik yok. Tek izin: `INTERNET`.

---

## Kurulum

1. **Android Studio** (güncel kararlı sürüm) kur. Android SDK Platform 37 ve bir emülatör (ör. "Medium Phone API 37") yüklü olmalı.
2. Projeyi Android Studio ile aç; Gradle senkronizasyonu bağımlılıkları indirir.
3. Komut satırından derleyeceksen JDK 17+ gerekir. Android Studio'nun JDK'sını kullanabilirsin:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   ```

## Çalıştırma ve test

```powershell
.\gradlew assembleDebug
```
```powershell
.\gradlew test lint
```
```powershell
.\gradlew connectedDebugAndroidTest
```
(Son komut açık bir emülatör/cihaz ister: Compose UI testleri.)

Debug derlemesi de varsayılan olarak **canlı API'ye** bağlanır.

### Yerel backend ile (isteğe bağlı)

1. `../RapidQuizBackend` içinde `docker compose up`. Backend `.env`'ine `DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1,10.0.2.2` ekle.
2. `local.properties` dosyasına (repoya girmez) şunu ekle:
   ```
   rapidquiz.debugApiBaseUrl=http://10.0.2.2:8000/api/v1
   ```
3. Gerçek cihaz için `10.0.2.2` yerine bilgisayarın LAN IP'sini yaz ve aynı IP'yi
   `app/src/debug/res/xml/network_security_config.xml` içine bir `<domain>` satırı olarak ekle (commit'leme).

Cleartext HTTP yalnızca debug derlemesinde ve yalnızca bu adresler için açıktır; release'de kapalıdır.

---

## Release derlemesi

Release derlemesinde tam **R8** (küçültme, karartma, optimizasyon) ve kaynak küçültme açıktır.
Keep kuralları: [app/proguard-rules.pro](app/proguard-rules.pro). kotlinx.serialization, Retrofit ve OkHttp kendi kurallarını getirir.

```powershell
.\gradlew bundleRelease
```
```powershell
.\gradlew assembleRelease
```
- AAB (Play Store'a yüklenecek): `app/build/outputs/bundle/release/app-release.aab`
- APK (cihazda denemek için): `app/build/outputs/apk/release/app-release.apk`
- R8 eşleme dosyası (çökme raporlarını okumak için): `app/build/outputs/mapping/release/mapping.txt`

> **Upload anahtarı tanımlı değilse** release derlemesi **debug anahtarıyla** imzalanır ve Gradle bir uyarı yazar.
> Böyle bir APK yalnızca yerel denemelik içindir; Play Console bunu kabul etmez.

### İmzalama (upload anahtarı)

Anahtar dosyası (`.jks`) ve şifreler **asla repoya girmez** (`.gitignore`'da `*.jks`, `*.keystore` var).
Gradle bunları `~/.gradle/gradle.properties` dosyasından veya aynı adlı ortam değişkenlerinden okur:

```properties
RAPIDQUIZ_UPLOAD_STORE_FILE=C:/Users/<sen>/keys/rapidquiz-upload.jks
RAPIDQUIZ_UPLOAD_STORE_PASSWORD=...
RAPIDQUIZ_UPLOAD_KEY_ALIAS=upload
RAPIDQUIZ_UPLOAD_KEY_PASSWORD=...
```

Her yeni yüklemeden önce `app/build.gradle.kts` içinde `versionCode`'u 1 artır; `versionName` semver kalır (`1.0.0`, `1.0.1`, …).
Zorunlu güncelleme için backend'deki `min_supported_version` kullanılır (uygulama açılışta `/config/` ile kontrol eder).

---

## Yayın: elle yapman gereken adımlar

1. **Upload anahtarı oluştur** (bir kez). Android Studio → *Build → Generate Signed App Bundle/APK → Create new…*
   ya da komut satırından:
   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\keys\rapidquiz-upload.jks" -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
   `.jks` dosyasını ve şifreleri repo **dışında** sakla, yedeğini al (kaybolursa Play Console'dan upload anahtarı sıfırlama istenir).
2. `~/.gradle/gradle.properties` (Windows'ta `C:\Users\<sen>\.gradle\gradle.properties`) dosyasına yukarıdaki dört `RAPIDQUIZ_UPLOAD_*` satırını ekle.
3. `.\gradlew bundleRelease` çalıştır; çıktıda "signed with the DEBUG key" uyarısı **olmamalı**.
4. **Play Console**'da (https://play.google.com/console) geliştirici hesabıyla yeni uygulama oluştur:
   ad "RapidQuiz", varsayılan dil Türkçe, tür **Oyun**, ücretsiz. Kategori: **Oyun → Bilgi yarışması (Trivia)**.
5. **Play App Signing**'i kabul et (varsayılan). İlk AAB yüklemesinde paket adı `com.huseyink.rapidquiz` kalıcı olarak bağlanır.
6. **Gizlilik politikası** sayfası hazırla ve URL'sini gir (web tarafında, ör. `https://rapidquiz.vercel.app/gizlilik`).
   İçerik: yalnızca oyuncunun girdiği takma ad herkese açık skor tablosunda görünür; kötüye kullanımı önlemek için
   IP adresinin tek yönlü hash'i saklanır; hesap, reklam, üçüncü tarafla paylaşım yok.
7. **Veri güvenliği formu:** toplanan tek kullanıcı verisi oyuncunun yazdığı takma addır (herkese açık skor tablosunda görünür;
   formda en yakın tür "Uygulama etkinliği → Diğer kullanıcı tarafından oluşturulan içerik"). Amaç: uygulama işlevi.
   Sunucu ayrıca kötüye kullanımı önlemek için IP'nin tek yönlü hash'ini tutar; üçüncü tarafla paylaşılmaz.
   Aktarım şifrelidir (HTTPS). Hesap olmadığı için veri silme talebi için bir iletişim e-postası ver.
   Formdaki seçenek adları değişebilir; seçerken Play Console'daki açıklamalara göre karar ver.
8. **İçerik derecelendirmesi** anketini doldur (şiddet/kumar vb. yok → genelde "3+" / "Herkes").
9. **Hedef kitle:** 13 yaş ve üzeri önerilir (takma adla herkese açık skor tablosu var).
10. **Mağaza girişi:** kısa açıklama (80 karakter), uzun açıklama (Türkçe), 512×512 uygulama simgesi,
    1024×500 öne çıkan görsel, en az 2 telefon ekran görüntüsü (kategoriler, soru, sonuç, skor tablosu).
11. **Dahili test** kanalı oluştur → `app-release.aab`'yi yükle → kendini test kullanıcısı olarak ekle →
    Play Store'dan kur ve bir quiz'i baştan sona oyna; skorun https://rapidquiz.vercel.app/leaderboard'da da göründüğünü kontrol et.
12. Sorun yoksa **Kapalı test** → **Üretim**'e yükselt. Yeni hesaplarda Google, üretime çıkmadan önce
    belirli sayıda test kullanıcısıyla belirli bir süre kapalı test isteyebilir; Play Console'da yazan şartı uygula.
13. (Önerilir) API projesinde Vercel ortam değişkenleri `THROTTLE_SESSIONS` ve `THROTTLE_FINISH`'i örn. `120/hour` yap ve yeniden deploy et
    (mobil operatörler çok kullanıcıyı aynı IP'den çıkarır).
14. API alan adını (`rapidquiz-api-liard.vercel.app`) **değiştirme**: mağazadaki sürümler bu adrese bağlıdır.

---

## Proje yapısı (kısa)

```
app/src/main/java/com/huseyink/rapidquiz/
├── data/        Retrofit arayüzü, DTO'lar, ApiError, QuizRepository
├── ui/          Ekranlar (categories, quiz, result, leaderboard), tema, navigasyon, ortak bileşenler
└── util/        İkon eşleme, biçimlendirme, isim kontrolü, sürüm kontrolü, reduced motion, titreşim
```
