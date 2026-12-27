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
- [x] цени (Strategy), чакащи (Observer), месечен отчет
- [x] конзолно меню
- [ ] JDBC и Docker

## Тестове

```
mvn test
```

## Стартиране

```
chcp 65001
mvn package
java -jar target/guitar-school-1.0.0.jar
```

Засега данните се пазят в паметта и се губят при изход.

## Цени

Урокът струва 30 EUR. От петия активен урок има 10% отстъпка, а за ученици отстъпката е 15%. Отстъпките не се сумират.
