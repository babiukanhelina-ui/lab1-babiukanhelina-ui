# Лабораторна робота №2 — варіант 2

## Enum, Record та Switch

**Предметна область:** бронювання столиків у ресторані (ua.restaurant).

У цій роботі ЛР1 перероблено відповідно до вимог щодо enum, record і switch-виразів.

## Структура проєкту

```text
src/main/java/
└── ua/restaurant/
    ├── Main.java
    ├── model/
    │   ├── Customer.java             record
    │   ├── RestaurantTable.java      record
    │   ├── Reservation.java          mutable class
    │   ├── RestaurantOrder.java      mutable class
    │   ├── TableZone.java            enum
    │   └── ReservationStatus.java    enum
    └── util/
        ├── ValidationHelper.java     package-private
        ├── FormatHelper.java         package-private
        └── RestaurantUtils.java      public
```

## Enum

- TableZone: MAIN_HALL, TERRACE, VIP, BAR; кожна константа має власну назву для відображення.
- ReservationStatus: PENDING, CONFIRMED, SEATED, COMPLETED, CANCELLED; поле terminal показує, чи є статус кінцевим.

Поля zone та status мають типи enum, тому довільний рядок не можна передати в конструктор або сеттер. Окрема перевірка рядка на входження до Set більше не потрібна. Спроба valueOf із неправильним рядком демонструється в Main через try/catch.

## Record і класи зі змінюваним станом

- Customer — record: усі компоненти задаються під час створення.
- RestaurantTable — record: номер, місткість і зона після створення не змінюються.
- Reservation — звичайний клас, оскільки status може змінюватися.
- RestaurantOrder — звичайний клас, оскільки discountAmount може змінюватися.

Валідація Customer і RestaurantTable виконується в компактних конструкторах. Геттери, equals, hashCode і toString у записах не перевизначаються: компілятор генерує їх автоматично, а компоненти доступні через phone(), name(), email(), tableNumber(), capacity() і zone().

BaseEntity видалено, а createdAt не зберігається. Записи не можуть успадковувати звичайний клас; поле часу створення не є частиною доменного профілю й не потрібне для обчислюваних методів цієї роботи.

Для Reservation збережено складену identity з ЛР1: номер столика, дата, час початку й час завершення. Клієнт, статус і кількість гостей не змінюють ідентичність часового слота.

## Switch-вирази

У RestaurantUtils реалізовано:
- zoneDescription(TableZone) — вичерпний switch-вираз за всіма значеннями TableZone, без default.
- availableAction(ReservationStatus) — повертає доступну дію для поточного статусу бронювання.

## Обчислювані методи

- durationMinutes(Reservation) — тривалість бронювання в хвилинах.
- finalAmount(RestaurantOrder) — сума замовлення мінус знижка.

ValidationHelper і FormatHelper залишаються package-private, а RestaurantUtils — публічним фасадом для Main.

## Як зібрати і запустити

Потрібен JDK 21. У PowerShell у корені проєкту виконайте:

```powershell
.\gradlew.bat clean build
.\gradlew.bat run
```

У Linux/macOS:

```bash
./gradlew clean build
./gradlew run
```

## Частина про AI

Опис використання AI, ключового промпту, перевірок і внесених виправлень наведено у файлі AI.md.

## Здача

Робоча гілка: lab2. Pull request: lab2 → main.
