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

## Güvenlik

Kodların tamamı bu depoda açık. Releases sayfasındaki APK'yı kimse elle yüklemiyor: GitHub Actions her gönderimde bu depodaki kaynaktan otomatik olarak derliyor. Derlemenin nasıl yapıldığı da açık: [`.github/workflows/apk.yml`](.github/workflows/apk.yml).

Bu sayede APK'nın içinde, abuzer1495 hesabı tarafından eklenmiş ve burada görünmeyen bir kod olmadığını kendin kontrol edebilirsin:

1. **Hangi koddan derlendi:** Her release notunda APK'yı derleyen Actions çalışmasının bağlantısı ve commit numarası var. O commit'teki kod, APK'nın kaynağıdır.
2. **Yapı kanıtı (attestation):** Actions her APK için GitHub tarafından imzalanan bir yapı kanıtı oluşturur. APK'yı indirdikten sonra [GitHub CLI](https://cli.github.com/) ile kontrol edebilirsin:

   ```
   gh attestation verify BurgerYardimci_2.2.X-debug.apk --repo abuzer1495/burger-yardimci
   ```

   Doğrulama başarılıysa dosya, bu deponun iş akışında ve yazan commit'ten derlenmiştir. Dosyada tek bir bayt değişse doğrulama başarısız olur.

Bunun sınırları da var: depo sahibi ileride kodu ya da iş akışını değiştirebilir, ama her değişiklik commit geçmişinde herkese açık görünür. Derleme sırasında Gradle ve Android derleme araçları gibi yaygın paketler de indirilir; onlara ve GitHub'a güvenmek gerekir.

### Kodları bir yapay zekaya inceletmek için

Aşağıdaki metni kopyalayıp bir yapay zeka sohbetine yapıştır:

```
Şu açık kaynaklı Android uygulamasının GitHub deposunu güvenlik açısından incele:
https://github.com/abuzer1495/burger-yardimci

Lütfen şunları tek tek kontrol et:
1. .github/workflows/apk.yml dosyasını oku. Releases sayfasındaki APK yalnızca bu depodaki kaynak koddan mı derleniyor? İş akışı dışarıdan hazır bir APK, ek kod ya da şüpheli bir betik indiriyor mu?
2. app/src/main/AndroidManifest.xml dosyasındaki izinleri listele. Her izin ne için kullanılıyor ve gerçekten gerekli mi?
3. Uygulama internete ya da herhangi bir sunucuya bağlanabiliyor mu? INTERNET izni, ağ kütüphaneleri, kodda geçen adresler var mı?
4. Uygulama ekran görüntülerini, kişisel verileri ya da başka bilgileri topluyor, saklıyor ya da bir yere gönderiyor mu? Telefonda yerel olarak kaydettiği şeyleri ayrıca belirt.
5. Erişilebilirlik servisi (BoardService.java) tam olarak ne yapıyor? Ekranda dokunma ya da tıklama yapıyor mu, başka uygulamalardan hangi bilgileri okuyor?
6. Gizlenmiş, anlaşılması zorlaştırılmış, amacı dışında iş yapan ya da şüpheli görünen kod var mı?
7. Son release'deki APK'nın hangi commit'ten derlendiğini nasıl görebilirim ve yapı kanıtını (attestation) nasıl doğrularım?

Sonunda teknik bilgisi olmayan biri için sade Türkçe bir özet yaz: uygulama güvenli görünüyor mu, riskler neler ve emin olamadığın noktalar neler. Emin olmadığın bir şeyi kesin bilgi gibi yazma.
```
