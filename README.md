# JOY Controller

[Türkçe](#türkçe) | [English](#english)

## Türkçe

JOY Controller, Windows'ta Xbox ve PlayStation oyun kollarını klavye tuşlarına eşleyen; kurulu oyunları mağaza ve yayıncı bilgilerine göre düzenleyen bir masaüstü uygulamasıdır.

### Özellikler

- Xbox ve PlayStation kolları için ayrı tuş eşleme profilleri
- Sol ve sağ analog için ayrı yön tuşları, ölü bölge ve hassasiyet ayarları
- Sistem, açık ve koyu tema seçenekleri
- Steam ve Epic Games'te kurulu oyunları tarama; PlayStation ve Xbox yayıncılarını sınıflandırma
- Yaygın yerel oyun klasörlerini tarama; bulunmayan oyunları `.exe` dosyası veya klasör seçerek ekleme
- İsteğe bağlı çevrimiçi mağaza metadata sorgusu
- Çalışan RetroArch, Dolphin, PCSX2, RPCS3, Cemu ve Yuzu/Lemonade süreçlerini algılama
- Birden fazla kontrol profili ve profil başına ayar kaydı

### Gereksinimler

- Windows 10 veya üzeri
- Kaynaktan derlemek için Java 25 JDK ve Maven 3.9+
- Kontrolcü algılama ve klavye girdisi Windows'a özeldir

### Hazır Windows sürümünü kullanma

GitHub deposundaki **Releases** bölümünden `JOYController-windows.zip` dosyasını indirip çıkarın. Java kurmadan çalıştırmak için `JOYController\JOYController.exe` dosyasını açın.

### Kaynaktan çalıştırma ve test

```powershell
mvn javafx:run
mvn clean verify
```

### Windows paketi oluşturma

JavaFX ve Java runtime içeren paket ile ZIP arşivi `target` klasöründe oluşturulur:

Windows runtime'ı, mağaza metadata sorguları için gereken `java.net.http` modülünü de içerir.

```powershell
.\build-windows.ps1
```

### Varsayılan eşlemeler

| Kol | Klavye |
| --- | --- |
| Sol analog | W / A / S / D |
| Sağ analog | I / J / K / L |
| A / B / X / Y | Z / X / A / S |
| LB / RB | Q / E |
| D-pad | Ok tuşları |
| Start / Back | Enter / Escape |

PlayStation ayar ekranında yüz tuşları Cross, Circle, Square ve Triangle olarak gösterilir.

### Ayarlar ve gizlilik

Profiller ve tercihler `%APPDATA%\JOY Controller` altında saklanır. Çevrimiçi metadata sorgusu Ayarlar'dan kapatılabilir. Açık olduğunda Steam oyunlarının kimlikleri, Epic oyunlarının adları yayıncı eşleştirmesi için Steam mağaza servisine gönderilebilir; hesap bilgileri gönderilmez.
Yerel tarama yalnızca bilinen oyun klasörlerini ve sizin seçtiğiniz klasörleri inceler; tüm disk taranmaz. Eklediğiniz `.exe` ve klasör yolları ayarlarda yerel olarak saklanır ve çevrimiçi gönderilmez. Uygulama oyunun korsan/crack olup olmadığını belirlemez.

### Sınırlamalar

- Uygulama sanal oyun kolu oluşturmaz; etkin pencereye klavye tuşu gönderir. Oyun klavye girişini desteklemelidir.
- Yerel olarak tanınmayan yayıncılar, çevrimiçi sorgu kapalıysa **Diğer** olarak görünür.
- Emülatör ekranı ROM dosyalarını aramaz; yalnızca çalışan emülatör süreçlerini algılar.
- Uygulama oyunları başlatmaz veya mağaza ayarlarını değiştirmez.

### Sürüm ve lisans

Güncel sürüm: **1.2.0**. Sürüm etiketleri GitHub Actions ile Windows paketini oluşturup GitHub Release'e yükler.

Bu proje [GNU Genel Kamu Lisansı v3.0](https://www.gnu.org/licenses/gpl-3.0.html) ile lisanslanmıştır. Tam metin için [LICENSE](LICENSE) dosyasına bakın.

## English

JOY Controller is a Windows desktop application that maps Xbox and PlayStation controllers to keyboard keys and organizes installed games by store and publisher.

### Features

- Separate button-mapping profiles for Xbox and PlayStation controllers
- Independent direction mappings, dead zones, and sensitivity for both sticks
- System, light, and dark themes
- Scans installed Steam and Epic Games titles and classifies PlayStation and Xbox publishers
- Scans common local game folders and lets users add an executable or a game folder
- Optional online store metadata lookup
- Detects running RetroArch, Dolphin, PCSX2, RPCS3, Cemu, and Yuzu/Lemonade processes
- Multiple controller profiles with per-profile settings

### Requirements

- Windows 10 or later
- Java 25 JDK and Maven 3.9+ to build from source
- Controller detection and keyboard input are Windows-specific

### Use the Windows release

Download and extract `JOYController-windows.zip` from the repository's **Releases** page. Run `JOYController\JOYController.exe`; Java does not need to be installed separately.

### Run from source and test

```powershell
mvn javafx:run
mvn clean verify
```

### Build the Windows package

The app image and ZIP archive, including JavaFX and a Java runtime, are written under `target`:

The Windows runtime also includes the `java.net.http` module required for store metadata lookups.

```powershell
.\build-windows.ps1
```

### Default mappings

| Controller | Keyboard |
| --- | --- |
| Left stick | W / A / S / D |
| Right stick | I / J / K / L |
| A / B / X / Y | Z / X / A / S |
| LB / RB | Q / E |
| D-pad | Arrow keys |
| Start / Back | Enter / Escape |

The PlayStation settings page labels the face buttons Cross, Circle, Square, and Triangle.

### Settings and privacy

Profiles and preferences are stored under `%APPDATA%\JOY Controller`. Online metadata lookup can be disabled in Settings. When enabled, Steam app IDs and Epic game titles may be sent to the Steam store service to resolve publisher information; account credentials are never sent.
Local scanning checks common game folders and folders you choose; it does not scan every drive. Manually selected executable and folder paths are stored locally and are not uploaded. The app does not determine whether a game is cracked.

### Limitations

- The app sends keyboard input to the active window; it does not create a virtual gamepad. The game must accept keyboard input.
- Local discovery scans common game folders; use **Local Games** to choose an executable or add a folder when a game is not found. It does not scan every drive or determine whether a game is cracked.
- Publishers that cannot be identified locally remain **Other** when online lookup is disabled.
- The emulator page does not scan ROM files; it detects running emulator processes only.
- The app does not launch games or modify store settings.

### Release and license

Current release: **1.2.0**. Pushing a version tag runs the GitHub Actions workflow, builds the Windows package, and uploads it to a GitHub Release.

This project is licensed under the [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.html). See [LICENSE](LICENSE) for the full text.
