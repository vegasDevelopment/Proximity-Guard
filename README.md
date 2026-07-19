# Proximity Guard

Ekrana çok yaklaştığınızda tüm uygulamaların üzerinde uyarı gösteren, ne kadar
uzaklaşmanız gerektiğini söyleyen ve siz yeterince uzaklaşana kadar uyarmaya
devam eden bir Android uygulaması.

## Nasıl çalışır
- Ön kamera + ML Kit Face Detection ile yüzünüzün görüntüdeki genişliği ölçülür.
- Bu genişlikten basit bir kamera formülüyle (pinhole model) santimetre
  cinsinden yaklaşık mesafe hesaplanır.
- Mesafe belirlediğiniz eşiğin altına düşerse, `SYSTEM_ALERT_WINDOW` izniyle
  açılan bir overlay penceresi **hangi uygulamada olursanız olun** ekranın
  üstünde "X metre uzaklaşın" uyarısını gösterir.
- Servis bir Foreground Service olarak çalıştığı için uygulamayı kapatsanız
  bile arka planda çalışmaya devam eder; siz yeterince uzaklaşana kadar
  uyarı kaybolmaz.

## Kalibrasyon (ÖNEMLİ)
Mesafe tahmini `FaceDistanceAnalyzer.kt` içindeki `FOCAL_LENGTH_PX` sabitine
bağlıdır ve telefondan telefona değişir. Varsayılan değer kaba bir tahmindir.
Doğru sonuç için:

1. Telefonu bilinen bir mesafede (ör. tam 30 cm) yüzünüzden tutun.
2. `Log.d` ile `face.boundingBox.width()` değerini yazdırıp logcat'ten okuyun
   (kod içinde bir log satırı ekleyebilirsiniz).
3. `FOCAL_LENGTH_PX = (14 * 30) / ölçülenPiksel` formülüyle yeni sabiti
   hesaplayıp `FaceDistanceAnalyzer.kt` içinde güncelleyin.

## Gerekli izinler (uygulama içinden verilir)
- Kamera
- "Diğer uygulamaların üzerinde göster" (Ekranın üstüne çizim yapma izni)
- Bildirim (Android 13+ için foreground service bildirimi)

## GitHub Actions ile APK derleme
`.github/workflows/build.yml` her `main` dalına push'ta veya elle
tetiklendiğinde (`workflow_dispatch`) debug APK üretir ve Actions
sekmesindeki "Artifacts" bölümüne `proximity-guard-debug-apk` adıyla yükler.

Depoyu GitHub'a yükleyip Actions sekmesinden "Build APK" workflow'unu
çalıştırmanız yeterli.

## Sınırlamalar / notlar
- Bu, kamera tabanlı bir yaklaşım olduğu için pil tüketimi vardır; sürekli
  arka planda kamera kullanımı bazı cihazlarda kısıtlanabilir.
- Android 10+ sürümlerinde arka planda kamera kullanımı ve overlay
  gösterimi için kullanıcının izinleri elle onaylaması gerekir (uygulama
  içindeki 1. ve 2. adım butonları bunun içindir).
- Mesafe hesaplaması yaklaşık bir tahmindir, kalibrasyon olmadan hassas
  değildir.
