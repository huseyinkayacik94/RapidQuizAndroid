# RapidQuiz — Android Uygulaması (Kotlin + Jetpack Compose)

> **Kullanım:** Bu dosyayı yeni Android Studio projesinin köküne `CLAUDE.md` olarak koy (istersen ayrıca `docs/PROJECT.md`).
> Claude Code her oturumda okur. Fazlar (§12) sırayla uygulanır; bir faz bitmeden sonrakine geçilmez.
> Kardeş dökümanlar: iOS → `IOS.md`, ortak proje dökümanı → `RapidQuizFrontend/docs/PROJECT.md`.
> Hazırlanma: 2026-12-03 · Canlı web: https://rapidquiz.vercel.app

---

## 1. Amaç

Canlıdaki **RapidQuiz** web uygulamasını (https://rapidquiz.vercel.app) **birebir, sade bir şekilde** Android'e taşımak.
Yeni özellik yok; aynı API, aynı kurallar, aynı skor tablosu. Web ve mobil oyuncular **aynı Top 10'da** yarışır.

**Oyun:** 5 kategori × 20 soru, her soru için 5 saniye, 4 şık. Kayıt/giriş yok. Quiz bitince isim girilir, skor tablosuna yazılır.
**Tüm oyun mantığı, süre ölçümü ve puanlama sunucudadır.** Uygulama yalnızca soruyu gösterir, cevabı gönderir, sonucu çizer.
İstemci puan hesaplamaz, doğru şıkkı tahmin etmez, sunucunun söylediğini gösterir.

### Kapsam (ekranlar)

| # | Ekran | İçerik |
|---|---|---|
| 1 | **Kategoriler** (açılış ekranı) | Logo + kısa slogan, 5 kategori kartı, sağ üstte "Skor tablosu" butonu |
| 2 | **Quiz** | "3-2-1" hazır sayacı → 20 soru (soru metni, 4 şık, dairesel 5 sn zamanlayıcı, 20 segmentli ilerleme, anlık puan) |
| 3 | **Sonuç** | Toplam puan, doğru sayısı, ortalama süre, isim formu → "Kaydet" |
| 4 | **Skor tablosu** | Sekmeler: "Tümü" + 5 kategori; Top 10 listesi; isim kaydedildiyse oyuncunun satırı vurgulu + sıra bilgisi |

### Kapsam dışı
Hesap/giriş, ayarlar ekranı, bildirim, paylaşım, çevrimdışı mod, reklam, analitik SDK'sı, karanlık tema, tablet/yatay düzen, ses.
(Web'deki ses efektleri v1'de yok; yerine kısa titreşim — §9.)

---

## 2. Teknoloji Yığını

| Katman | Seçim | Not |
|---|---|---|
| Dil | Kotlin (güncel kararlı 2.x) | |
| UI | Jetpack Compose (Compose BOM) + Material 3 | Tek Activity |
| Navigasyon | Navigation Compose (type-safe, `@Serializable` rotalar) | |
| Durum | `ViewModel` + `StateFlow` + Coroutines | DI kütüphanesi yok; elle `AppContainer` |
| HTTP | Retrofit + OkHttp | `logging-interceptor` yalnızca debug |
| JSON | kotlinx.serialization (`converter-kotlinx-serialization`) | `ignoreUnknownKeys = true` |
| İkonlar | `material-icons-extended` (R8 küçültür) | |
| Font | Poppins (başlık), Inter (gövde) — `res/font` içinde paketlenir | Google Fonts indirme yok |
| Konfeti | `nl.dionsegijn:konfetti-compose` (opsiyonel) | Yoksa basit bir `Canvas` animasyonu |
| Test | JUnit 4, `kotlinx-coroutines-test`, OkHttp `MockWebServer`, Compose UI Test | |

- **minSdk 26**, compileSdk/targetSdk: Play Console'un istediği güncel seviye (2026 itibarıyla 36).
- Gradle **version catalog** (`gradle/libs.versions.toml`); sürümler Android Studio'nun önerdiği güncel kararlı sürümler.
- Yeni bağımlılık eklemeden önce gerçekten gerekli mi diye sorgula. Hilt, Room, DataStore, Ktor, Coil **gerekmez**.

---

## 3. Proje Yapısı

```
RapidQuizAndroid/
├── CLAUDE.md                      # bu dosya
├── gradle/libs.versions.toml
├── app/
│   ├── build.gradle.kts           # buildConfigField API_BASE_URL (debug/release)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # INTERNET izni, portrait, tek Activity
│       │   ├── java/com/huseyink/rapidquiz/
│       │   │   ├── MainActivity.kt
│       │   │   ├── RapidQuizApp.kt          # Application → AppContainer
│       │   │   ├── AppContainer.kt          # Retrofit, Json, Repository tek yerde
│       │   │   ├── data/
│       │   │   │   ├── ApiService.kt        # Retrofit arayüzü (§5)
│       │   │   │   ├── Dto.kt               # @Serializable modeller (§5)
│       │   │   │   ├── ApiError.kt          # hata modeli + dönüştürücü (§6)
│       │   │   │   └── QuizRepository.kt    # suspend fonksiyonlar, Result/ApiError
│       │   │   ├── ui/
│       │   │   │   ├── theme/ (Color.kt, Type.kt, Shape.kt, Theme.kt)
│       │   │   │   ├── navigation/AppNavHost.kt
│       │   │   │   ├── categories/ (CategoriesScreen.kt, CategoriesViewModel.kt)
│       │   │   │   ├── quiz/ (QuizScreen.kt, QuizViewModel.kt, CountdownRing.kt, AnswerButton.kt, ProgressSegments.kt)
│       │   │   │   ├── result/ (ResultScreen.kt)
│       │   │   │   ├── leaderboard/ (LeaderboardScreen.kt, LeaderboardViewModel.kt, LeaderboardRow.kt)
│       │   │   │   └── components/ (ErrorState.kt, LoadingState.kt, PrimaryButton.kt)
│       │   │   └── util/ (CategoryIcons.kt, Haptics.kt, ReducedMotion.kt, VersionCheck.kt)
│       │   └── res/ (font/, values/strings.xml, mipmap/ uygulama ikonu)
│       ├── debug/res/xml/network_security_config.xml   # yalnızca yerel backend için cleartext
│       └── test/ , androidTest/
```

- Paket adı / `applicationId`: **`com.huseyink.rapidquiz`** (2026-12-03'te kesinleşti; Play Store'a çıktıktan sonra değiştirilemez).
- Kullanıcıya görünen tüm metinler **Türkçe** ve `strings.xml`'de; kod, yorum ve değişken adları İngilizce.
- `QuizViewModel` tek "oyun durumu" kaynağıdır (web'deki Pinia `quiz` store'unun karşılığı). Sonuç ve skor tablosu ekranı
  aynı quiz'in verisine ihtiyaç duyduğu için `QuizViewModel` **navigasyon grafiğinin "quiz" alt grafiğine** bağlanır
  (`navigation<QuizGraph> { … }` + `viewModel(viewModelStoreOwner = parentEntry)`), ya da `AppContainer` içinde tek
  bir `QuizSessionHolder` tutulur. En basit olan seçilir ve özette belirtilir.

---

## 4. Ortamlar ve Adresler

| Ortam | API temel adresi (`API_BASE_URL`) |
|---|---|
| **Production (release + debug varsayılanı)** | `https://rapidquiz-api-liard.vercel.app/api/v1` |
| Yerel backend, emülatör | `http://10.0.2.2:8000/api/v1` (yalnızca debug) |
| Yerel backend, gerçek cihaz | `http://<bilgisayarın-LAN-IP'si>:8000/api/v1` (yalnızca debug) |

> ⚠️ **Önemli:** `https://rapidquiz.vercel.app` **web sitesidir**, API değildir. Oraya yapılan her istek (ör.
> `https://rapidquiz.vercel.app/api/v1/categories/`) `200 OK` ile **`index.html` (HTML)** döner; JSON çözümleme hata verir.
> Uygulama **her zaman** `https://rapidquiz-api-liard.vercel.app/api/v1` adresine istek atar.

- Adres `app/build.gradle.kts` içinde `buildConfigField("String", "API_BASE_URL", "\"…\"")` ile verilir. Retrofit `baseUrl`'i
  **sonunda `/` ile** kurulur: `https://rapidquiz-api-liard.vercel.app/api/v1/`; endpoint yolları `/` ile **başlamaz** (`"categories/"`).
- Gizli anahtar yok, API anahtarı yok. APK'ya gizli bilgi konmaz.
- Yerel backend: `../RapidQuizBackend` içinde `docker compose up`. Emülatörden erişmek için backend `.env`'ine
  `DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1,10.0.2.2` eklenir (gerçek cihazda LAN IP'si de). Cleartext HTTP yalnızca
  `src/debug/res/xml/network_security_config.xml` ile ve yalnızca `10.0.2.2` / LAN IP için açılır; release'de kapalıdır.
- Swagger UI (tüm şema, dene-gör): https://rapidquiz-api-liard.vercel.app/api/docs/ · OpenAPI: https://rapidquiz-api-liard.vercel.app/api/schema/

---

## 5. API Sözleşmesi (v1)

Temel adres: **`https://rapidquiz-api-liard.vercel.app/api/v1`**. JSON, UTF-8, alan adları `snake_case`, zamanlar ISO 8601 UTC
(mikrosaniyeli olabilir: `2026-11-05T21:12:05.322884Z`). Kimlik doğrulama, cookie, CSRF **yok**. Oturum UUID'si yolda taşınır.

### 5.1 Her istekte gönderilecek başlıklar

```
Content-Type: application/json        (POST'larda)
Accept: application/json
X-Client-Type: android
X-Client-Version: <BuildConfig.VERSION_NAME>   örn. 1.0.0
```
Bir OkHttp `Interceptor` ekler. `X-Client-Type: android` oturumun `client_type`'ına yazılır (admin'de mobil kullanım ayrı görünür).
Zaman aşımı: bağlantı + okuma **10 sn**.

### 5.2 Uç noktalar

| # | Metot | Tam URL | Ne zaman |
|---|---|---|---|
| 1 | GET | `https://rapidquiz-api-liard.vercel.app/api/v1/config/` | Uygulama açılışında (sürüm kontrolü) |
| 2 | GET | `https://rapidquiz-api-liard.vercel.app/api/v1/categories/` | Kategoriler ekranı, skor tablosu sekmeleri |
| 3 | POST | `https://rapidquiz-api-liard.vercel.app/api/v1/sessions/` | Kategoriye tıklanınca (3-2-1 sayacı sırasında) |
| 4 | GET | `https://rapidquiz-api-liard.vercel.app/api/v1/sessions/{session_id}/current/` | **Her soru ekrana konduğu an** + yeniden bağlanınca |
| 5 | POST | `https://rapidquiz-api-liard.vercel.app/api/v1/sessions/{session_id}/answers/` | Şık seçilince veya süre dolunca |
| 6 | POST | `https://rapidquiz-api-liard.vercel.app/api/v1/sessions/{session_id}/finish/` | Sonuç ekranında isim kaydedilince |
| 7 | GET | `https://rapidquiz-api-liard.vercel.app/api/v1/leaderboard/?category={slug\|all}&period=all&limit=10` | Skor tablosu sekmeleri |
| – | GET | `https://rapidquiz-api-liard.vercel.app/api/v1/health/` | Yalnızca hata ayıklama (uygulama kullanmaz) |

### 5.3 İstek / yanıt örnekleri (canlı API'den alınmış biçimler)

**1) `GET /config/`**
```json
{ "min_supported_version": "1.0.0", "latest_version": "1.0.0",
  "total_questions": 20, "time_limit_ms": 5000, "answer_grace_ms": 500 }
```

**2) `GET /categories/`** — dizi döner (sıralı; sıra sunucudan gelir, istemci yeniden sıralamaz)
```json
[
  { "slug": "yazilim", "name": "Yazılım", "description": "Diller, araçlar ve kodlama kültürü",
    "icon": "code", "color": "#3B82F6", "total_questions": 20 },
  { "slug": "yapay-zeka", "name": "Yapay Zeka", "description": "Makine öğrenmesi, sinir ağları ve dil modelleri",
    "icon": "brain", "color": "#8B5CF6", "total_questions": 20 },
  { "slug": "bilgisayar-muhendisligi", "name": "Bilgisayar Mühendisliği", "description": "Donanım, ağlar ve işletim sistemleri",
    "icon": "cpu", "color": "#14B8A6", "total_questions": 20 },
  { "slug": "ulkeler", "name": "Ülkeler", "description": "Başkentler, bayraklar ve coğrafya",
    "icon": "globe", "color": "#F97316", "total_questions": 20 },
  { "slug": "fizik", "name": "Fizik", "description": "Kuvvet, enerji, ışık ve evren",
    "icon": "atom", "color": "#EC4899", "total_questions": 20 }
]
```
Kategoriler sabit kodlanmaz; yeni kategori eklenince uygulama güncellemesi gerekmemeli. Tanınmayan `icon` → varsayılan ikon.

**3) `POST /sessions/`**
```json
// istek
{ "category": "yapay-zeka" }
// yanıt 201
{
  "session_id": "8f3c2a1e-…",
  "category": { "slug": "yapay-zeka", "name": "Yapay Zeka" },
  "total_questions": 20,
  "time_limit_ms": 5000,
  "expires_at": "2026-12-03T15:10:00.123456Z",
  "question": {
    "id": 412, "position": 1,
    "text": "Transformer mimarisini tanıtan makalenin adı nedir?",
    "choices": [
      { "id": 1650, "text": "Attention Is All You Need" },
      { "id": 1648, "text": "Deep Residual Learning" },
      { "id": 1651, "text": "ImageNet Classification" },
      { "id": 1649, "text": "Generative Adversarial Nets" }
    ]
  }
}
```
Bu yanıttaki soru **yalnızca önden yüklenir**; süresi henüz başlamamıştır. Şıklar sunucunun karıştırdığı sırada gelir;
istemci **yeniden sıralamaz**. A/B/C/D etiketleri bu sıraya göre verilir. Doğru şık bilgisi hiçbir soru yanıtında yoktur.

**4) `GET /sessions/{id}/current/`** — sunucu saatini **bu çağrı** başlatır (`served_at`); tekrar çağrı süreyi sıfırlamaz.
```json
{
  "session_id": "8f3c2a1e-…", "total_questions": 20, "time_limit_ms": 5000,
  "remaining_ms": 4980, "total_score": 0,
  "expires_at": "2026-12-03T15:10:00.123456Z",
  "question": { "id": 412, "position": 1, "text": "…", "choices": [ … ] }
}
```
`remaining_ms`: sunucuya göre bu soru için kalan süre (yeniden bağlanınca zamanlayıcıyı buna göre ayarla).

**5) `POST /sessions/{id}/answers/`**
```json
// istek — süre dolduysa "choice_id": null
{ "question_id": 412, "choice_id": 1650 }
// yanıt 200 (ara soru)
{
  "is_correct": true, "timed_out": false, "correct_choice_id": 1650,
  "score_gained": 132, "total_score": 1270, "elapsed_ms": 1840,
  "finished": false,
  "next_question": { "id": 377, "position": 9, "text": "…", "choices": [ … ] },
  "summary": null
}
// yanıt 200 (20. soru)
{
  "is_correct": false, "timed_out": true, "correct_choice_id": 2001,
  "score_gained": 0, "total_score": 1799, "elapsed_ms": 5000,
  "finished": true, "next_question": null,
  "summary": { "total_score": 1799, "correct_count": 15, "total_questions": 20, "average_elapsed_ms": 2140 }
}
```
- `summary` ara sorularda `null` **veya hiç yok** olabilir → Kotlin'de `val summary: SummaryDto? = null`.
- `average_elapsed_ms` `null` olabilir (hiç süresinde cevap yoksa) → "—" göster.
- `timed_out: true` → süre doldu / `null` gönderildi / 5.500 ms aşıldı; o soruda seçili şık "cevapsız" gösterilir.

**6) `POST /sessions/{id}/finish/`**
```json
// istek
{ "player_name": "Ayşe" }
// yanıt 200
{
  "rank": 4, "in_top_10": true, "total_score": 2410,
  "player_name": "Ayşe", "category": "yapay-zeka",
  "leaderboard": [
    { "rank": 1, "player_name": "Mert", "score": 2780, "correct_count": 19,
      "finished_at": "2026-11-05T18:21:09.123456Z", "is_you": false },
    { "rank": 4, "player_name": "Ayşe", "score": 2410, "correct_count": 17,
      "finished_at": "2026-12-03T15:07:41.551002Z", "is_you": true }
  ]
}
```
- `rank` kategori içindeki gerçek sıradır (Top 10 dışında da gelir). `player_name` sunucunun temizlediği isimdir; bunu göster.
- `leaderboard` o kategorinin Top 10'udur; skor tablosu ekranı bu veriyle açılır (ekstra istek gerekmez), `is_you` satırı vurgulanır.
- Geçersiz isimde `400 validation_error` → `error.message` formun altında gösterilir (ör. "Bu isim kullanılamaz…").
  **Hatalı isim tek seferlik `finish` hakkını yakmaz**; kullanıcı düzeltip tekrar gönderebilir.
- Başarılı `finish` bir kez çalışır; ikinci çağrı `409 already_finished`.

**7) `GET /leaderboard/?category=all&period=all&limit=10`**
```json
{
  "category": null, "period": "all",
  "leaderboard": [
    { "rank": 1, "player_name": "HuseyinReis", "score": 1799, "correct_count": 15,
      "finished_at": "2026-11-05T21:12:05.322884Z" }
  ]
}
```
- `category=all` (veya boş) → "Tümü" sekmesi, yanıtta `"category": null`. Kategori sekmesi → `category=<slug>`.
- `limit` 1–50 (biz 10 kullanırız). Eşit satırlar aynı `rank`'i paylaşabilir. Liste boş olabilir → boş durum metni.

### 5.4 Kotlin modelleri (özet)

```kotlin
@Serializable data class ChoiceDto(val id: Long, val text: String)
@Serializable data class QuestionDto(val id: Long, val position: Int, val text: String, val choices: List<ChoiceDto>)
@Serializable data class CategoryDto(
    val slug: String, val name: String, val description: String,
    val icon: String, val color: String,
    @SerialName("total_questions") val totalQuestions: Int,
)
// SessionCreatedDto, CurrentDto, AnswerDto, SummaryDto, FinishDto, FinishEntryDto, LeaderboardDto, EntryDto, ConfigDto:
// alanlar §5.3'teki JSON ile birebir; snake_case alanlar @SerialName ile eşlenir.
```
- `Json { ignoreUnknownKeys = true }` — backend v1'e **yeni alan ekleyebilir**, uygulama kırılmamalı.
  Eksik olabilecek yanıt alanlarına varsayılan değer ver (`val summary: SummaryDto? = null`, `nextQuestion`, `averageElapsedMs`,
  leaderboard `category`).
- ⚠️ `explicitNulls = false` **kullanma**: istek gövdesindeki `null`'ları da atar. `AnswerRequest(questionId, choiceId = null)`
  gövdesinde `"choice_id": null` **mutlaka bulunmalı** (alan yoksa sunucu `400 validation_error` döner). Bunu testle doğrula.
- Tarihler `String` olarak tutulur; gerekirse `java.time.Instant.parse()` (mikrosaniyeyi destekler).
- `session_id` `String` olarak tutulur.

---

## 6. Hatalar

Tüm hatalar aynı gövdeyi kullanır; davranış **`error.code`'a göre** seçilir, `message` (Türkçe) kullanıcıya gösterilebilir.

```json
{ "error": { "code": "session_expired", "message": "Oturumun süresi doldu." } }
// doğrulama: "fields": { "player_name": ["…"] }  ·  429: "retry_after": 42 (sn)
```

| HTTP | `code` | Ne zaman | Uygulamanın tepkisi |
|---|---|---|---|
| 400 | `validation_error` | Eksik/geçersiz alan, uygunsuz isim | İsim formunda `message`'ı göster |
| 404 | `not_found` | Oturum/kategori yok | Hata durumu + "Kategorilere dön" |
| 409 | `wrong_question` | Gönderilen soru mevcut soru değil | `/current/` ile senkronize ol (§7.4) |
| 409 | `question_not_served` | Soru `/current/` ile başlatılmadan cevap | `/current/` çağır, sonra devam (§7.4) |
| 409 | `already_finished` | Biten oturuma cevap / ikinci isim | Quiz'i bitmiş say → sonuç ekranı |
| 409 | `quiz_not_completed` | 20 soru bitmeden finish | Olmamalı; genel hata |
| 410 | `session_expired` | Oturum 240 sn'yi aştı | "Oturumun süresi doldu" + "Yeniden başla" |
| 429 | `rate_limited` | IP başına hız sınırı | `message` + `retry_after` varsa "x sn sonra dene" |
| 5xx | `error` | Sunucu hatası | "Sunucuda bir sorun oluştu." + "Tekrar dene" |
| – | `network_error` (istemci) | Bağlantı yok / zaman aşımı | "Bağlantı kurulamadı. İnternetini kontrol et." + "Tekrar dene" |

- `ApiError(code: String, message: String, status: Int?, fields: Map<String, List<String>>?, retryAfter: Int?)`.
  Gövde çözülemezse `code = "error"`. `IOException` → `network_error`. Bilinmeyen `code` → genel hata.
- Hız sınırları (IP başına): oturum açma **30/saat**, `/current/` ve cevap **120/dk**, finish **30/saat**, skor tablosu **120/dk**.

---

## 7. Oyun Akışı ve Zamanlama (en kritik bölüm)

Web'deki `src/stores/quiz.ts` davranışı birebir taşınır.

### 7.1 Faz makinesi (`QuizViewModel`)

```
idle → loading → ready (3-2-1) → question ⇄ feedback (0,8 sn) → … → finished
                     ↘ error (Tekrar dene → resume) ↙
```

`QuizUiState`: `phase`, `category`, `totalQuestions (20)`, `timeLimitMs (5000)`, `question`, `questionBudgetMs`,
`questionToken` (soru her gösterildiğinde artar → zamanlayıcıyı yeniden başlatır), `answers: List<AnswerRecord>`,
`totalScore`, `summary`, `finishResult`, `error`, `submitting`.

### 7.2 Adım adım

1. **Kategoriye tıklama** → Quiz ekranına git, `phase = loading`, `POST /sessions/`. Başarılıysa `phase = ready`.
2. **Hazır sayacı:** "3 → 2 → 1" (1'er sn). Bu sırada oturum zaten açıktır.
3. **Soruyu gösterme (`showQuestion`)**: sayaç bitince soruyu **hemen** ekrana koy, `phase = question`,
   `questionBudgetMs = timeLimitMs`, `questionToken++`, ve **aynı anda** `GET /current/` çağır.
   Sunucunun süresi bu çağrıyla başlar → sayaç ve geri bildirim süreleri puandan yemez.
4. **Görsel zamanlayıcı** `questionBudgetMs`'ten 0'a iner (yalnızca görsel; puanı sunucu hesaplar).
   Monoton saat kullan: `withFrameNanos` / `SystemClock.elapsedRealtime()`; `delay(1000)` sayaçlı kayan zamanlayıcı kullanma.
   0'a ulaşınca otomatik `answer(null)`.
5. **Cevap (`answer(choiceId)`)**: `phase == question` ve `!submitting` değilse yok say. `submitting = true` → tüm şıklar kilitlenir
   (çift dokunma engeli). Eğer 3. adımdaki `/current/` isteği hâlâ sürüyorsa **önce onun bitmesini bekle** (`currentJob.join()`),
   sonra `POST /answers/`. (Aksi halde çok hızlı dokunuşta `409 question_not_served` alınır.)
6. **Geri bildirim:** yanıttaki `correct_choice_id` yeşil ✓, kullanıcının yanlış seçimi kırmızı ✗, `timed_out` ise "Süre doldu".
   `+score_gained` kısa animasyon, `totalScore` güncellenir, ilerleme segmenti boyanır. `phase = feedback`, **800 ms** sonra `advance()`.
7. **advance():** `finished == true` (veya `next_question == null`) → `phase = finished` → Sonuç ekranı.
   Aksi halde `question = next_question` → 3. adım (`showQuestion`).

### 7.3 Soru geçişi animasyonu

- Yeni soru **anında** gelir: giriş animasyonu (kısa kayma/fade, ≤200 ms) olabilir, **çıkış animasyonu olamaz**.
  `AnimatedContent` kullanılırsa `exit = ExitTransition.None` (eski sorunun çıkmasını beklemek oyuncunun 5 saniyesinden yer).
- `prefers-reduced-motion` karşılığı (§9): animasyonlar kapalı.

### 7.4 Ağ hataları ve senkronizasyon (`withRetry`, `syncCurrent`, `resume`)

- `/current/` ve `/answers/` ağ hatasında (`network_error`) **1 kez** yeniden denenir. `POST /sessions/` ve `finish` yeniden denenmez
  (kullanıcı "Tekrar dene"ye basar).
- `syncCurrent(force)`: `GET /current/` → `totalScore = total_score`; soru değiştiyse **veya** `force` **veya**
  `remaining_ms < timeLimitMs - 500` ise: `question = cur.question`, `questionBudgetMs = remaining_ms`, `phase = question`, `questionToken++`.
  `already_finished` gelirse → `finishLocally()`.
- Cevap hatası sonrası (`recoverFromAnswerError`):
  - `already_finished` → `finishLocally()` (eldeki cevaplardan özet kur: toplam puan, doğru sayısı, süresinde cevaplananların ortalaması).
  - `network_error`, `wrong_question`, `question_not_served` → `syncCurrent(force = true)`. Sunucudaki soru değişmişse cevap
    sunucuya ulaşmış ama yanıt kaybolmuştur → o soruyu "bilinmiyor/0 puan" olarak kaydet ve devam et.
  - Diğerleri → `phase = error`.
- **Hata ekranında "Tekrar dene"** → `resume()` = `syncCurrent(force = true)`; kaldığı sorudan, sunucunun kalan süresiyle devam eder.
- `session_expired` (410) → "Oturumun süresi doldu 😕" + "Yeniden başla" (aynı kategoriyle yeni oturum) + "Kategorilere dön".

### 7.5 Uygulama arka plana atılırsa / geri tuşu

- Sunucu saati durmaz. Uygulama `ON_START`'a döndüğünde, quiz `question`/`feedback` fazındaysa `resume()` çağrılır.
  Oturum 4 dakikayı aştıysa 410 gelir (yukarıdaki gibi ele al). Oturumu istemcide "dondurmaya" çalışma.
- Quiz sırasında sistem **geri tuşu/hareketi** → `BackHandler` ile onay diyaloğu: "Quiz'den çıkılsın mı? İlerlemen kaydedilmez."
  ("Çık" / "Devam et"). Çıkışta oturum yarım kalır ve skora yazılmaz (sunucuya ek istek yok).
- Quiz sırasında ekran kapanmasın: `Modifier.keepScreenOn()` veya `FLAG_KEEP_SCREEN_ON` (yalnızca Quiz ekranında).
- Ekran döndürme: Activity **portrait**'e sabit; yine de durum `ViewModel`'de olduğu için config değişikliğinde kaybolmaz.

### 7.6 Puanlama (yalnızca bilgi — istemci HESAPLAMAZ)

Doğru cevap = 100 + round(50 × (5000 − t) / 5000); yanlış/süre doldu = 0. Maksimum 3.000. `t` sunucuda ölçülür,
500 ms ağ toleransı vardır. Eşit puanda daha çok doğru, sonra daha erken bitiren üstte.

---

## 8. Ekranlar ve Tasarım

Web arayüzünün aynısı: açık krem zemin, canlı mor/pembe/sarı vurgular, oyunsu ve hızlı. **Her zaman açık tema** (sistem karanlık
olsa bile). Mobil öncelikli: 360 dp genişlikte yatay kaydırma olmadan.

### 8.1 Renkler (`ui/theme/Color.kt`)

| Token | Hex | Kullanım |
|---|---|---|
| `Bg` | `#FFF8F1` | Sayfa zemini (krem) |
| `BgGradientFrom → To` | `#FFE9F3 → #E8F0FF` | Kategoriler üst alanı, Sonuç ekranı arka planı |
| `Surface` | `#FFFFFF` | Kartlar |
| `Primary` / `PrimaryDark` | `#7C3AED` / `#5B21B6` | Ana butonlar, logo, seçili sekme |
| `Secondary` | `#FF4D8D` | İkincil vurgu |
| `Accent` | `#FFC233` | Puan, rozet, "Top 10'dasın" kartı kenarı |
| `Success` / `SuccessDark` | `#22C55E` / `#15803D` | Doğru cevap (beyaz metin koyu tonda) |
| `Danger` / `DangerDark` | `#EF4444` / `#B91C1C` | Yanlış cevap, son 2 saniye |
| `Text` | `#1E1B4B` | Ana metin |
| `TextMuted` | `#5B5B7D` | İkincil metin (krem üzerinde AA) |

**Şık butonları (A–D)** — beyaz metinle AA kontrastı için koyu tonlar; alt kenarda 4 dp "kalın gölge" (basılınca kaybolur):

| Şık | Renk | Gölge |
|---|---|---|
| A | `#2563EB` mavi | `#1E40AF` |
| B | `#C2410C` turuncu | `#7C2D12` |
| C | `#0F766E` turkuaz | `#134E4A` |
| D | `#BE185D` pembe | `#831843` |

**Kategori renkleri ve ikonları** API'den gelir (`color`, `icon`). İkon eşlemesi (`util/CategoryIcons.kt`):
`code → Icons.Rounded.Code`, `brain → Icons.Rounded.Psychology`, `cpu → Icons.Rounded.Memory`,
`globe → Icons.Rounded.Public`, `atom → Icons.Rounded.Science`, bilinmeyen → `Icons.Rounded.Quiz`.
`color` hex'i `Color(android.graphics.Color.parseColor(hex))` ile çevrilir; geçersizse `Primary`.

### 8.2 Tipografi ve şekil

- Başlıklar **Poppins** 700; gövde **Inter** 400/500 (`res/font`, `FontFamily`).
- Soru metni 22 sp, şık metni 17–18 sp, temel 16 sp. Font ölçeği büyütülünce metin taşmamalı (satır kırılır, kesilmez).
- Köşe yarıçapı: kart 20 dp, buton 16 dp. Boşluklar 4/8 dp katları. Ekran kenar boşluğu 16 dp, içerik en fazla 640 dp genişlik.
- Dokunma alanları en az 48 dp; **şık butonları en az 56 dp** yükseklikte, tam genişlik.

### 8.3 Ekran ayrıntıları

**Kategoriler (başlangıç rotası)**
- Üst: "Rapid **Quiz**" logosu (Poppins; "Quiz" `Primary` renginde), alt metin: "Kategori seç · 20 soru, her biri 5 saniye. Hazır mısın?" (web metinleri),
  sağ üstte 🏆 ikon butonu (içerik açıklaması "Skor tablosu").
- 5 kategori kartı (`LazyColumn`): solda renkli daire içinde ikon, ad (kalın), açıklama, "20 soru · soru başına 5 sn".
  Basınca hafif küçülme (`scale 0.97`).
- Yükleniyor: iskelet kartlar. Hata: mesaj + "Tekrar dene".

**Quiz**
- Üst satır: sol "✕" (çıkış onayı), ortada kategori adı, sağda anlık puan (`Accent` rozet, sayarak artar).
- 20 segmentli ilerleme: doğru = yeşil, yanlış = kırmızı, süre doldu = gri, mevcut = mor kenarlı, gelecek = açık gri. Altında "7/20".
- `CountdownRing` (Canvas): dairesel, ortasında kalan saniye (tam sayı, yukarı yuvarlanmış). Kalan > 3 sn yeşil,
  2–3 sn sarı (`Accent`), < 2 sn kırmızı + hafif nabız (reduced motion'da nabız yok).
- Soru kartı (beyaz, 20 dp köşe) + altında 4 şık butonu (A–D etiketli daire + metin).
- Geri bildirimde: doğru şık `SuccessDark` + ✓ ikonu, kullanıcının yanlış şıkkı `DangerDark` + ✗ ikonu + hafif sallanma,
  diğerleri soluk (alpha 0.5). İkonla da gösterilir (yalnızca renk değil).
- Hazır sayacı: tam ekran büyük "3", "2", "1" (her biri ölçek animasyonu), üstte kategori adı.
- Yükleniyor / hata durumları aynı ekran içinde (ayrı ekran yok).
- **Klavye kısayolları** (fiziksel klavye/emülatör): 1–4 ve A–D şık seçer (`onKeyEvent`).

**Sonuç**
- Arka plan gradyan. "Quiz bitti! 🎉", büyük toplam puan (0'dan sayarak artar), "20'de 15 doğru", "Ortalama 2,1 sn" (`average_elapsed_ms`
  null → "—"). Puan biçimi Türk yerel ayarı: `1.799`.
- İsim formu: `OutlinedTextField` (en fazla 20 karakter, `ImeAction.Done`), "Skor tablosuna kaydet" butonu.
  İstemci ön kontrolü: kırpılmış uzunluk 2–20, yalnızca harf (Türkçe dahil) / rakam / boşluk / `_ - .`
  (`^[\p{L}\p{N} _.\-]{2,20}$`). Asıl kural sunucudadır; sunucu `message`'ı formun altında gösterilir.
- Gönderirken buton kilitli + yükleniyor. Başarılı → Skor tablosu (kategori = bu quiz'in kategorisi, `finishResult` ile).
- Alt butonlar: "Tekrar oyna" (aynı kategori, yeni oturum), "Kategori değiştir" (Kategoriler). İsim girmeden çıkmak serbesttir.
- Konfeti: sonuç ekranı açılınca hafif; `in_top_10` ise kaydettikten sonra daha yoğun. Reduced motion'da yok.

**Skor tablosu**
- Başlık "Skor tablosu 🏆". Yatay kaydırılabilir sekmeler (`ScrollableTabRow` veya chip satırı): "Tümü" + API'den gelen kategoriler.
- Quiz sonrasında açıldıysa üstte kart: "Top 10'dasın! 🎉" veya "Top 10'a az kaldı! 💪", altında "**Ayşe**, sıran **#4** · 2.410 puan".
  O kategori sekmesi seçili açılır ve liste `finishResult.leaderboard`'dan gelir (`is_you` satırı `Primary` kenarlı/vurgulu).
  Başka sekmeye geçilince normal `GET /leaderboard/` kullanılır.
- Satır: sıra (ilk 3'te 🥇 🥈 🥉, erişilebilirlik etiketi "Birinci/İkinci/Üçüncü"), isim, "15 doğru", puan (sağda, kalın).
- Boş liste: "Henüz kimse yok. İlk sen ol! 🚀". Hata: mesaj + "Tekrar dene". Aşağı çekerek yenileme (`PullToRefreshBox`).
- Alt buton: "Oyna" → Kategoriler.

### 8.4 Navigasyon

```kotlin
@Serializable object Categories                       // startDestination
@Serializable data class Quiz(val slug: String)
@Serializable object Result
@Serializable data class Leaderboard(val category: String? = null, val mine: Boolean = false)
```
- Quiz → Result: `popUpTo<Quiz> { inclusive = true }` (geri tuşu quiz'e dönmez). Result → Leaderboard(mine = true).
- Result'ta geri → Kategoriler. Leaderboard'da geri → önceki ekran.
- Quiz'den sonra "Tekrar oyna" → `Quiz(slug)` (yeni oturum, önceki durum sıfırlanır).

---

## 9. Erişilebilirlik, His ve Platform Ayrıntıları

- Kontrast WCAG AA. Doğru/yanlış renk + ikon. Tüm ikon butonlarında `contentDescription` (Türkçe).
- TalkBack: şık butonu "A şıkkı: Attention Is All You Need"; geri bildirimde "Doğru!" / "Yanlış. Doğru cevap: …" /
  "Süre doldu" duyurusu (`liveRegion = LiveRegionMode.Polite`). Zamanlayıcı her saniye **duyurulmaz** (yalnızca son 3 sn opsiyonel).
- **Reduced motion:** `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` ise nabız, sallanma, konfeti, sayarak artma kapalı.
- **Titreşim (ses yerine):** doğruda kısa `HapticFeedbackType.Confirm` / `LongPress`, yanlışta `Reject` (API seviyesine göre).
- Status bar / navigation bar: edge-to-edge, `WindowInsets` ile içerik çakışmaz; açık zemin için koyu sistem ikonları.
- Uygulama ikonu: mor zemin üzerinde beyaz şimşek/soru işareti (adaptive icon). Uygulama adı: **RapidQuiz**.
- `AndroidManifest`: yalnızca `INTERNET` izni. `android:screenOrientation="portrait"`. Yedekleme gerekmez (`allowBackup=false`).

### 9.1 Sürüm kontrolü (`GET /config/`)

- Açılışta arka planda çağrılır; başarısızsa sessizce geçilir (oyunu engellemez).
- `VERSION_NAME < min_supported_version` (semver karşılaştırma) → kapatılamayan diyalog: "Yeni sürüm gerekli. Devam etmek için
  uygulamayı güncelle." + "Güncelle" (Play Store sayfasını açar). Ayrı ekran değil, diyalog.
- `VERSION_NAME < latest_version` → kapatılabilir küçük bir bilgi (Snackbar) — opsiyonel.
- `time_limit_ms` / `total_questions` sabit kodlanmaz; oturum yanıtındaki değerler kullanılır.

---

## 10. Test

- **Birim:** `QuizViewModel` akışı (`MockWebServer` + `runTest` + sanal zaman): başla → ready → showQuestion `/current/` çağırır →
  cevap → 800 ms feedback → sonraki soru; süre dolunca `choice_id: null`; `/current/` beklenmeden cevap gönderilmez;
  ağ hatasında 1 yeniden deneme; `wrong_question` → senkronizasyon; `already_finished` → yerel özet; 410 → hata durumu.
- **Birim:** `ApiError` dönüştürücü (hata gövdesi, ağ hatası, bozuk gövde), semver karşılaştırma, isim ön kontrolü, ikon eşleme.
- **JSON:** canlıdan alınmış örnek yanıtlar (`src/test/resources/*.json`) ile çözümleme; bilinmeyen alan eklenmiş yanıt da çözülmeli.
- **UI (Compose):** Kategoriler listesi çizilir; skor tablosunda `is_you` vurgusu; şıklar `submitting` iken tıklanamaz.
- **Elle uçtan uca (gerçek cihaz + canlı API):** bir kategori → 20 soru (bazıları süre dolarak) → isim → Top 10'da görün;
  aynı skor web'deki skor tablosunda da görünmeli (https://rapidquiz.vercel.app/leaderboard).

---

## 11. Yayın (Google Play)

1. Play Console'da uygulama oluştur (`com.huseyink.rapidquiz`), "Oyun → Bilgi yarışması" kategorisi.
2. İmzalama: Play App Signing; upload anahtarı (`.jks`) **repoya girmez**, şifreler `~/.gradle/gradle.properties` veya ortam değişkeninde.
3. Release: `minifyEnabled true` + R8; kotlinx.serialization ve Retrofit için gerekli keep kuralları (kütüphanelerin consumer kuralları yeterli
   değilse ekle). `versionCode` her yüklemede artar, `versionName` semver (`1.0.0`).
4. **Veri güvenliği formu:** Toplanan veri: yalnızca oyuncunun girdiği takma ad (herkese açık skor tablosunda görünür) ve sunucu tarafında
   kötüye kullanım için IP'nin tek yönlü hash'i. Hesap yok, reklam yok, üçüncü taraf paylaşım yok. Gizlilik politikası URL'si gerekir
   (basit bir sayfa — web tarafında ayrıca hazırlanmalı).
5. İçerik derecelendirmesi anketi, mağaza görselleri (360 dp ekran görüntüleri), kısa/uzun açıklama (Türkçe).
6. Önce **Dahili test** kanalı → kendi cihazında uçtan uca oyna → Kapalı test → Üretim.

---

## 12. Fazlar (Claude Code ile)

Her fazı ayrı bir dalda iste; faz sonunda `./gradlew test lint assembleDebug` temiz olmalı ve kısa bir özet verilmeli
(ne yapıldı, nasıl denenir, bir sonraki faz için not). Bu dökümanda olmayan bir karar gerekirse en basit makul seçenek seçilir ve
özette belirtilir. **API sözleşmesi istemcide varsayımla genişletilmez;** eksik bir şey varsa backend'de çözülür (önce sor).

### Faz A1 — İskelet ve API katmanı
- Proje, version catalog, tema (renkler, fontlar, şekiller), tek Activity + boş NavHost.
- `AppContainer`, Retrofit + OkHttp (başlık interceptor'ı, 10 sn zaman aşımı), DTO'lar, `ApiError`, `QuizRepository`.
- `BuildConfig.API_BASE_URL` (debug/release), debug-only network security config.
- Testler: JSON çözümleme + hata dönüştürücü (`MockWebServer`).

```
CLAUDE.md'yi baştan sona oku. Sadece "Faz A1 — İskelet ve API katmanı"nı uygula.
§2 teknoloji, §3 yapı, §4 adresler, §5 API sözleşmesi ve §6 hatalara birebir uy.
Bitince ./gradlew test lint assembleDebug çalıştır, özet ver. Faz A2'ye geçme.
```

### Faz A2 — Kategoriler ve Skor tablosu
- Kategoriler ekranı (API'den), ikon/renk eşleme, yükleniyor/hata durumları.
- Skor tablosu: sekmeler, liste, madalyalar, boş durum, aşağı çekip yenileme.
- `GET /config/` sürüm kontrolü diyaloğu.

```
CLAUDE.md'yi oku. Faz A1 tamamlandı. Sadece "Faz A2 — Kategoriler ve Skor tablosu"nu uygula (§8.1–8.4, §9.1).
Canlı API'ye karşı emülatörde çalıştığını doğrula. Testleri ekle ve çalıştır, özet ver. Faz A3'e geçme.
```

### Faz A3 — Quiz akışı
- `QuizViewModel` faz makinesi (§7 tamamı), hazır sayacı, `CountdownRing`, şık butonları, ilerleme, geri bildirim, çıkış onayı,
  arka plandan dönüşte `resume()`, ekranı açık tutma, klavye kısayolları.
- Testler: §10'daki ViewModel senaryoları.

```
CLAUDE.md'yi oku. Faz A1–A2 tamamlandı. Sadece "Faz A3 — Quiz akışı"nı uygula.
§7 (zamanlama, /current/ çağrısı, çıkış animasyonu yok, yeniden deneme ve senkronizasyon) birebir uygulanmalı.
ViewModel testlerini sanal zamanla yaz ve çalıştır. Gerçek cihazda/emülatörde bir quiz'i baştan sona oyna, özet ver.
```

### Faz A4 — Sonuç, isim ve skor tablosuna yazılma
- Sonuç ekranı, isim formu (ön kontrol + sunucu mesajı), `finish`, skor tablosuna `mine` ile geçiş ve vurgulu satır,
  "Tekrar oyna" / "Kategori değiştir", konfeti.

```
CLAUDE.md'yi oku. Faz A1–A3 tamamlandı. Sadece "Faz A4 — Sonuç, isim ve skor tablosu"nu uygula (§5.3-6, §8.3).
Canlı API'de uçtan uca oyna; skorun web skor tablosunda da göründüğünü doğrula. Testler + özet.
```

### Faz A5 — Cilalama ve yayın hazırlığı
- Erişilebilirlik (§9), reduced motion, titreşim, uygulama ikonu, edge-to-edge, release build (R8), README (kurulum, imzalama,
  Play Console adımları — elle yapılacakları numaralı liste olarak).

```
CLAUDE.md'yi oku. Faz A1–A4 tamamlandı. Sadece "Faz A5 — Cilalama ve yayın hazırlığı"nı uygula (§9, §11).
Release APK/AAB'yi derle ve release build'de uçtan uca bir quiz oyna. Benim elle yapmam gereken adımları
README.md'ye numaralı liste olarak yaz. Gizli bilgileri (keystore, şifre) asla repoya koyma.
```

---

## 13. Kabul Kriterleri

- [ ] Uygulama açılınca 5 kategori API'den gelir; 🏆 butonu skor tablosunu açar.
- [ ] Her kategoriden quiz başlar, 3-2-1 sonrası tam 20 soru gelir; her soru gösterildiği an `/current/` çağrılır.
- [ ] Süre 5 sn'de dolar, `choice_id: null` gider, soru 0 puanla geçilir; bir soru cevaplanmadan sonrakine geçilemez.
- [ ] Cevap sonrası doğru/yanlış renk **ve** ikonla 0,8 sn gösterilir; soru geçişinde çıkış animasyonu yoktur.
- [ ] Çift dokunuş ikinci cevap göndermez; uçak modu aç/kapa sonrası "Tekrar dene" kaldığı sorudan devam ettirir.
- [ ] Sonuç ekranında puan, doğru sayısı, ortalama süre görünür; geçersiz isimde sunucunun Türkçe mesajı görünür ve tekrar denenebilir.
- [ ] İsim kaydedilince skor tablosu o kategoride açılır, oyuncunun satırı vurgulu ve sırası yazılıdır; aynı skor web'de de görünür.
- [ ] Skor tablosunda "Tümü" + 5 kategori sekmesi çalışır.
- [ ] Admin panelinde bu oturumların `client_type` değeri `android`'dir.
- [ ] 360 dp genişlikte ve büyük font ölçeğinde taşma/kayma yok; TalkBack ile oynanabilir; animasyonlar kapalıyken çalışır.
- [ ] Release build'de istekler yalnızca `https://rapidquiz-api-liard.vercel.app/api/v1` adresine gider; cleartext kapalıdır.

---

## 14. Backend Notları (mobil için)

- **Zorunlu backend değişikliği yok.** Canlı API mobil için hazır: cookie/CSRF yok, CORS native uygulamayı etkilemez,
  `X-Client-Type: android` tanınır, `/config/` sürüm kontrolü mevcut.
- **Önerilen (kod değil, Vercel ortam değişkeni):** Mobil operatörler çok sayıda kullanıcıyı aynı IP'den çıkarır (CGNAT).
  Oturum açma ve finish limiti IP başına 30/saat olduğundan aynı operatördeki oyuncular `429` alabilir. API projesinde
  `THROTTLE_SESSIONS` ve `THROTTLE_FINISH` örn. `120/hour` yapılıp yeniden deploy edilebilir.
- **API adresi sabit kalmalı:** Mağazadaki eski sürümlerin içine `rapidquiz-api-liard.vercel.app` gömülüdür. Vercel'deki API
  projesinin adı/alan adı değiştirilmemeli; ileride özel alan adı alınırsa eskisi de çalışmaya devam etmeli.
- v1 sözleşmesine yalnızca geriye uyumlu ekleme yapılır (alan silme/yeniden adlandırma yasak). Kırıcı değişiklik → `/api/v2/`.
- Supabase ücretsiz proje 7 gün boşta kalırsa duraklar; Vercel soğuk başlangıcı ilk isteği yavaşlatabilir (10 sn zaman aşımı yeterli).
