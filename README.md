# finance-tracker

Kişisel finans takibi. Hesap, kategori, ödeme, her ay tekrarlayan ödeme ve aylık özet. Tutarlar TL kalır. Kimlik `Authorization: Bearer` JWT’dir; çerez oturumu yok.

Java 21, PostgreSQL 16, arayüz Vite + React.

Kayıt ve giriş `ALLOWED_EMAILS` listesindeki e-postalara açıktır. Listede yoksa 401. Yerelde seed admin: `owner@localhost`, şifresi `.env` içindeki `SEED_USER_PASSWORD`. Eski varsayılan `password` açılışta bu değere geçer; `SEED_USER_PASSWORD` boşsa uygulama başlamaz.

## Yerel

`.env.example` dosyasını `.env` diye kopyala. `JWT_SECRET` en az 32 karakter olmalı. Uygulama açılırken `.env` dosyasını proje kökünden okur.

```bash
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

API: `http://127.0.0.1:8080`

Arayüz ayrı süreçtir. İstekleri `web/.env` içindeki `VITE_API_BASE` adresine yollar (`http://127.0.0.1:8080`). Token `localStorage` içinde `accessToken` olarak durur; çıkış onu siler.

```bash
cd web
npm install
npm run dev
```

Tarayıcı: `http://localhost:5173`. Önce API ayakta olmalı.

## Docker (API + arayüz)

Postgres, API ve nginx aynı compose içinde kalkar. Tarayıcı tek adresten `/api` ister; CORS gerekmez.

`.env` içinde `JWT_SECRET` ve `DB_PASSWORD` üret, örnek değerleri kopyalama. Canlıda `ALLOWED_EMAILS` aile adresleri olsun (`*` bırakma). Mail istiyorsan `MAIL_ENABLED=true` ve `RESEND_API_KEY` doldur.

```bash
docker compose up -d --build
```

Tarayıcı: `http://localhost` (`APP_PORT` ile değişir). Postgres yalnız `127.0.0.1` üzerinden açılır.

Durdurmak: `docker compose down`. Veri volume’da kalır. Volume dahil silmek: `docker compose down -v`.

## Swagger

`http://127.0.0.1:8080/swagger-ui/index.html`

Sayfa açılınca tarayıcı e-posta ve şifre sorar. Yalnız `ADMIN` rolü girer. Seed kullanıcı admindir. `POST /api/auth/register` ile gelen `USER` Swagger’a giremez. `ALLOWED_EMAILS` yıldız değilse seed de Swagger’a giremez (aile listesinde `owner@localhost` olmasın).

1. `POST /api/auth/login` çalıştır.
2. Cevaptaki `data.accessToken` değerini kopyala.
3. **Authorize** → token’ı yapıştır (`Bearer` yazma).

OpenAPI: `http://127.0.0.1:8080/v3/api-docs`

## Uçlar

Korumalı uçlar `Authorization: Bearer <token>` ister. Cevap gövdesi `data` içindedir.

### Giriş

| Uç | Ne yapar |
|----|----------|
| `POST /api/auth/register` | `email`, `password` (en az 8). Yalnız `ALLOWED_EMAILS`. Token döner |
| `POST /api/auth/login` | Aynı liste. Token döner |
| `POST /api/auth/logout` | Stateless. Token istemcide silinir |
| `POST /api/auth/password/code` | Giriş yapmış kullanıcıya 6 haneli kod maili |
| `POST /api/auth/password` | `code` + `newPassword` (en az 8) |

Şifre kodu Resend ile gider (`MAIL_ENABLED=true`). Kod önce veritabanına yazılır, mail sonra gider. Kod 10 dakika geçerlidir (`PASSWORD_CODE_TTL_MINUTES`). Beş yanlış denemede silinir ve bir kez kullanılır. Şifre değişince eski JWT bir sonraki istekte reddedilir.

`ALLOWED_EMAILS` virgülle e-posta listesidir. Boşsa kimse kayıt olamaz ve giriş yapamaz. Yerelde `*` bütün adreslere izin verir; canlıda kullanma. Aile üyesi listedeki adresiyle bir kez kayıt olur, sonra giriş yapar. Listeden çıkan e-posta bir daha giremez.

Login ve register kotası bağlantının kendi adresine bakar. Varsayılan 30 istek / 60 sn. Aşım HTTP 429 döner. `X-Forwarded-For` sayılmaz.

### Hesap, kategori, ödeme

| Uç | Ne yapar |
|----|----------|
| `GET/POST /api/accounts` | Liste ve yeni hesap |
| `GET/PUT/DELETE /api/accounts/{id}` | Tek hesap. `PUT` ad ve tipi değiştirir |
| `GET/POST /api/categories` | Liste ve yeni kategori |
| `PUT/DELETE /api/categories/{id}` | Ad, tür, `payUrl`. Tür, bağlı kayıt varken değişmez |
| `GET/POST /api/payments` | Liste sayfalı, yeni ödeme |
| `PUT/DELETE /api/payments/{id}` | Düzeltme ve silme |

`DELETE` hesap ve kategoride yalnız bağlı ödeme ve tekrarlayan kayıt yoksa çalışır.

`POST /api/payments/receipt` bir fiş fotoğrafı ister (`file`, JPEG veya PNG, en fazla 8 MB). Cevap `data.merchant`, `data.occurredOn`, `data.amount` ve okunan `data.text`. Kayıt yazmaz; ödeme formuna doldurur. Okuma Tesseract ile yapılır (JNA, `tur+eng`), satır satır. Uzun kenar 2000 pikselden büyükse 1600 piksele indirilir. Kontrast, en koyu %1 ile kâğıdın %90'ı arasındaki açıklıktır; 48'den darsa yazı siyaha, kâğıt beyaza açılır. Açıklık yeterse fotoğrafa dokunulmaz. Tutar ve tarihi kaydetmeden kontrol et.

`GET /api/payments?page=0&size=20` cevabı `data.items`, `data.totalElements`, `data.totalPages`. İsteğe bağlı filtre: `accountId`, `from`, `to`, `withPayUrl`.

Kategori `payUrl` taşır (örnek: fatura ödeme sayfası). Ödeme oluştururken `payUrl` vermezsen kategorinin linki kopyalanır. `withPayUrl=true` yalnız linki olan kayıtları getirir. Ödeme banka veya operatör sitesinde yapılır.

### Tekrarlayan ödeme

| Uç | Ne yapar |
|----|----------|
| `POST /api/payments/recurring` | Her ay aynı gün şablon |
| `GET /api/payments/recurring` | Şablon listesi |
| `PUT /api/payments/recurring/{id}` | Güncelleme (`active` dahil) |
| `DELETE /api/payments/recurring/{id}` | Şablonu siler. Yazılmış ödeme kalır |

`dayOfMonth` 1–31. Ay kısaysa son güne yazılır. Oluşturma günü ödeme günüyse bu ayın ödemesi hemen yazılır; ödeme günü geçtiyse ilk ödeme gelecek ay yazılır. Aynı ay ikinci kez yazılmaz. Scheduler her gün 06:00’da (İstanbul saati) bekleyen şablonları uygular (`RECURRING_CRON`).

### Aylık özet ve kur

| Uç | Ne yapar |
|----|----------|
| `GET /api/monthly-summaries/current` | Bu ayın canlı özeti. Kayıtlı kapanış değil |
| `GET /api/monthly-summaries` | Kayıtlı aylar |
| `GET /api/monthly-summaries/{year}/{month}` | Tek ay ve kategori satırları |
| `GET /api/exchange-rates/usd` | TCMB USD döviz satış |

Her gün 00:05'te (İstanbul saati, `SUMMARY_CLOSE_CRON`) geçen ayın özeti veritabanına yazılır; ay zaten kapandıysa yeniden hesaplanmaz. Böylece ayın 1'inde sunucu kapalıysa kapanış ertesi gün yapılır. `MAIL_ENABLED=true` ise [Resend](https://resend.com) ile kullanıcının e-postasına gönderir. Özet önce kaydedilir, mail sonra gider. Mail hata verirse ya da mail kapalıysa `emailed_at` boş kalır ve sonraki çalışmada mail yeniden denenir. Kapanıştan sonra geçen aya girilen ödemeler o ayın özetine girmez.

Kur `https://www.tcmb.gov.tr/kurlar/today.xml` dosyasından okunur ve 6 saat bellekte tutulur (`EXCHANGE_CACHE_HOURS`). Hafta sonu ve tatilde yeni bülten yoktur; `bulletinDate` son bültenin günüdür. TCMB kapalıysa ve elde kur varsa o kur döner. Hiç kur yoksa HTTP 503. Özet ekranındaki dolar karşılığı tahmindir (TL / döviz satış). Eski kayıtlar yeniden yazılmaz.

## Ayarlar

Hepsi `.env` içinden gelir. Uygulama varsayılanları `application.properties` dosyasındadır.

| Değişken | Varsayılan | Ne işe yarar |
|----------|------------|----------------|
| `JWT_SECRET` | yok, zorunlu | İmza anahtarı, en az 32 karakter |
| `JWT_EXPIRATION_SECONDS` | `86400` | Token ömrü |
| `DB_PASSWORD` | `finance` | Postgres şifresi |
| `APP_PORT` | `80` | Docker’da tarayıcı portu |
| `CORS_ALLOWED_ORIGINS` | Vite `5173` | Yerelde izinli tarayıcı adresleri |
| `MAIL_ENABLED` | `false` | Özet ve şifre kodu maili |
| `RESEND_API_KEY` | boş | Resend anahtarı |
| `MAIL_FROM` | `onboarding@resend.dev` | Resend’de doğrulanmış gönderici |
| `ALLOWED_EMAILS` | boş | Kayıt ve girişe izinli e-postalar. Canlıda aile listesi; `*` değil |
| `SEED_USER_EMAIL` | `owner@localhost` | İlk admin (Swagger). Canlıda listeye ekleme |
| `SEED_USER_PASSWORD` | (boş) | Seed admin hâlâ `password` kullanıyorsa açılışta bu şifreye geçer. En az 8 karakter |

Yerel geliştirmede Vite ayrı porttadır. `SecurityConfig` yalnız `CORS_ALLOWED_ORIGINS` listesine izin verir. Docker kurulumunda tarayıcı ve API aynı adrestedir; bu liste gerekmez.

## Test

Üç parça vardır. Hepsi yeşil olmadan `main`’e gelen değişiklik CI’da geçmez.

| Parça | Ne çalışır | Yerel |
|-------|------------|--------|
| Backend | JUnit + Testcontainers (`postgres:16`). JaCoCo raporu `target/site/jacoco` | `.\mvnw.cmd test` |
| Arayüz | Vitest + jsdom. Para hesabı, `api`, giriş, menü, hesap listesi, takip ekranı | `cd web` sonra `npm test` |
| İmaj | `Dockerfile` ve `web/Dockerfile` derlenir, itilmez | `docker build -t finance-tracker-api:ci .` ve `docker build -t finance-tracker-web:ci ./web` |

Backend testi Docker ister (Testcontainers). Fiş okuma (Tesseract) ve TCMB XML ayrıştırması bu işin içindedir. Kapalı Çarşı fiyat kazıyıcısı ayrı Python servisidir; kodu bu depoda olmadığı için CI onu çalıştırmaz.

GitHub Actions `.github/workflows/ci.yml` `main` push ve pull request’te üç işi paralel çalıştırır. Aynı dalda yeni bir çalıştırma eskisini iptal eder. Backend raporları (Surefire + JaCoCo) artifact olarak yüklenir.
