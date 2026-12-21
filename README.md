# JOY Controller

Windows için XInput oyun kollarını klavye tuşlarına eşleyen, Steam ve Epic Games gibi oyun platformlarının açık olup olmadığını gösteren masaüstü uygulaması.

> **Durum:** Erken geliştirme aşamasında bir prototiptir. Aşağıdaki destek ve sınırlamaları inceleyerek kullanın.

## Özellikler

- XInput uyumlu oyun kollarını algılama
- Oyun kolu tuşlarını ve sol analog çubuğu klavye girdilerine eşleme
- Steam ve Epic Games launcher'larını ayrı ayrı algılama
- RetroArch, Dolphin, PCSX2, RPCS3, Cemu ve Yuzu/Lemonade emülatörlerini algılama
- Birden fazla kontrol profili arasında geçiş
- Windows için tek dosyalı EXE oluşturma

## Ekran görüntüsü

Uygulamayı çalıştırdıktan sonra ekran görüntüsünü bu bölüme ekleyebilirsiniz.

## Hızlı başlangıç

### Hazır EXE

GitHub deposundaki **Releases** bölümünden `JOYController.exe` dosyasını indirin ve çalıştırın. Windows SmartScreen, imzalanmamış uygulamalar için uyarı gösterebilir.

### Kaynak koddan çalıştırma

Windows 10/11 ve Python 3.11 veya üstü gerekir. Python kurulumunda **Add Python to PATH** seçeneğini etkinleştirin.

```powershell
git clone <depo-adresi>
cd <proje-klasoru>
py -m pip install -r requirements.txt
py main.py
```

Uygulama açıkken oyun veya emülatör penceresini öne getirin. Varsayılan eşleme:

| Oyun kolu | Klavye |
| --- | --- |
| Sol analog | W / A / S / D |
| A / B / X / Y | Z / X / A / S |
| LB / RB | Q / E |
| D-pad | Ok tuşları |
| Start / Back | Enter / Escape |

## Windows EXE oluşturma

Proje klasöründe `build.bat` dosyasına çift tıklayın. Betik `.venv` adında izole bir Python ortamı kurar, paketleme bağımlılıklarını yükler ve uygulamayı oluşturur:

```text
dist/JOYController.exe
```

Elle oluşturmak için:

```powershell
py -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements-build.txt
python -m PyInstaller --clean --noconfirm --onefile --windowed --name JOYController --add-data "profiles.json;." main.py
```

EXE, derleme yapılan Windows mimarisi ve Python sürümü için oluşturulur. Windows EXE'si macOS veya Linux üzerinde üretilmez.

## GitHub Release yayınlama

`v0.1.0` gibi bir sürüm etiketi gönderildiğinde GitHub Actions testleri çalıştırır, Windows EXE'sini derler ve dosyayı GitHub Release'e ekler:

```powershell
git tag v0.1.0
git push origin v0.1.0
```

İş akışı `.github/workflows/release.yml` içindedir. Örnekteki `v0.1.0` etiketini yayınladığınız sürüm numarasıyla değiştirin.

## Testler

```powershell
py -m unittest discover -v
```

## Ayarlar ve gizlilik

EXE sürümünde profiller `%APPDATA%\JOY Controller\profiles.json` konumunda saklanır. Kaynak kodla çalıştırıldığında proje klasöründeki `profiles.json` kullanılır. Uygulama launcher ve emülatörlerin çalışan süreç adlarını kontrol eder; oyunları başlatmaz ve ağ üzerinden veri göndermez.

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
