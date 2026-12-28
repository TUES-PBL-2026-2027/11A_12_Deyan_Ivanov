# Школа по китара: записване на уроци

Конзолно приложение на Java 17 с PostgreSQL 16. Преподавателите обявяват свободни часове, а учениците си записват уроци.

## Функционалности

1. Добавяне на свободен час (преподавател)
2. Разглеждане на свободни часове по преподавател или вид китара
3. Записване на урок
4. Отказване на урок най-късно 24 часа преди началото
5. Преглед на собствения график
6. Месечен отчет: брой уроци и приходи по преподавател
7. Списък с чакащи за зает час

## Стартиране с Docker

Нужен е Docker Desktop.

```
cp .env.example .env
docker compose run --rm --build app
```

Базата се създава от `db/init.sql` при първото пускане и се пази във volume `pgdata`. За нова, празна база: `docker compose down -v`.

## Стартиране без Docker

Данните се пазят в паметта и се губят при изход.

```
mvn package
java -jar target/guitar-school-1.0.0.jar
```

В Windows PowerShell за кирилицата първо изпълнете:

```
chcp 65001
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
```

## Тестове

Не изискват Docker или база.

```
mvn test
```

## Архитектура

```mermaid
flowchart TD
    main["Main: сглобява зависимостите"] --> ui["ui: ConsoleUi"]
    ui --> service["service: Booking, Schedule, WaitingList, Report"]
    service --> repo["repository: интерфейси"]
    service --> pricing["pricing: Strategy"]
    service --> notification["notification: Observer"]
    mem["InMemory хранилища"] -.implements.-> repo
    jdbc["Jdbc хранилища (PostgreSQL)"] -.implements.-> repo
    service --> domain["domain"]
    repo --> domain
```

## Шаблони за дизайн

- **Strategy** (`pricing`): всяко правило за цена е отделен клас. Ново правило не променя `BookingService`.
- **Observer** (`notification`): при отказ `BookingService` съобщава, че часът е свободен, а `WaitingListNotifier` уведомява чакащите.

## Бизнес правила

- Един час не се записва два пъти; в базата това пази частичен уникален индекс.
- Ученик няма два припокриващи се урока.
- Най-много 3 записвания на седмица (понеделник–неделя по датата на урока).
- Преподавател води само уроци по своята специалност.
- Урокът струва 30 EUR. От петия активен урок отстъпката е 10%, а за ученици 15%. Отстъпките не се сумират.
