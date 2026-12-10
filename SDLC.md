# SDLC — Життєвий цикл розробки «Сінема Хол»

## 1. Етапи розробки (Software Development Life Cycle)

1. **Аналіз вимог і проєктування (до коду):**
   - Створено документ `SDD.md` у гілці `docs/sdd` і влито в `main` до написання бізнес-логіки.
   - Описано функціональні й нефункціональні вимоги, Definition of Done (DoD), дві діаграми Mermaid (`erDiagram`, `sequenceDiagram`) та технічні ризики.
2. **Розробка ядра через TDD (Red -> Green -> Refactor):**
   - `feature/model` — доменна модель (`Screening`, `Ticket`, `Ticket.Builder`).
   - `feature/pricing` — `PricingCalculator` + патерн `Strategy` (`test:` -> `feat:` -> `refactor:`).
   - `feature/storage` — `JsonTicketAdapter` + патерн `Adapter` (`test:` -> `feat:` -> `refactor:`).
   - `feature/booking` — `BookingService` (`test:` -> `feat:` -> `refactor:`).
3. **Реалізація графічного веб-інтерфейсу для Chrome:**
   - `feature/web-ui` — вбудований HTTP-сервер (`WebServer`, `Main`) та інтерфейс `index.html`.
   - `feature/cinema-hall-update` — кінозал на 60 місць (`A1–F10`), поле телефону та 8 актуальних фільмів 2026 року.
   - `feature/multi-seat-booking` і `fix/multi-seat-buy-and-ui` — вибір, бронювання й миттєва купівля кількох місць.
4. **Тестування та верифікація:**
   - 17 автоматичних тестів JUnit 5 (модель, тарифи, JSON-сховище, сервіс бронювання, HTTP-ендпоінти).
   - Перевірка збірки командами `mvn test` і `mvn clean package`.
5. **Документування та реліз:**
   - Оформлено `README.md`, `SDD.md`, `SDLC.md`, `.env.example` і `.gitignore`.
   - Усі гілки влито в `main` через `git merge --no-ff`.

---

## 2. Правила Git Flow

- Основна стабільна гілка: `main`.
- Нові можливості розробляються в окремих гілках `feature/*`, виправлення — у `fix/*`, документація — у `docs/*`.
- Історія комітів дотримується зрозумілих префіксів: `chore:`, `docs:`, `test:`, `feat:`, `refactor:`, `fix:`, `merge:`.
