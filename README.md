# MoodLens Backend

Spring Boot tabanlı backend uygulaması - Kameradan ruh hali tespit edip yakın ve uygun mekânlar/etkinlikler öneren mobil uygulama için backend servisi.

## Özellikler

- ✅ JWT tabanlı kimlik doğrulama
- ✅ OpenStreetMap (OSM) entegrasyonu ile otomatik mekan çekme
- ✅ Emotion-based öneri motoru
- ✅ PostgreSQL + PostGIS ile spatial queries
- ✅ Redis cache desteği
- ✅ Periyodik OSM sync job'ları
- ✅ RESTful API endpoints

## Teknoloji Stack

- **Framework**: Spring Boot 4.0.0
- **Database**: PostgreSQL 15 + PostGIS
- **Cache**: Redis
- **Security**: Spring Security + JWT
- **Migration**: Flyway
- **OSM Integration**: Overpass API

## Kurulum

### Gereksinimler

- Java 17+
- Maven 3.9+
- Docker & Docker Compose (önerilir)

### Docker ile Hızlı Başlangıç

1. Docker Compose ile servisleri başlat:
```bash
docker-compose up -d
```

Bu komut şunları başlatır:
- PostgreSQL (port 5432)
- Redis (port 6379)
- Photon (OSM search engine, port 2322)

2. Uygulamayı çalıştır:
```bash
mvn spring-boot:run
```

### Manuel Kurulum

1. PostgreSQL'i başlat ve veritabanı oluştur:
```sql
CREATE DATABASE moodlens_db;
```

2. Redis'i başlat

3. `application.properties` dosyasındaki bağlantı bilgilerini kontrol et

4. Uygulamayı çalıştır:
```bash
mvn clean install
mvn spring-boot:run
```

## API Endpoints

### Authentication

- `POST /api/v1/auth/register` - Kullanıcı kaydı
- `POST /api/v1/auth/login` - Giriş yap

### Emotions

- `POST /api/v1/emotions/logs` - Emotion log oluştur (önerilerle birlikte döner)
- `GET /api/v1/emotions/logs` - Kullanıcının emotion log'larını getir

### Places

- `GET /api/v1/places/nearby?lat={lat}&lon={lon}&radius={radius}` - Yakındaki mekanları getir
- `POST /api/v1/places/sync?lat={lat}&lon={lon}&radius={radius}` - OSM'den mekanları sync et

### Recommendations

- `GET /api/v1/recommendations?emotionLogId={id}` - Önerileri getir
- `POST /api/v1/recommendations/feedback` - Öneri geri bildirimi

## OSM Entegrasyonu

Backend, OpenStreetMap'ten otomatik olarak mekan verilerini çeker:

- **Overpass API**: Gerçek zamanlı mekan sorguları için
- **Photon**: Kendi OSM search engine'iniz (opsiyonel)
- **Scheduled Jobs**: Periyodik sync işlemleri

### OSM Sync Ayarları

`application.properties` dosyasında:

```properties
osm.sync.enabled=true
osm.sync.cron=0 */30 * * * *
osm.sync.default-radius=5000
```

## Veritabanı Şeması

- `users` - Kullanıcı bilgileri
- `emotions` - Duygu tipleri (happy, sad, stressed, vb.)
- `places` - Mekan bilgileri (OSM'den çekilir)
- `emotion_logs` - Kullanıcı emotion kayıtları
- `recommendations` - Öneri kayıtları
- `emotion_place_map` - Duygu-mekan eşleştirmeleri
- `place_tags` - Mekan kategorileri
- `user_preferences` - Kullanıcı tercihleri

## Öneri Motoru

Öneri motoru şu faktörlere göre skorlama yapar:

1. **Emotion Weight**: Duygu-mekan eşleştirme ağırlığı
2. **Distance Factor**: Mesafe (daha yakın = daha yüksek skor)
3. **Rating Factor**: Mekan rating'i
4. **Preference Factor**: Kullanıcı tercihleri
5. **Confidence Factor**: Emotion detection güvenilirliği

## Güvenlik

- JWT token tabanlı authentication
- BCrypt password hashing
- CORS yapılandırması
- Input validation

## Geliştirme

### Test

```bash
mvn test
```

### Build

```bash
mvn clean package
```

### Docker Image

```bash
docker build -t moodlens-backend .
```

## Lisans

Bu proje eğitim amaçlıdır.

