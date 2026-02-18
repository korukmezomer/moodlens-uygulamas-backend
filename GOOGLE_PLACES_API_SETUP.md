# Google Places API Kurulum Rehberi

## Google Places API Nedir?

Google Places API, yakındaki mekanları (kafeler, restoranlar, parklar, müzeler, vb.) gerçek zamanlı olarak çekmenizi sağlar. Bu API sayesinde:

- Kullanıcının konumuna yakın mekanları bulabilirsiniz
- Mekan puanları, çalışma saatleri, fotoğraflar alabilirsiniz
- Mekan türlerine göre filtreleme yapabilirsiniz

## API Key Alma

1. **Google Cloud Console'a gidin:** https://console.cloud.google.com/

2. **Proje seçin veya oluşturun:**
   - Sol üst köşedeki proje seçiciden projenizi seçin
   - Veya "Yeni Proje" oluşturun

3. **Places API'yi etkinleştirin:**
   - Sol menüden **APIs & Services > Library** seçin
   - **"Places API"** arayın (Maps SDK for Android değil!)
   - **"Enable"** butonuna tıklayın

4. **API Key oluşturun veya mevcut key'i kullanın:**
   - Sol menüden **APIs & Services > Credentials** seçin
   - Mevcut API key'inizi kullanabilirsiniz (Maps SDK ile aynı)
   - Veya yeni bir key oluşturun: **+ CREATE CREDENTIALS > API key**

5. **API Key kısıtlamalarını güncelleyin:**
   - API key'e tıklayın
   - **API restrictions** bölümünde:
     - **"Restrict key"** seçin
     - **"Maps SDK for Android"** ve **"Places API"** ekleyin
   - **Save** tıklayın

## Backend Yapılandırması

### Ortam Değişkeni ile (Önerilen)

```bash
# Linux/Mac
export GOOGLE_PLACES_API_KEY=your_api_key_here

# Windows
set GOOGLE_PLACES_API_KEY=your_api_key_here

# Docker
docker run -e GOOGLE_PLACES_API_KEY=your_api_key_here ...
```

### application.properties ile

```properties
# application.properties dosyasına ekleyin:
google.places.api.key=YOUR_API_KEY_HERE
```

⚠️ **Dikkat:** API key'inizi doğrudan koda yazmayın! Ortam değişkeni kullanın.

## Duygu Durumuna Göre Mekan Türleri

Backend, duygu durumuna göre farklı mekan türlerini önerir:

| Duygu | Mekan Türleri |
|-------|---------------|
| **Mutlu** | Restoran, Kafe, Bar, Gece Kulübü, Sinema, Eğlence Parkı, Bowling |
| **Üzgün** | Park, Spa, Kafe, Kitapçı, Kütüphane, Galeri, Müze |
| **Kızgın** | Spor Salonu, Park, Spa, Bowling, Stadyum |
| **Korkmuş** | Kafe, Kütüphane, Kitapçı, Müze, Park |
| **İğrenmiş** | Spa, Park, Kafe, Restoran |
| **Şaşırmış** | Turistik Yer, Müze, Galeri, Hayvanat Bahçesi, Akvaryum, Eğlence Parkı |
| **Nötr** | Kafe, Restoran, Park, AVM, Sinema |

## API Kullanım Limitleri

Google Places API, aylık **$200 ücretsiz kredi** sunar. Bu genellikle:

- ~5,000 Nearby Search isteği
- ~5,000 Place Details isteği

**Maliyet:**
- Nearby Search: $32 / 1000 istek
- Place Details: $17 / 1000 istek

Ücretsiz kredi çoğu küçük-orta ölçekli uygulama için yeterlidir.

## Test

Backend'i başlattıktan sonra, bir fotoğraf çekip duygu analizi yapın. Loglardan Google Places API'nin çalıştığını görebilirsiniz:

```
INFO  - Fetching places from Google Places API for emotion: happy
INFO  - Fetched 15 places from Google Places API, saved 10 new places
```

## Fallback: OpenStreetMap

Google Places API yapılandırılmamışsa veya hata verirse, sistem otomatik olarak **OpenStreetMap (Overpass API)** kullanır. OSM ücretsizdir ancak:

- Daha az mekan bilgisi içerir
- Puanlama/rating bilgisi yoktur
- Çalışma saatleri genellikle eksiktir

En iyi sonuç için Google Places API kullanmanız önerilir.

