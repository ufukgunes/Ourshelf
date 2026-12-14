# PROJE SPESİFİKASYONU: OURSHELF

> **Revizyon 5 (2026-12-14):** İlk yayın **Android + iOS birlikte**; **eşleşme modu ilk sürüme alındı**; ilk sürümde paylaşım **erken erişim olarak ücretsiz** (abonelik TMDB ticari lisansından sonra açılır); bulut katmanı SDK yerine **REST + Ktor**. Ayrıntı: Bölüm 12.
>
> **Revizyon 3 (2026-11-18):** Uygulamanın adı **Unwind → Ourshelf** oldu. Odak, "kişisel boş zaman listesi"nden **"paylaşılabilir raflar"** konseptine kaydı. Mimari **Kotlin Multiplatform + Compose Multiplatform** (Android + iOS) olarak değişti. Önceki revizyonların notları için bkz. Bölüm 12.

---

## 1. Kimlik

| | |
|---|---|
| **Ad** | Ourshelf ("our shelf / ourselves" kelime oyunu) |
| **Slogan** | EN: *Your shelf. Our shelf.* · TR: *Senin rafın. Bizim rafımız.* |
| **Paket adı** | `com.ourshelf.app` (ilk yayından sonra değiştirilemez) |
| **Mağaza başlığı** | EN: `Ourshelf: Watch, Read & Play Together` · TR: `Ourshelf: Birlikte İzle, Oku, Oyna` (≤30 karakter kısaltması mağaza kurallarına göre seçilecek) |
| **Kısa açıklama (≤80)** | TR: "İzleyeceğin, okuyacağın, oynayacağın her şey tek rafta. Sevdiklerinle paylaş." · EN: "Everything you'll watch, read & play, on one shelf. Share it with your people." |
| **Platformlar** | Android + iOS (aynı anda ilk yayın) |
| **Diller** | Türkçe + İngilizce |

**Yayın öncesi kontroller:** TÜRKPATENT / EUIPO marka araması, alan adı, Play Store + App Store isim araması. (İlk web taramasında "Ourshelf" adlı uygulama bulunmadı; benzer isimli "YourShelf" kitap uygulaması var.)

---

## 2. Konsept: Üç Katmanlı Raf

Uygulamanın temel nesnesi **raf**tır. Film, dizi, kitap, oyun, albüm ve podcast'ler raflarda durur.

1. **Benim rafım (kişisel):** Cihazda, gizli, çevrimdışı çalışır (Local-First). Hesap gerektirmez.
2. **Bizim rafımız (paylaşılan):** Davet bağlantısıyla eş, arkadaş, aile, kitap kulübü katılır; canlı senkronize olur. **Uygulamanın asıl farkı.**
3. **Raf vitrini (herkese açık bağlantı):** "2026 favorilerim" gibi bir raf web bağlantısıyla paylaşılır; uygulaması olmayan da görür ve kendi rafına kopyalayabilir. **Büyüme motoru.**

**Rekabet notu (Kasım 2026):** Çiftlere yönelik film uygulamaları (WeWatch Together, Shared Watchlist, CineDuo, NxtUp, Swatched…) kalabalık; neredeyse hepsi **sadece film/dizi** ve **kaydırarak eşleşme** sunuyor. Ourshelf'in farkı: **tüm medya türleri**, **estetik/dokunsal deneyim**, **gizlilik** (kişisel veri cihazda) ve çiftlerle sınırlı olmayan **raf** konsepti.

---

## 3. Özellik Planı

| Sürüm | Özellik | Durum |
|---|---|---|
| **İlk yayın** | Kişisel raf, Lounge, arama (Omni-Search), detay | ✅ (Android) |
| | "WOW" UI: ambiyans ışığı, 3B tactile poster, shared element geçişleri, Finisher Stamp | ✅ (Android) |
| | Raflar: oluşturma, düzenleme, sürükle-bırak sıralama | ✅ (Android) |
| | Karar çarkı (Roulette), ISBN barkod okuyucu, Logbook + paylaşım kartı, paylaşım menüsünden ekleme | ✅ (Android; iOS paylaşım eklentisi bekliyor) |
| | **Paylaşılan raflar:** davet bağlantısı/kodu, üyeler, birlikte ekle/çıkar | ✅ kod + otomatik test (cihazda iki telefonla deneme bekliyor) |
| | **"Ben de varım 👍" / "bana göre değil" oyları** + aktivite akışı | ✅ aynı |
| | **Eşleşme modu:** raftaki oylanmamış eserler + haftanın popülerleri kaydırılır; herkes "varım" deyince "Eşleşme!" | ✅ aynı |
| | **Ortak karar çarkı** (yalnızca herkesin istediği, bitmemiş eserler) | ✅ aynı |
| | **Birlikte bitti:** bitiren üye işaretler, eser kendi kütüphanesine de "bitti" olarak geçer | ✅ aynı |
| | **Paylaşım verimi sil** (Ayarlar): hesabı, kurduğu rafları ve üyeliklerini siler — mağaza şartı | ✅ aynı |
| **İlk güncelleme** | **Planla:** "Cuma 21:00 film gecesi" → herkese bildirim (FCM) | Faz D sonrası |
| | Raf vitrini + "rafı kopyala" | Faz E |
| | Ortak özet ("Bu ay birlikte 4 film, 1 kitap") | Faz E |
| **Sonra** | Widget'lar, Drive yedeği, akıllı listeler, temalar, alternatif ikonlar (hepsi ücretsiz) | Faz E |

---

## 4. Marka Öğeleri

* **Mühür:** **"FIN."** (film jeneriğindeki "son"; kitap ve oyun için de anlamlı). Paylaşılan rafta bitirilince altında üyelerin baş harfleri.
* **İkon:** Birbirine yaslanmış iki poster.
* **Dil:** "Raf", "Bizim raf", "Birlikte". Ana ekran adı: **Lounge** (gerekirse "Rafım" olarak değiştirilebilir).

---

## 5. Mimari ve Teknoloji Yığını

**Kotlin Multiplatform + Compose Multiplatform.** Kodun ~%85-90'ı ortak (`commonMain`); platforma özgü parçalar `expect/actual` ile.

| Katman | Ortak (commonMain) | Android | iOS |
|---|---|---|---|
| UI | Compose Multiplatform, Material 3 | — | — |
| Navigasyon / ViewModel | JetBrains Navigation Compose + Lifecycle ViewModel (KMP) | | |
| DI | Koin | | |
| Ağ | Ktor Client + kotlinx.serialization | OkHttp engine | Darwin engine |
| Veritabanı | Room KMP (+ FTS4) | | BundledSQLiteDriver |
| Ayarlar | DataStore KMP | | |
| Zaman | kotlinx-datetime | | |
| Görsel | Coil 3 (KMP) | | |
| Renk çıkarma | `expect` | AndroidX Palette | Kendi median-cut / k-means uygulamamız |
| Shader | `expect` | AGSL `RuntimeShader` (API 33+) / Canvas fallback | Skia `RuntimeEffect` |
| Eğim sensörü | `expect` | `TYPE_GAME_ROTATION_VECTOR` | CoreMotion |
| Haptik | `expect` | `Vibrator` / `HapticFeedbackConstants` | `UIImpactFeedbackGenerator` |
| Barkod | `expect` | ML Kit + CameraX | VisionKit / AVFoundation |
| Bulut (Faz C) | **Firebase REST API + Ktor** (Auth + Firestore; SDK yok, iki platformda aynı kod). Anlık dinleme yok: raf ekranı açıkken 8 sn'de bir `updatedAt` yoklanır | — | — |
| Ödeme | RevenueCat `purchases-kmp` | | |
| Widget | — | Jetpack Glance | WidgetKit (Swift) |

* **Android:** minSdk 26. Compose Multiplatform Android'de birebir Jetpack Compose'dur, **performans farkı yoktur.**
* **iOS:** Skia ile çizim, 120Hz destekli. Uygulama boyutu ~10-15 MB daha büyük, açılış biraz daha uzun olabilir.
* **Mac yok:** Geliştirme Windows'ta. iOS derlemesi **bulutta (GitHub Actions macOS / Codemagic)**: her değişiklikte derleme + simülatörde çalıştırma + ekran görüntüsü. Xcode projesi `iosApp/project.yml` ile **XcodeGen** tarafından CI'da üretilir. Gerçek iPhone testi TestFlight ile (Apple Developer: 99 $/yıl).

---

## 6. Veri Sağlayıcıları ve Lisans

`MediaSearchProvider` arayüzü (Adapter Pattern):

```kotlin
interface MediaSearchProvider {
    val name: String
    val supportedTypes: Set<MediaType>
    suspend fun search(query: String, type: MediaType, page: Int = 1): Result<List<MediaSearchResult>>
    suspend fun details(result: MediaSearchResult): Result<MediaSearchResult>
}
```

Eser kaydedilince kayıt **hemen** yazılır; zenginleştirme ve poster/renk işleme arka planda yapılır.

| Tür | Sağlayıcı | Anahtar | Not |
|---|---|---|---|
| Film & Dizi | **TMDB** | v4 Read Token (`local.properties`) | Ücretsiz katman ticari olmayan kullanım içindir → **yayından önce ticari şartlar netleştirilmeli.** TMDB + JustWatch atfı zorunlu. |
| Kitap | **OpenLibrary** (+ Google Books yedek) | Yok | User-Agent zorunlu. Aynı kitabın baskıları başlık+yazara göre birleştirilecek (Faz B). |
| Oyun | **IGDB** | Cloudflare Worker proxy (`proxy/`) | Twitch secret istemcide tutulmaz. Bitirme süresi: IGDB `game_time_to_beats`. HowLongToBeat kullanılmaz. |
| Albüm & Podcast | **iTunes Search API** | Yok | ~20 istek/dk → debounce + önbellek. |
| Geliştirme | **MockProvider** | Yok | Anahtar yoksa ilgili tür Mock ile çalışır ("Örnek veri" ipucu). |

---

## 7. "WOW" Deneyimi (İmza Kurallar)

Tüm efektler sistemin "animasyonları kaldır" ayarına ve uygulama içi **Hareket efektleri / Dokunsal geri bildirim** ayarlarına uyar.

* **A. Ambiyans ışığı:** Posterin 2 rengi + türetilmiş 3. ton, yavaşça nefes alan mesh gradient; altta okunabilirlik scrim'i. ✅ Android'de cihazda doğrulandı (Xiaomi 15 Ultra, AGSL).
* **B. Tactile poster:** ±12° eğim + speküler parlama; sensör yoksa parmakla sürükleme. Sensör yalnızca ekran RESUMED iken dinlenir.
* **C. Karar çarkı:** 3B karusel, her geçişte `CLOCK_TICK`; sonuç önceden seçilir, animasyon ona göre hesaplanır. Filtreler: süre, tür, platform. Paylaşılan rafta "ortak çark".
* **D. Shared element geçişleri:** `spring(StiffnessMediumLow, DampingRatioLowBouncy)`; anahtar, posterin hangi raftan açıldığını içerir.
* **E. FIN. mührü:** 800 ms basılı tut → güçlenen titreşim → mühür → puan + anı notu kartı → "Geri al". TalkBack/VoiceOver için tek dokunuşla tamamlama eylemi.

---

## 8. Veri Modeli

### 8.1 Yerel (Room — kişisel raf ve paylaşılan rafların önbelleği)
* **`media_items`**: id, externalId (unique), mediaType, title, subtitle, posterUrl, localPosterFile (dosya adı), backdropUrl, dominantColorHex, accentColorHex, releaseYear, lengthValue (dk/sayfa/saat/bölüm/parça), genres (JSON), overview, metadataJson, status, progressValue, userRating (0.5 adım), userNote, isPinned, addedAt, startedAt, completedAt, **updatedAt**, **deletedAt** (tombstone).
* **`collections`**: id, name, iconEmoji, themeColorHex, sortOrder, smartRuleJson, updatedAt, deletedAt. *(Faz C: `remoteShelfId` — paylaşılan rafsa buluttaki karşılığı.)*
* **`collection_items`**: collectionId, mediaItemId, position, addedAt, updatedAt, deletedAt.
* **`media_items_fts`**: FTS4 (`unicode61` tokenizer) — title, subtitle, overview, genres.

### 8.2 Bulut (Firestore — yalnızca paylaşılan raflar, Faz C)
```
shelves/{shelfId}
  name, emoji, ownerUid, memberUids[] (en çok 10), memberNames{uid: ad}, updatedAt, joinToken
  items/{itemId}             # eser bilgisinin anlık görüntüsü (externalId, title, posterUrl, mediaType, lengthValue...)
    addedBy, addedAt, votes{uid: true=varım | false=bana göre değil}, completedBy{uid: completedAt}
  activity/{eventId}         # "Ayşe Dune'u ekledi"
invites/{token}              # tahmin edilemez token → shelfId, createdBy, expiresAt (süreli)
users/{uid}
  displayName, plus          # plus yalnızca sunucu tarafından yazılır
# Sonra: shelves/{id}/plans/{planId}, users/{uid}.fcmTokens[]
```
* **Kimlik:** Firebase Auth. Kişisel raf için giriş **gerekmez**. Paylaşımı ilk kez kullanınca **anonim hesap** oluşturulur ve yalnızca bir görünen ad istenir. Faz D'de bu hesap Google / Sign in with Apple ile **bağlanır** (veriler korunur, cihaz değişince kaybolmaz).
* **Güvenlik kuralları:** Raf ve alt koleksiyonlarını yalnızca `memberUids` okur/yazar; katılım geçerli bir davet token'ı ile.
* **Kötüye kullanım:** Firebase App Check (Play Integrity / App Attest) + bütçe uyarıları (Firestore'da sert harcama tavanı yoktur).
* **Bildirimler:** FCM (iOS'ta APNs anahtarı ile). Planlar ve "yeni eser eklendi" için.
* **Web:** Firebase Hosting'te hafif bir sayfa (`/j/<kod>`) — davet kodunu gösterir, "Ourshelf'te aç" düğmesi uygulamayı `ourshelf://j/<kod>` ile açar, kod kopyalanabilir. Mağaza bağlantıları yayından sonra eklenir; Faz E'de raf vitrini.
* **Hesap silme:** Ayarlar → "Paylaşım verimi sil": kullanıcının kurduğu raflar içerikleriyle silinir, üye olduğu raflardan çıkarılır, profil ve Auth hesabı silinir (App Store 5.1.1(v) / Play hesap silme şartı).

### 8.3 Tahmini Bulut Maliyeti
Varsayım: aktif çift/grup başına günde ~240 okuma, ~10 yazma. Ücretsiz kota: 50k okuma + 20k yazma/gün, 1 GiB. Ücretli: ~0,03 $/100k okuma, ~0,09 $/100k yazma.

| Günlük aktif grup | Aylık |
|---|---|
| ≤ ~200 | 0 $ |
| 1.000 | ~2 $ |
| 10.000 | ~25 $ |
| 100.000 | ~250 $ |

Auth (≤50k MAU) ve Hosting ücretsiz katmanda. Ek sabit giderler: Apple Developer 99 $/yıl, Google Play 25 $ (tek sefer).

---

## 9. Ekranlar

1. **Lounge:** "Şu An Tükettiklerim" (cover-flow), "Sıradakiler", **"Bizim Raflar"** (Faz C), kişisel raflar (raf tahtası görünümü), "Son Bitirdiklerim".
2. **Omni-Search:** Tek arama, tür filtreleri, önce kütüphane (FTS) sonra çevrimiçi; önizleme kartından durum seçerek ekleme; ISBN barkod (Faz B).
3. **Detay:** Ambiyans + tactile poster, durum, ilerleme, puan, anı notu, raflar, FIN. mührü.
4. **Raf ekranı:** Sıralama, çıkarma, düzenleme. Paylaşılan rafta: üyeler, oylar, aktivite, ortak çark, planlar, davet.
5. **Logbook & paylaşım kartı** (Faz B).
6. **Onboarding:** (Faz C sonrası) 1) "Bizim raf"a davet, 2) her şey tek rafta, 3) eğim, 4) FIN. mührü.
7. **Ayarlar:** Haptik, hareket efektleri, atıflar; hesap ve "verimi sil" (Faz C).
8. **Share Sheet hedefi:** IMDb/TMDB linki, ISBN (Faz B).

---

## 10. Gelir Modeli

**İlke:** Cihazda çalışan her şey **ücretsiz ve sınırsız**. Yalnızca bizim sunucumuzu kullanan **paylaşım özellikleri** çok ucuz bir abonelikle gelir. Ücretsiz kullanıcının bize maliyeti ~0; sunucu maliyeti yalnızca paylaşımı kullananlarda oluşur ve abonelik bunu fazlasıyla karşılar.

| Ücretsiz (herkes, sınırsız) | Ourshelf+ (abonelik) |
|---|---|
| Kişisel raflar, tüm medya türleri, arama, barkod, paylaşım menüsünden ekleme | **Paylaşılan raf kurmak** (sınırsız) |
| Karar çarkı + tüm filtreleri | Davet, "ben de varım" oyları, aktivite akışı |
| Günlük + paylaşım kartı (küçük "Ourshelf" imzası herkeste — marka, kilit değil) | Ortak karar çarkı, planlar + bildirimler |
| Akıllı listeler, widget'lar, temalar, alternatif ikonlar | Eşleşme modu, raf vitrini (herkese açık bağlantı) |
| **Kendi Google Drive / iCloud hesabına yedek** (bize maliyeti yok) | Cihazlar arası senkronizasyon (bizim sunucumuz üzerinden) |

* **Davet edilen herkes ücretsiz katılır** ve paylaşılan rafı tam kullanır; bir abonelik bütün grubu kapsar (çiftlerde yalnızca biri öder).
* **Fiyat:** Aylık **0,99 $** · Yıllık **7,99 $**. Bölgesel fiyatlandırma (TR vb.) mağaza üzerinden. Sunucu maliyeti sürekli olduğu için ömür boyu paket yok. Reklam yok.
* **Erken erişim (ilk sürüm):** Abonelik henüz satılmıyor; paylaşılan raf kurmak **herkese ücretsiz** (kurallarda `earlyAccess()` = true). Sebep: TMDB'nin ücretsiz lisansı ticari kullanımı kapsamıyor; ticari anlaşma netleşmeden para alınmayacak. Abonelik açıldığında erken erişimde kurulan raflar çalışmaya devam eder, yalnızca **yeni** raf kurmak abonelik ister.
* **Zorlama sunucuda:** Abonelik durumu RevenueCat → (resmi Firebase eklentisi) → Firestore `users/{uid}.plus`. Güvenlik kuralları paylaşılan raf **oluşturmayı** yalnızca `plus == true` kullanıcılara izin verir; istemci bu alanı yazamaz. Böylece değiştirilmiş bir uygulama da kilidi aşamaz.

## 11. Yol Haritası

* **Faz 1 — Temel (Android):** ✅ Tamamlandı.
* **Faz 2 — "WOW" UI (Android):** ✅ Tamamlandı, Xiaomi 15 Ultra'da doğrulandı.
* **Faz A — Multiplatform + Yeni Marka:**
  * Proje yapısı: `composeApp` (commonMain / androidMain / iosMain) + `iosApp` (XcodeGen).
  * Hilt → Koin, Retrofit → Ktor, Room → Room KMP, `java.time` → kotlinx-datetime, Palette/sensör/haptik/shader → `expect/actual`.
  * Testler `commonTest`'e taşınır; Android'de özellik kaybı olmadığı cihazda doğrulanır.
  * Yeniden markalama: ad, paket adı (`com.ourshelf.app`), FIN. mührü, metinler, ikon.
  * git + GitHub deposu; GitHub Actions: Android build/test + iOS build + simülatör ekran görüntüsü.
* **Faz B — Araçlar:** ✅ *Tamamlandı (2026-11-19), Android'de cihazda doğrulandı*
  * Karar çarkı (3B karusel, haptik, "Kısa olsun" + tür filtreleri), Logbook (ay/yıl/tüm zamanlar) + 9:16 paylaşım kartı,
    ISBN barkod okuyucu (Android: CameraX + ML Kit, iOS: AVFoundation), Android paylaşım hedefi (IMDb/TMDB/ISBN/serbest metin).
  * Arama kalitesi: IGDB popülerlik sıralaması, ana hikâye süresi, OpenLibrary tekrar birleştirme, tür normalleştirme.
  * *Ertelendi:* iOS Share Extension (ayrı Swift hedefi gerektirir) — Faz C/D'de.
* **Faz C — "Bizim Raf":** ✅ *Kod tamam (2026-12-14); otomatik testler geçiyor, iki gerçek telefonla deneme bekliyor*
  * Firebase (anonim Auth, Firestore) REST ile — yapılandırma `local.properties`'ten koda üretilir (google-services.json / plist gerekmez).
  * Firestore veri modeli + **güvenlik kuralları** (üyelik, davet, erken erişim / `plus` zorlaması) + Firebase Emulator ile kural testleri ve uçtan uca istemci testi (CI'da).
  * Paylaşılan raf oluşturma, davet bağlantısı, katılma, birlikte ekleme/çıkarma, oylar, aktivite akışı, **eşleşme modu**, ortak karar çarkı, birlikte bitti, "paylaşım verimi sil", davet sayfası (Hosting).
* **Faz D — Yayın (Android + iOS birlikte):**
  * *Mağaza şartları:* imzalı sürüm (Android keystore / iOS sertifika), uygulama ikonu, gizlilik politikası (KVKK/GDPR), Data Safety / App Privacy formları, mağaza görselleri, R8, Baseline Profiles.
  * *Test kanalları:* Play kapalı test (yeni kişisel hesaplarda 12 test kullanıcısı / 14 gün şartı) ve TestFlight (CI'dan otomatik yükleme) — ikisi paralel yürür.
  * *İlk sürümden sonra:* RevenueCat + paywall + sunucu tarafı abonelik (TMDB ticari şartları netleşince), Google / Apple hesap bağlama, planlar + bildirimler (FCM), App Check, iOS Share Extension.
* **Faz E — Büyüme:** Raf vitrini + kopyalama, ortak özet, widget'lar (Glance + WidgetKit), Drive/iCloud yedeği, akıllı listeler, temalar (yerel olanlar ücretsiz).

---

## 12. Revizyon Notları

**Revizyon 5 (2026-12-14)**
1. Yayın stratejisi: iOS, Android'in **yanına** alındı; iki mağaza birlikte hedefleniyor (Play kapalı test + TestFlight paralel).
2. **Eşleşme modu** Faz E'den ilk sürüme çekildi (rakiplerin ana özelliği; bizde tüm medya türleriyle ve rafa bağlı). Planlar + bildirimler ilk güncellemeye kaydı.
3. İlk sürümde paylaşım **erken erişim olarak ücretsiz**; abonelik TMDB ticari lisansı netleşince açılır (Bölüm 10).
4. Bulut katmanı: GitLive SDK denendi, bırakıldı → **Firebase REST + Ktor** (tek kod, iOS'ta CocoaPods/SPM bağımlılığı yok). Bedeli: anlık dinleme yerine yoklama.
5. Oy modeli: `votes{uid: true|false}` — "bana göre değil" de kaydedilir ki eşleşme modunda aynı eser tekrar sorulmasın.
6. Hesap silme ("Paylaşım verimi sil") ilk sürüme alındı (mağaza şartı).

**Revizyon 4 (2026-11-19)**
1. Gelir modeli: tüm yerel özellikler ücretsiz ve sınırsız; abonelik yalnızca sunucu kullanan paylaşım özellikleri için (0,99 $/ay, 7,99 $/yıl). Kurmak ücretli, katılmak ücretsiz. Drive/iCloud yedeği ücretsiz.
2. Abonelik sunucu tarafında zorlanır (RevenueCat → Firestore, güvenlik kuralları).
3. Kimlik: anonim hesap + görünen ad ile başlar; Google/Apple bağlama Faz D'de.

**Revizyon 3 (2026-11-18)**
1. Ad: Unwind → **Ourshelf**; slogan ve mağaza metinleri eklendi. "Unwind" Play Store'da kalabalıktı (meditasyon uygulamaları).
2. Konsept: üç katmanlı raf (kişisel / paylaşılan / vitrin). Çiftlerle sınırlı değil; çiftler ana hedef kitle.
3. Mimari: Native Android → **Kotlin Multiplatform + Compose Multiplatform**; iOS bulutta derlenir (Mac yok).
4. "Sıfır sunucu" ilkesi esnetildi: kişisel veri cihazda kalır, **yalnızca paylaşılan raflar** Firestore'da. Maliyet tablosu eklendi.
5. Mühür: UNWOUND → **FIN.**
6. Gelir modeli: 1 paylaşılan raf ücretsiz, davetliler ücretsiz.
7. Fazlar A–E olarak yeniden düzenlendi; eski Faz 3 → Faz B, eski Faz 4 → Faz D/E.

**Revizyon 2 (2026-11-18)** — Teknoloji kesinleşti (Kotlin/Compose); TMDB/IGDB lisans notları; `collection_items` ara tablosu, `updatedAt`/`deletedAt`; yedekleme ile senkronizasyon ayrıldı; Share Sheet kapsamı daraltıldı; erişilebilirlik kuralları.

**Revizyon 1** — İlk taslak.
