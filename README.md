# Школа по китара: записване на уроци

Конзолно приложение на Java 17. Преподавателите обявяват свободни часове, а учениците си записват уроци.

## Архитектура

```mermaid
flowchart TD
    ui["ui: ConsoleUi"] --> service["service: Booking, Schedule, Report"]
    service --> repo["repository: интерфейси"]
    mem["InMemory хранилища"] -.implements.-> repo
    jdbc["Jdbc хранилища (PostgreSQL)"] -.implements.-> repo
    service --> domain["domain"]
    repo --> domain
```

## Състояние

- [x] domain класове
- [x] repository интерфейси и InMemory хранилища
- [x] схема на базата (`db/init.sql`)
- [x] бизнес правила (ScheduleService, BookingService)
- [ ] цени (Strategy), чакащи (Observer), месечен отчет
- [ ] конзолно меню
- [ ] JDBC и Docker

## Тестове

```
mvn test
```
