# Burger Yardımcı

McDonald's uygulamasındaki **Burger Match** oyununda, hangi taşı hangi yöne kaydırman gerektiğini oyunun üstünde okla gösteren bir Android yardımcısı.

## Neden yapıldı

Burger Match'te dondurma, patates, içecek ve burger taşları küçük ve birbirine yakın renklerde. Gözleri iyi görmeyen ya da oyun sırasında şekilleri ayırt etmekte zorlanan biri için aynı taşları hızlıca seçmek ve eşleşmeyi fark etmek zor olabiliyor. Süre de işlediği için bu daha da zorlaşıyor.

Burger Yardımcı bu kişilere yardım olsun diye yapıldı. Tahtayı senin yerine okur ve yapılabilecek en iyi hamleyi kalın, renkli bir okla gösterir. Böylece taşları tek tek incelemen gerekmez; sadece oku takip edersin. Uygulama oyuna dokunmaz, hamleyi yapmaz: kaydırmayı her zaman sen yaparsın.

## Ne yapar

- Oyun ekranını okur, 5x7 tahtadaki taşları tanır.
- En iyi hamleyi **yeşil okla**, ikinci seçeneği **mavi okla** gösterir. Oktaki taşı ok yönünde kaydırman yeterli.
- Hamle seçerken:
  1. Önce 4'lü (yatay ya da dikey 4 aynı taş) ve 2x2 kare yapan hamleler gelir. Oyunda bunlar süreye 5 saniye ekler.
  2. 4'lü yoksa, zincirleme düşüşler dahil en çok taş patlatan 3'lü seçilir.
  3. 5'li ve daha büyük eşleşmeler hiç önerilmez; tahta temizlenme animasyonu zaman kaybettirir.
- Taşlar hareket ederken ok gizlenir, tahta durunca yeni ok çıkar.
- Oyun uzun süre görülmezse bildirim gönderir, dokunulmazsa kendi kapanır (süreler ayarlanabilir).

## Kurulum

1. [Releases](../../releases/latest) sayfasından en son APK'yı telefona indir. `main`'e her gönderimde yeni bir sürüm otomatik çıkar. APK imzasız bir deneme sürümü olduğu için yenisini kurmadan önce eski Burger Yardımcı'yı kaldırman gerekir.
2. APK'yı aç. "Bilinmeyen uygulamaları yükle" iznini ver. Play Protect uyarırsa "Diğer ayrıntılar > Yine de yükle".
3. Uygulamayı aç, **Erişilebilirlik ayarlarını aç**'a bas ve Yüklü uygulamalar altında **Burger Yardımcı 2**'yi aç.
   İzin gri görünürse: Ayarlar > Uygulamalar > Burger Yardımcı 2 > ⋮ > **Kısıtlı ayarlara izin ver**.
4. İlk açılışta bildirim iznini ver.
5. McDonald's'ta Burger Match'i aç. Oklar kendiliğinden çıkar.

Kapatmak için uygulamadaki kırmızı **KAPAT** düğmesine bas. Tekrar açmak için ikona dokunman yeterli.

## İzinler ve gizlilik

- **Erişilebilirlik servisi:** yalnızca ekranın görüntüsünü alıp tahtayı okumak ve okları çizmek için. Sadece McDonald's uygulaması öndeyken çalışır.
- **Bildirim:** oyun uzun süre görülmezse haber vermek için.
- Uygulamanın **internet izni yoktur**; hiçbir görüntü ya da veri telefonun dışına çıkmaz.

## Nasıl çalışır

| Dosya | Görevi |
|---|---|
| `Recognizer.java` | Sarı taş karelerinden ızgarayı bulur, her taşı renk oranlarına göre tanır. Ölçüler taş boyutuna göre alındığı için her ekran çözünürlüğünde çalışır. |
| `Solver.java` | 58 olası yer değiştirmeyi dener, eşleşmeleri ve zincirleme düşüşleri hesaplar, kurallara göre sıralar. |
| `BoardService.java` | Erişilebilirlik servisi: ekranı okur, sonucu çizer, boşta kalma süresini izler. |
| `OverlayView.java` | Okları ve çerçeveleri oyunun üstüne çizer, dokunmaları oyuna geçirir. |
| `MainActivity.java` | Ayarlar, KAPAT düğmesi ve durum ekranı. |

## Derleme

Her `main` gönderiminde GitHub Actions testleri çalıştırır ve APK'yı derler. Elle derlemek için JDK 17, Android SDK ve Gradle 8.11 ile:

```
gradle assembleDebug
```

İmzalı sürüm için imza anahtarı depoda tutulmaz. Actions şu gizli ayarları (Settings > Secrets and variables > Actions) kullanır: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Bunlar yoksa deneme (debug) APK'sı üretilir; o APK önceki sürümün üstüne kurulamaz, önce eskisini kaldırmak gerekir.

## Not

Oyunun ödül ve katılım koşullarını McDonald's belirler; bu yardımcıyı kullanırken o koşulları göz önünde bulundur.
