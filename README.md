# ПЗ-2 — Генератор PDF-звітів з email-розсилкою

Готовий Spring Boot проєкт для IntelliJ IDEA. Дані зберігаються в пам'яті, тому для запуску не потрібна база даних.

## Що виконано

1. REST API для продажів:
   - `GET /sales` — список продажів;
   - `GET /sales?region=...` — фільтр за регіоном;
   - `GET /sales?manager=...` — фільтр за менеджером;
   - `POST /sales` — додавання продажу;
   - DTO + Bean Validation;
   - централізована обробка помилок.
2. PDF:
   - `GET /reports/sales.pdf?month=YYYY-MM`;
   - заголовок і період;
   - таблиця продажів;
   - підсумки за регіонами та менеджерами;
   - діаграма обсягів за регіонами;
   - кирилиця через вбудований `DejaVuSans.ttf`;
   - номер сторінки.
3. Email:
   - `POST /reports/email` генерує PDF і відправляє його вкладенням;
   - підтримується список одержувачів.
4. Scheduler:
   - `@Scheduled` запускається 1-го числа о 08:00;
   - формується звіт за попередній місяць;
   - одержувачі беруться з `REPORT_RECIPIENTS`.

## Запуск в IntelliJ IDEA

1. Відкрити папку `student-sales-pdf-report`.
2. Дочекатися завантаження Maven dependencies.
3. Відкрити `SalesReportApplication.java`.
4. Натиснути Run.
5. Відкрити `http://localhost:8080/`.

На головній сторінці одразу мають бути тестові продажі. `[]` там бути не повинно.

## Gmail

Для реальної відправки пошти потрібно задати змінні середовища:

- `MAIL_HOST=smtp.gmail.com`
- `MAIL_PORT=587`
- `MAIL_USERNAME=ваша_пошта@gmail.com`
- `MAIL_PASSWORD=пароль_додатка_Google`
- `MAIL_FROM=ваша_пошта@gmail.com`
- `REPORT_RECIPIENTS=одержувач1@example.com,одержувач2@example.com`

Для Gmail використовується App Password, а не звичайний пароль від Google-акаунта.

## Перевірка PDF без email

Відкрити:

`http://localhost:8080/reports/sales.pdf?month=2025-03`

Це не залежить від налаштування SMTP.

## Перевірка email

Спочатку налаштувати SMTP змінними середовища, потім виконати запит з `requests.http`:

```json
POST /reports/email
{
  "month": "2025-03",
  "recipients": ["ваша_пошта@example.com"]
}
```

## Важливо про дані

Проєкт навмисно не використовує БД: початкові продажі створюються в `SaleRepository`. Це відповідає умові про роботу з даними в пам'яті та дозволяє запустити проєкт без PostgreSQL/MySQL.
