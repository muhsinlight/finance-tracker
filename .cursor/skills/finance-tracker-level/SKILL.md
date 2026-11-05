---
name: finance-tracker-level
description: >-
  Sets the finance-tracker owner's junior-mid writing level and the locks
  every layer shares. Use for any code in this repository.
---

# Seviye

Bu deponun sahibi junior-mid seviyededir. Kod, tek başına okuyup değiştirebileceği kadar düz olur.

- Anlatım Türkçe ve kısadır. Sınıfın adını söyle. AOP, `ProblemDetail`, Flyway veya transaction geçiyorsa bir cümleyle ne işe yaradığını ekle.
- Kod İngilizce. README notu Türkçe.
- İş kuralı metot gövdesinde durur. İsimler düz: `create`, `list`, `getById`. Boş metot ve util torbası yok.
- Lombok, MapStruct, CQRS, Redis, RabbitMQ ve Actuator yok.
- Kimlik `Authorization: Bearer` JWT. Çerez oturumu yok. Logout stateless; token istemcide silinir.
- Register/login: `email` + `password`. Yalnız `ALLOWED_EMAILS` listesindeki e-postalar.
- Servis `CurrentUserProvider.userId()` kullanır. İstekte `userId` parametresi yok.
- Para `double` değildir. `numeric(19,2)`, ölçek 2, `HALF_UP`.
- `Clock` enjekte edilir. `Instant.now()` çağrılmaz.
- Paket kökü `com.takuma.finance_tracker`. Görev hangi paketteyse yalnız o paket değişir.
