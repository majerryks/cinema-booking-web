# Software Design Document (SDD) — Кінотеатр «Сінема Хол»

## 1. Опис проєкту

Веб-додаток на Java 21 (вбудований локальний HTTP-сервер + інтерфейс у браузері Google Chrome) для онлайн-бронювання місць у кінозалі.

---

## 2. Функціональні вимоги

1. **FR-1 — Вибір фільму та сеансу:** користувач бачить актуальну афішу фільмів 2026 року (назва, дата/час, назва залу, базова ціна) і може перемикатися між сеансами.
2. **FR-2 — Візуальна схема залу:** на сторінці в браузері відображається сітка на 60 місць (`A1–F10`) із кольоровим позначенням статусу: вільне, обране, заброньоване або оплачене.
3. **FR-3 — Бронювання місця у залі:** користувач обирає вільне місце, вводить ім'я (обов'язково), номер телефону, тариф, опцію попкорну та промокод, після чого створюється квиток у статусі `RESERVED`.
4. **FR-4 — Розрахунок вартості в реальному часі:** при зміні тарифу, попкорну або промокоду ціна на сторінці оновлюється автоматично.
5. **FR-5 — Оплата та скасування квитка:** можна перевести квиток зі статусу `RESERVED` у `PAID` або скасувати бронювання (`CANCELLED`), після чого місце знову стає вільним.
6. **FR-6 — Збереження даних і завантаження квитка:** усі бронювання автоматично зберігаються у файл `data/tickets.json` та відновлюються після перезапуску; будь-який квиток можна завантажити з браузера у вигляді текстового файлу `.txt`.

---

## 3. Нефункціональні вимоги

1. **NFR-1 — Швидкість відповіді:** обробка запиту бронювання локальним HTTP-сервером та оновлення інтерфейсу в Chrome триває **≤ 150 мс**.
2. **NFR-2 — Швидкість роботи з файлом:** запис і зчитування до **500 квитків** у `data/tickets.json` займає **≤ 50 мс**.
3. **NFR-3 — Масштабування сітки:** сторінка коректно відображає схему залу до **200 місць** без затримок промальовування понад **16 мс**.

---

## 4. Definition of Done (DoD) для FR-3 («Бронювання місця у залі»)

Вимога вважається виконаною, коли:
- [ ] Створення квитка виконується через `Ticket.Builder` із перевіркою імені, номера місця та ціни.
- [ ] `BookingService.book(...)` не дозволяє двічі забронювати одне й те саме активне місце на один сеанс.
- [ ] Написано JUnit 5 тести (цикл Red -> Green -> Refactor) на межові місця (`A1`, `F10`), `null`, порожнє ім'я та подвійне бронювання.
- [ ] Новий квиток автоматично зберігається у `data/tickets.json` і залишається після перезапуску сервера.
- [ ] У браузері Chrome місце одразу змінює колір на «Заброньовано» і з'являється в таблиці бронювань разом із номером телефону.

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
        string hallName
        double basePrice
        int rows
        int seatsPerRow
    }

    TARIFF {
        string type PK "STANDARD | STUDENT | VIP"
        double multiplier
    }

    TICKET {
        string id PK
        string screeningId FK
        string seatCode
        string customerName
        string phoneNumber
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

    User->>Web: POST /api/book (сеанс, місце A1, ім'я, телефон, тариф)
    Web->>Service: book(...)
    Service->>Repo: findActive(screeningId, "A1")
    Repo-->>Service: Optional.empty() (місце вільне)
    Service->>Calc: calculate(basePrice, tariff, popcorn, promoCode)
    Calc-->>Service: totalPrice
    Service->>Service: Створює Ticket через Ticket.Builder
    Service->>Repo: save(ticket)
    Repo-->>Service: збережено в tickets.json
    Service-->>Web: Ticket (RESERVED)
    Web-->>User: JSON відповідь -> оновлення схеми залу у браузері
```

---

## 6. Ризики та як ми їх вирішуємо

1. **Подвійне бронювання одного місця:** `BookingService.book(...)` є `synchronized` і перед збереженням перевіряє, чи немає активного квитка на цю пару `(screeningId, seatCode)`.
2. **Відсутній або пошкоджений файл `tickets.json`:** якщо файлу ще немає при старті, `JsonTicketAdapter` повертає порожній список і створює папку автоматично; якщо файл пошкоджено, кидається зрозумілий `IllegalStateException`.
3. **Некоректний ввід даних (`null`, порожнє ім'я, неіснуюче місце `G1`, від'ємна знижка):** усі вхідні дані перевіряються в `Ticket.Builder`, `PricingCalculator` та `BookingService`, а веб-інтерфейс показує користувачу зрозуміле повідомлення про помилку.
