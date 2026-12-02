# Лабораторна робота № 2 — варіант 2

## Тема

**Enum, Record та Switch.** Предметна область — система бронювання столиків у ресторані (`ua.restaurant`).

## Призначення роботи

Продемонструвати використання `enum`, незмінних моделей `record`, компактних конструкторів, `switch`-виразів і розділення незмінних та змінюваних об'єктів предметної області.

## Реалізований функціонал

### 1. Перелічувані типи (`enum`)

- `TableZone`: `MAIN_HALL`, `TERRACE`, `VIP`, `BAR`; кожна константа має поле `displayName`.
- `ReservationStatus`: `PENDING`, `CONFIRMED`, `SEATED`, `COMPLETED`, `CANCELLED`; поле `terminal` визначає кінцеві статуси.
- `Main` демонструє `values()`, `valueOf()`, порівняння через `==` і перехоплення помилки для неправильного значення.

### 2. Записи (`record`)

- `Customer(String phone, String name, String email)` — незмінна модель клієнта.
- `RestaurantTable(int tableNumber, int capacity, TableZone zone)` — незмінна модель столика.
- Обидва записи перевіряють компоненти у компактних конструкторах.
- Для доступу використовуються згенеровані методи компонентів: `phone()`, `name()`, `email()`, `tableNumber()`, `capacity()`, `zone()`.
- У `Main` показано автоматично згенеровані `equals()`, `hashCode()`, `toString()` і поведінку `HashSet`.

### 3. Змінювані класи

- `Reservation` — звичайний клас, оскільки статус бронювання змінюється.
- `RestaurantOrder` — звичайний клас, оскільки знижка може змінюватися.
- Identity бронювання визначається номером столика, датою, часом початку та завершення. Клієнт, кількість гостей і статус не змінюють ідентичність часового слота.
- Identity замовлення визначається номером `orderId`.
- `BaseEntity` і `createdAt` не використовуються: вони не потрібні цій доменній моделі, а записи не успадковують звичайні класи.

### 4. Switch-вирази

У `RestaurantUtils` реалізовано два вичерпні `switch`-вирази без гілки `default`:

- `zoneDescription(TableZone)` повертає опис усіх зон ресторану.
- `availableAction(ReservationStatus)` повертає дію, доступну для поточного статусу бронювання.

### 5. Перевірки та обчислення

- Номер столика: 1–200; місткість: 1–20; кількість гостей: 1–місткість.
- Час завершення має бути пізніше часу початку.
- Телефон та ім'я мають бути непорожніми; телефон нормалізується від пробілів, дужок і дефісів.
- Email має бути непорожнім і містити `@`; пробіли нормалізуються, регістр приводиться до нижнього.
- Сума замовлення не може бути від'ємною або нескінченною; знижка має бути в межах 0–сума замовлення.
- `durationMinutes(Reservation)` обчислює тривалість бронювання.
- `finalAmount(RestaurantOrder)` обчислює суму після знижки.

`ValidationHelper` і `FormatHelper` мають package-private доступ. Зовнішній код використовує публічний фасад `RestaurantUtils`.

## Структура проєкту

```text
src/
├── main/java/ua/restaurant/
│   ├── Main.java
│   ├── model/
│   │   ├── Customer.java
│   │   ├── Reservation.java
│   │   ├── ReservationStatus.java
│   │   ├── RestaurantOrder.java
│   │   ├── RestaurantTable.java
│   │   └── TableZone.java
│   └── util/
│       ├── FormatHelper.java
│       ├── RestaurantUtils.java
│       └── ValidationHelper.java
└── verification/java/ua/restaurant/
    └── DomainVerification.java
```

## Збірка, перевірка та запуск

Потрібен **JDK 21**. У PowerShell у корені проєкту виконайте:

```powershell
.\gradlew.bat clean build
.\gradlew.bat run
```

`build` компілює код з `-Xlint:all` і `-Werror`, а також запускає самодостатні перевірки через задачу `verifyDomain`. Перевірки окремо можна запустити так:

```powershell
.\gradlew.bat verifyDomain
```

У Linux/macOS використовуйте `./gradlew` замість `gradlew.bat`.

## Використання AI

Опис використання AI, основних рішень і перевірок наведено у файлі [AI.md](AI.md).
