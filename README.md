# JOY Controller

Windows için Xbox ve PlayStation oyun kollarını klavye tuşlarına eşleyen, oyun kütüphanesini mağaza ve yayıncıya göre düzenleyen masaüstü uygulaması.

## Özellikler

- Xbox ve PlayStation oyun kollarını algılama
- Her kol profili için tuşları, iki analoğu, ölü bölgeyi ve hassasiyeti ayrı ayrı ayarlama
- Sistem, açık veya koyu tema seçimi
- Steam ve Epic Games'teki kurulu oyunları tarama; PlayStation ve Xbox oyunlarını yayıncı/ad bilgisine göre sınıflandırma
- İsteğe bağlı çevrimiçi mağaza metadata sorgusu
- RetroArch, Dolphin, PCSX2, RPCS3, Cemu ve Yuzu/Lemonade emülatörlerini algılama
- Birden fazla kontrol profili arasında geçiş ve profil başına kayıt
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
| Sağ analog | I / J / K / L |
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

Profiller ve görünüm tercihleri `%APPDATA%\JOY Controller` konumunda saklanır. Çevrimiçi metadata sorgusu Ayarlar'dan açılıp kapatılabilir; açıldığında kurulu oyun adları ve Steam kimlikleri yayıncı eşleştirmesi için mağaza servisine gönderilir. Hesap bilgisi kullanılmaz.

## Bilinen sınırlamalar

- Uygulama klavye tuşları gönderir; sanal Xbox/PlayStation kolu oluşturmaz. Bu nedenle yalnızca klavye girişini kabul eden oyunlarda işe yarar.
- Oyun yayıncısı yerel olarak belirlenemezse çevrimiçi sorgu kapalı olduğunda oyun "Diğer" olarak kalabilir.
- Emülatör ekranı ROM dosyalarını taramaz; yalnızca çalışan emülatör süreçlerini algılar. Oyunları başlatmaz ve launcher ayarlarını değiştirmez.

## Katkıda bulunma

Hata bildirimleri ve geliştirme önerileri için GitHub Issues kullanabilirsiniz. Değişiklik göndermeden önce testleri çalıştırın.

## Lisans

Copyright (C) 2026 iyibilagaheren-lab.

Bu proje [GNU Genel Kamu Lisansı v3.0](https://www.gnu.org/licenses/gpl-3.0.html) ile lisanslanmıştır. Lisansın tam metni depo içindeki [LICENSE](LICENSE) dosyasındadır.
