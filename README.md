# Mühendis Defteri

Mühendis Defteri, mühendislik ve teknik çalışma süreçleri için **Kotlin** ve **Jetpack Compose** ile geliştirilmiş çok modüllü bir Android uygulamasıdır. Not tutma, güvenli gizli notlar, hatırlatıcılı görev yönetimi, PDF belge tarama, haftalık ders/rutin planlama, Pomodoro/derin çalışma sayacı ile sayısal tasarım ve elektronik hesaplama araçlarını tek bir uygulamada bir araya getirir.

## Öne Çıkan Özellikler

* **Notlar & Gizli Notlar:** Biçimlendirmeli not oluşturma ve PIN/desen kilidiyle korunan gizli not alanı.
* **Görevler & Hatırlatıcılar:** Zamanlanmış görev takibi, bildirim hatırlatıcıları ve bildirim üzerinden hızlı aksiyon desteği.
* **PDF Tarayıcı:** Belgeleri tarama ve düzenli şekilde saklama/paylaşma akışı.
* **Haftalık Odak, Ders/Rutin Programı & Pomodoro Sayacı:**
  * **Haftalık Ders & Rutin Programı:** Haftanın günlerine (Pzt–Cmt vb.) göre ders ve rutin blokları ekleyerek günlük programı yönetme.
  * **Derin Çalışma & Pomodoro Sayacı:** Hazır süre şablonları (`25 dk`, `45 dk`, `50 dk`, `5 dk Mola`), özel dakika/saniye girişi (`Ayarla`), `-1 dk` / `+1 dk` hızlı süre ayarlama ile `Başlat` ve `Sıfırla` kontrolleri.
* **Sayısal Tasarım & Dönüşüm Araçları:**
  * **Taban & Adım:** İkilik (Binary), sekizlik (Octal), onluk (Decimal) ve onaltılık (Hexadecimal) sayı tabanları arasında dönüşüm ve adım adım çözüm gösterimi.
  * **İşaretli & Bit:** İşaretli sayı gösterimleri (Sign-Magnitude, 1'e ve 2'ye tümleyen) ile bit düzeyinde (bitwise) işlemler.
  * **IEEE 754 Float:** Ondalıklı sayıların IEEE 754 kayan nokta standardına göre işaret, üs ve mantis bitlerinin analizi.
  * **RGB565 Renk:** Gömülü sistem ve TFT/LCD ekran uygulamaları için 16-bit RGB565 renk kodu dönüşümü ve hesaplaması.
  * **Boolean & K-Map:**
    * 2, 3 ve 4 değişkenli mantık ifadelerinin büyük/küçük harf duyarsız çözümlenmesi.
    * Doğruluk tablosu (Truth Table), **Minterm (SOP)** ve **Maxterm (POS)** seçimi ve sadeleştirilmiş ifadelerin üretilmesi.
    * Karnaugh Haritası (K-Map) görselleştirmesi ve grup gösterimi.
* **Elektronik & Gömülü Sistem Hesaplayıcıları:**
  * **UART / I2C / SPI:** Saat frekansı ve hedef baud/frekans değerlerine göre zamanlama ve hata oranı hesabı.
  * **Direnç & SMD:** 4, 5 ve 6 bantlı renk kodu çözücü ile SMD direnç kodu okuyucu.
  * **ADC & Gerilim Bölücü:** Bit çözünürlüğü, referans gerilimi, adım (LSB) gerilimi ve E24 serisi gerilim bölücü hesabı.
  * **PWM:** Frekans, duty cycle ve lojik yüksek gerilime göre periyot, yüksek/düşük süre ve ortalama gerilim hesabı.

## Kullanılan Teknolojiler

* **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3
* **Platform & Derleme:** Android, Gradle (`build.gradle.kts`, Version Catalog `libs.versions.toml`)
* **Sistem & Bileşenler:** Alarm/bildirim alıcıları ve güvenli dosya paylaşımı için `FileProvider`

## Kurulum ve Çalıştırma

1. Depoyu bilgisayarına klonla veya indir:
   ```bash
   git clone [https://github.com/KULLANICI_ADIN/MuhendisDefteri.git](https://github.com/KULLANICI_ADIN/MuhendisDefteri.git)
