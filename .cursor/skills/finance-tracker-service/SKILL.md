---
name: finance-tracker-service
description: >-
  Writes finance-tracker service interfaces and implementations only. Use for
  business rules and transactions. Do not use for controllers or HTTP status.
---

# Service

Yalnız `service` ve `service.impl`. Arayüz dışarıda, `@Transactional` yalnız `impl` metotlarındadır.

- Entity döndürülmez. Yanıtı `dto.mapper` kurar.
- `HttpStatus` ve `ResponseEntity` import edilmez. İş hatası `NotFoundException`, `InvalidRequestException` veya `UnauthorizedException`.
- `DataAccessException` yutulmaz. Aynı isim veritabanındaki unique kısıta kalır; 409'u `ErrorResponseFactory` verir.
- Kullanıcı `CurrentUserProvider.userId()` ile alınır. Metoda `userId` parametresi eklenmez.
- `Clock` enjekte edilir.
- Hesap tipi `CASH` veya `BANK`. Para birimi `CurrencyCode.TRY`. Olmayan kayıt `NotFoundException`.

```java
AccountResponse create(CreateAccountRequest request);
List<AccountResponse> list();
AccountResponse getById(Long id);
```
