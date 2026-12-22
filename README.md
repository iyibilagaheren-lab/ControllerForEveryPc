# JOY Controller

Windows için XInput oyun kollarını klavye tuşlarına eşleyen, Steam ve Epic Games gibi oyun platformlarının açık olup olmadığını gösteren masaüstü uygulaması.

> **Durum:** Erken geliştirme aşamasında bir prototiptir. Aşağıdaki destek ve sınırlamaları inceleyerek kullanın.

## Özellikler

- XInput uyumlu oyun kollarını algılama
- Oyun kolu tuşlarını ve sol analog çubuğu klavye girdilerine eşleme
- Steam ve Epic Games launcher'larını ayrı ayrı algılama
- RetroArch, Dolphin, PCSX2, RPCS3, Cemu ve Yuzu/Lemonade emülatörlerini algılama
- Birden fazla kontrol profili arasında geçiş
- Maven ile paketlenen Java uygulaması

## Ekran görüntüsü

Uygulamayı çalıştırdıktan sonra ekran görüntüsünü bu bölüme ekleyebilirsiniz.

## Hızlı başlangıç

### Hazır Windows paketi

GitHub deposundaki **Releases** bölümünden `JOYController-windows.zip` dosyasını indirin ve çıkartın. Java kurmadan çalıştırmak için çıkartılan klasördeki `JOYController\JOYController.exe` dosyasını açın.

### Java kaynak koddan çalıştırma

Java 25 ve Maven gerekir. Kontrolcü algılama ve klavye girdisi Windows'a özeldir.

```powershell
git clone <depo-adresi>
cd <proje-klasoru>
mvn javafx:run
```

Testleri çalıştırmak için:

```powershell
mvn test
```

Uygulama açıkken oyun veya emülatör penceresini öne getirin. Varsayılan eşleme:

| Oyun kolu | Klavye |
| --- | --- |
| Sol analog | W / A / S / D |
| A / B / X / Y | Z / X / A / S |
| LB / RB | Q / E |
| D-pad | Ok tuşları |
| Start / Back | Enter / Escape |

## Windows uygulama paketi oluşturma

```powershell
.\build-windows.ps1
```

JavaFX ve Java runtime içeren Windows uygulaması `target/JOYController` altında, dağıtım ZIP'i `target/JOYController-windows.zip` konumunda oluşturulur. Uygulamayı kaynak koddan çalıştırmak için `mvn javafx:run` kullanın.

## GitHub Release yayınlama

`v1.0.1` gibi bir sürüm etiketi gönderildiğinde GitHub Actions testleri çalıştırır, Windows uygulama paketini oluşturur ve GitHub Release'e ekler:

```powershell
git tag v1.0.1
git push origin v1.0.1
```

İş akışı `.github/workflows/release.yml` içindedir.

## Testler

```powershell
mvn test
```

## Ayarlar ve gizlilik

Profiller `%APPDATA%\JOY Controller\profiles.json` konumunda saklanır. Uygulama launcher ve emülatörlerin çalışan süreç adlarını kontrol eder; oyunları başlatmaz ve ağ üzerinden veri göndermez.

## Bilinen sınırlamalar

- Yalnızca Windows ve XInput uyumlu kollar hedeflenmiştir; DirectInput desteği yoktur.
- Uygulama sanal Xbox/PlayStation kolu oluşturmaz; oyunlara klavye tuşu gönderir. Bu nedenle yalnızca klavye girişini kabul eden oyunlarda işe yarar.
- Steam ve Epic Games entegrasyonu, launcher'ın çalışıp çalışmadığını gösterir; oyun kütüphanesini taramaz, oyun başlatmaz ve launcher ayarlarını değiştirmez.
- Otomatik emülatör algılama, oyun başına profil seçimi ve tuş düzenleme arayüzü henüz prototip kapsamı dışındadır.

## Katkıda bulunma

Hata bildirimleri ve geliştirme önerileri için GitHub Issues kullanabilirsiniz. Değişiklik göndermeden önce testleri çalıştırın.

## Lisans

Copyright (C) 2026 iyibilagaheren-lab.

Bu proje [GNU Genel Kamu Lisansı v3.0](https://www.gnu.org/licenses/gpl-3.0.html) ile lisanslanmıştır. Lisansın tam metni depo içindeki [LICENSE](LICENSE) dosyasındadır.
