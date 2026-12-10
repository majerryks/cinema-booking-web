# Software Design Document (SDD) — Автокінотеатр «Ретро Екран»

## 1. Опис проєкту

Веб-додаток на Java 21 (вбудований локальний HTTP-сервер + інтерфейс у браузері Google Chrome) для бронювання паркомісць на кінопокази просто неба.

---

## 2. Функціональні вимоги

1. **FR-1 — Вибір сеансу:** користувач бачить список доступних кінопоказів (назва фільму, дата/час, FM-частота звуку, базова ціна) і може перемикатися між ними.
2. **FR-2 — Візуальна карта паркомісць:** на сторінці в браузері відображається сітка паркомісць (`A1–C6`) з кольоровим позначенням статусу: вільне, обране, заброньоване або оплачене.
3. **FR-3 — Бронювання паркомісця:** користувач обирає вільне паркомісце, вводить ім'я (обов'язково), номер авто, тариф, опцію попкорну та промокод, після чого створюється квиток у статусі `RESERVED`.
4. **FR-4 — Розрахунок вартості в реальному часі:** при зміні тарифу, попкорну або промокоду ціна на сторінці оновлюється автоматично.
5. **FR-5 — Оплата та скасування квитка:** можна перевести квиток зі статусу `RESERVED` у `PAID` або скасувати бронювання (`CANCELLED`), після чого паркомісце знову стає вільним.
6. **FR-6 — Збереження даних і завантаження квитка:** усі бронювання автоматично зберігаються у файл `data/tickets.json` та відновлюються після перезапуску; будь-який квиток можна завантажити з браузера у вигляді текстового файлу `.txt`.

---

## 3. Нефункціональні вимоги

1. **NFR-1 — Швидкість відповіді:** обробка запиту бронювання локальним HTTP-сервером та оновлення інтерфейсу в Chrome триває **≤ 150 мс**.
2. **NFR-2 — Швидкість роботи з файлом:** запис і зчитування до **500 квитків** у `data/tickets.json` займає **≤ 50 мс**.
3. **NFR-3 — Масштабування сітки:** сторінка коректно відображає схему до **200 паркомісць** без затримок промальовування понад **16 мс**.

---

## 4. Definition of Done (DoD) для FR-3 («Бронювання паркомісця»)

Вимога вважається виконаною, коли:
- [ ] Створення квитка виконується через `Ticket.Builder` із перевіркою імені, номера місця та ціни.
- [ ] `BookingService.book(...)` не дозволяє двічі забронювати одне й те саме активне паркомісце на один сеанс.
- [ ] Написано JUnit 5 тести (цикл Red -> Green -> Refactor) на межові місця (`A1`, `C6`), `null`, порожнє ім'я та подвійне бронювання.
- [ ] Новий квиток автоматично зберігається у `data/tickets.json` і залишається після перезапуску сервера.
- [ ] У браузері Chrome місце одразу змінює колір на «Заброньовано» і з'являється в таблиці бронювань.

---

## 5. Діаграми (Mermaid)

### 5.1. Модель даних (`erDiagram`)

```mermaid
erDiagram
    SCREENING ||--o{ TICKET : "має"
    TARIFF ||--o{ TICKET : "визначає ціну"

    SCREENING {
        string id PK
        string title
        string dateTime
        string fmFrequency
        double basePrice
        int rows
        int baysPerRow
    }

    TARIFF {
        string type PK "STANDARD | STUDENT | VIP"
        double multiplier
    }

    TICKET {
        string id PK
        string screeningId FK
        string bayCode
        string customerName
        string carPlate
        string tariffType FK
        boolean popcorn
        string promoCode
        double totalPrice
        string status "RESERVED | PAID | CANCELLED"
    }
```

### 5.2. Головний сценарій бронювання (`sequenceDiagram`)

```mermaid
sequenceDiagram
    actor User as Користувач (Chrome)
    participant Web as WebServer
    participant Calc as PricingCalculator
    participant Service as BookingService
    participant Repo as JsonTicketAdapter

    User->>Web: POST /api/bookings (сеанс, місце A1, ім'я, тариф)
    Web->>Service: book(...)
    Service->>Repo: findActive(screeningId, "A1")
    Repo-->>Service: Optional.empty() (місце вільне)
    Service->>Calc: calculate(basePrice, tariff, popcorn, promoCode)
    Calc-->>Service: totalPrice
    Service->>Service: Створює Ticket через Ticket.Builder
    Service->>Repo: save(ticket)
    Repo-->>Service: збережено в tickets.json
    Service-->>Web: Ticket (RESERVED)
    Web-->>User: JSON відповідь -> оновлення карти місць у браузері
```

---

## 6. Ризики та як ми їх вирішуємо

1. **Подвійне бронювання одного місця:** `BookingService.book(...)` є `synchronized` і перед збереженням перевіряє, чи немає активного квитка на цю пару `(screeningId, bayCode)`.
2. **Відсутній або пошкоджений файл `tickets.json`:** якщо файлу ще немає при старті, `JsonTicketAdapter` повертає порожній список і створює папку автоматично; якщо файл пошкоджено, кидається зрозумілий `IllegalStateException`.
3. **Некоректний ввід даних (`null`, порожнє ім'я, неіснуюче місце `Z9`, від'ємна знижка):** усі вхідні дані перевіряються в `Ticket.Builder`, `PricingCalculator` та `BookingService`, а веб-інтерфейс показує користувачу зрозуміле повідомлення про помилку.
