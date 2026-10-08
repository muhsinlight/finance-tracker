---
name: finance-tracker-controller
description: >-
  Writes finance-tracker REST controllers only. Use for controller classes and
  HTTP mapping. Do not use for services, entities, or repositories.
---

# Controller

Yalnız `controller` paketi. Servis arayüzünü çağırır. Repository, entity ve `EntityManager` enjekte etmez.

- Try/catch yok. Hata durumu `exception` paketinin işidir.
- `@Valid` istek gövdesindedir. İş kuralı burada yazılmaz.
- `@CrossOrigin` ve `@Transactional` yok.
- Başarı `ApiResponse.builder()` ile döner: `status`, isteğe bağlı `message`, `data`, sonra `.response()`. Status verilmezse 200.
- Create 201 `CREATED` ve kısa bir message verir. Okuma uçları message yazmaz.
- Hata `ApiResponse` ile dönmez. Hata gövdesi Spring `ProblemDetail` (`detail`, `title`, `status`, `origin`); onu `GlobalExceptionHandler` kurar.
- Servis `ApiResponse` ve `ResponseEntity` döndürmez.
- Uçlar `/api/auth`, `/api/accounts`, `/api/categories`, `/api/payments` altındadır. Path'te `userId` yok; kullanıcı JWT'den gelir.

```java
@PostMapping
public ResponseEntity<ApiResponse<AccountResponse>> create(@Valid @RequestBody CreateAccountRequest request) {
    return ApiResponse.<AccountResponse>builder()
            .status(HttpStatus.CREATED)
            .message("Account created")
            .data(accountService.create(request))
            .response();
}
```
