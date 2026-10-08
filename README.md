# finance-tracker

Kişisel finans takibi.

## Veritabani (yerel gelistirme)

Yalniz Postgres:

```bash
docker compose up -d postgres
```

`.env.example` dosyasini `.env` diye kopyala. `JWT_SECRET` en az 32 karakter olmali; uygulama acilirken `.env` proje kokunden okunur (`user.dir`).

## Uygulama (yerel)

```bash
.\mvnw.cmd spring-boot:run
```

API: `http://127.0.0.1:8080`

## Canli (kendin icin, Docker)

Tek komut: Postgres + API + arayuz (nginx). Tarayici ayni adresten `/api` ister, CORS gerekmez.

1. `.env.example` → `.env`. `JWT_SECRET` ve `DB_PASSWORD` uret, kopyalama.
2. `MAIL_ENABLED` ve `RESEND_API_KEY` mail istiyorsan doldur.
3. Ilk giris seed: `owner@localhost` / `password`. Canlida sifreyi degistir.

```bash
docker compose up -d --build
```

Tarayici: `http://localhost` (`APP_PORT` ile degisir). Postgres yalniz `127.0.0.1` uzerinden acilir, disari acilmaz.

Durdurmak: `docker compose down`. Veri volume'da kalir. Volume dahil silmek: `docker compose down -v`.

## Web

Arayuz `web/` icinde, Vite + React + TypeScript. Her ekran kendi dosyasinda; `App.tsx` yalnizca giris ve sayfa gecisini tutar. Istek govdeleri `src/types.ts` icinde; alan adi veya tur yanlissa `npm run build` backend'e gitmeden durur. API'ye `http://127.0.0.1:8080` uzerinden gider. Token `localStorage` icinde `accessToken` olarak durur; cikis onu siler.

```bash
cd web
npm install
npm run dev
```

Tarayici: `http://localhost:5173`

Giris: `owner@localhost` / `password`. Once API ayakta olmali (`.\mvnw.cmd spring-boot:run`).

## Swagger UI

Tarayici: `http://127.0.0.1:8080/swagger-ui/index.html`

Sayfa acilinca tarayici e-posta ve sifre sorar. Yalniz `ADMIN` rolundeki kullanici girer. Seed kullanici admindir (`owner@localhost` / `password`). `POST /api/auth/register` acik kalir; kayit olan kullanici `USER` olur ve Swagger'a giremez.

1. `POST /api/auth/login` (ornek: `owner@localhost` / `password`) calistir.
2. Cevaptaki `data.accessToken` degerini kopyala.
3. **Authorize** → token'i yapistir (`Bearer` yazma).
4. Diger uclari dene.

OpenAPI JSON: `http://127.0.0.1:8080/v3/api-docs`

## Auth

| Uç | Aciklama |
|----|----------|
| `POST /api/auth/register` | `email`, `password` (min 8) |
| `POST /api/auth/login` | JWT `accessToken` doner |
| `POST /api/auth/logout` | Stateless: token istemcide silinir |
| `POST /api/auth/password/code` | Giris yapmis kullaniciya 6 haneli kod maili |
| `POST /api/auth/password` | `code` + `newPassword` (min 8). Kod dogruysa sifre degisir |

Diger uçlar: `Authorization: Bearer <token>`

Sifre kodu Resend ile gider (`MAIL_ENABLED=true`). Kod once veritabanina yazilir, transaction bittikten sonra mail gider. Kod 10 dakika gecerli (`PASSWORD_CODE_TTL_MINUTES`). 5 yanlis denemede silinir ve bir kez kullanilir. Sifre degisince `tokenVersion` artar; eski JWT bir sonraki istekte reddedilir. Cikis ayrica istemcide token silmektir.

Login/register kotasi baglantinin kendi adresine bakar. `X-Forwarded-For` sayilmaz; istemci basligi degistirerek limiti sifirlayamaz.

**Seed:** email `owner@localhost`, password `password` (`SEED_USER_EMAIL` ile ayarlanir).

## Ozetler ve mail

| Uç | Aciklama |
|----|----------|
| `GET /api/monthly-summaries/current` | Bu ayin canli ozeti (kayitli kapanis degil) |
| `GET /api/monthly-summaries` | Kayitli aylik ozet listesi |
| `GET /api/monthly-summaries/{year}/{month}` | Tek ay + kategori satirlari |

Ay sonu (varsayilan son gun 20:00) scheduler tum kullanicilar icin o ayin ozetini DB'ye yazar ve `MAIL_ENABLED=true` ise [Resend](https://resend.com) ile kullanicinin email adresine gonderir. Ozet once kaydedilir, mail sonra gider. Mail hata verirse kayit kalir; `emailed_at` bos ise sonraki calismada mail tekrar denenir.

`.env`: `RESEND_API_KEY`, `MAIL_FROM` (Resend'de dogrulanmis gonderici; gelistirme icin `onboarding@resend.dev`), `MAIL_ENABLED=true`.

## Odeme listesi (sayfalama)

`GET /api/payments?page=0&size=20` — cevap `data.items`, `data.totalElements`, `data.totalPages`.

`PUT /api/payments/{id}` ve `DELETE /api/payments/{id}` ile duzeltme / silme.

`PUT /api/accounts/{id}` isim ve tipi degistirir. `DELETE` yalnizca odemesi ve tekrarlayan kaydi yoksa calisir.

`PUT /api/categories/{id}` isim, tur ve `payUrl` degistirir. Tur, odeme veya tekrarlayan kayit varken degismez. `DELETE` ayni sekilde bos kayitta calisir.

## Tekrarlayan odeme

| Uç | Aciklama |
|----|----------|
| `POST /api/payments/recurring` | Her ay ayni gun odeme sablonu |
| `GET /api/payments/recurring` | Sablon listesi |
| `PUT /api/payments/recurring/{id}` | Sablonu guncelle (`active` dahil) |
| `DELETE /api/payments/recurring/{id}` | Sablonu siler; yazilmis odeme kalir |

`dayOfMonth` 1-31. Ay kisaysa son gune yazilir. Gun geldiyse olusturma aninda bu ayin odemesi de yazilir. Ayni ay ikinci kez yazilmaz. Scheduler her gun 06:00'da (`RECURRING_CRON`) bekleyen sablonlari uygular. `Clock` bugunun tarihini verir; `Instant.now()` kullanilmaz.

## Odeme linki (fatura sitesi)

Kategori olustururken `payUrl` (ornek internet faturasi odeme sayfasi). Odeme olustururken `payUrl` vermezsen kategorinin linki kopyalanir.

Liste: `GET /api/payments?withPayUrl=true` — yalnizca linki olan kayitlar. UI'da `payUrl` alanina tiklayinca ilgili siteye gidersin (gercek odeme banka/operator sitesinde yapilir).

## CORS

Tarayici baska bir porttan (`http://localhost:5173`, Vite) `http://127.0.0.1:8080` adresine istek atinca tarayici bunu keser. `SecurityConfig` yalnizca `CORS_ALLOWED_ORIGINS` listesindeki adreslere izin verir. Varsayilan: `http://localhost:5173` ve `http://127.0.0.1:5173`. Kimlik yine `Authorization: Bearer` header'indadir; cerez kullanilmaz.

## Dolar karsiligi

Hesaplar ve odemeler TL olarak kalir (`CurrencyCode.TRY`). Kur degisince eski kayitlar yeniden yazilmaz.

`GET /api/exchange-rates/usd` TCMB gunluk bulteninden USD doviz satis kurunu okur (`https://www.tcmb.gov.tr/kurlar/today.xml`). Sonuc 6 saat bellekte tutulur. TCMB hafta sonu ve tatilde yeni bulten yayinlamaz; cevapta `bulletinDate` son bultenin gunudur. TCMB kapaliysa ve elde kur varsa o kur doner. Hic kur yoksa HTTP 503.

Ozet ekraninda dolar karsiligi vardir. Bu bir tahmin: TL / doviz satis. Kayitlar TL kalir.

## Guvenlik

Login/register icin IP basina rate limit (varsayilan 30 istek / 60 sn). Asim: HTTP 429.

## CI

GitHub Actions: `.github/workflows/ci.yml` — push ve PR'da `mvn test` (Testcontainers icin Docker).

## Test

```bash
.\mvnw.cmd test
```

Docker acik olmali.
