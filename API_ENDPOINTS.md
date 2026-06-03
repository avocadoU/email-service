# API Endpoints - Email Microservice

## Настройки

### 0. Получить текущие настройки приложения
```
GET /api/settings
```

### 1. Получить настройки email
```
GET /api/settings/email
```

### 2. Получить настройки CRM вебхука
```
GET /api/settings/crm
```

## Статистика и Аналитика

### 1. Получить общую статистику
```
GET /api/emails/stats
```
**Ответ:**
```json
{
  "totalEmails": 150,
  "sentEmails": 145,
  "failedEmails": 3,
  "pendingEmails": 2,
  "successRate": 96.67,
  "generatedAt": "2026-04-07T10:30:45.123456"
}
```

---

### 2. Получить статистику всех менеджеров
```
GET /api/emails/stats/managers
```
**Ответ:**
```json
[
  {
    "managerId": 1,
    "managerName": "Иван Петров",
    "totalEmails": 50,
    "sentEmails": 48,
    "failedEmails": 1,
    "pendingEmails": 1,
    "successRate": 96.0
  },
  {
    "managerId": 2,
    "managerName": "Мария Сидорова",
    "totalEmails": 100,
    "sentEmails": 97,
    "failedEmails": 2,
    "pendingEmails": 1,
    "successRate": 97.0
  }
]
```

---

### 3. Получить статистику конкретного менеджера
```
GET /api/emails/stats/manager/{managerId}
```
**Пример:** `GET /api/emails/stats/manager/1`

**Ответ:**
```json
{
  "managerId": 1,
  "managerName": "Иван Петров",
  "totalEmails": 50,
  "sentEmails": 48,
  "failedEmails": 1,
  "pendingEmails": 1,
  "successRate": 96.0
}
```

---

### 4. Получить статистику за произвольный период
```
GET /api/emails/stats/date-range?from=2026-04-01T00:00:00&to=2026-04-07T23:59:59
```
**Параметры:**
- `from` (required): ISO 8601 дата-время начала периода
- `to` (required): ISO 8601 дата-время конца периода

**Ответ:**
```json
{
  "dateFrom": "2026-04-01T00:00:00",
  "dateTo": "2026-04-07T23:59:59",
  "totalEmails": 145,
  "sentEmails": 140,
  "failedEmails": 3,
  "pendingEmails": 2,
  "successRate": 96.55
}
```

---

### 5. Получить статистику за последние 30 дней
```
GET /api/emails/stats/last-30-days
```
**Ответ:**
```json
{
  "dateFrom": "2026-03-08T10:30:45.123456",
  "dateTo": "2026-04-07T10:30:45.123456",
  "totalEmails": 500,
  "sentEmails": 485,
  "failedEmails": 10,
  "pendingEmails": 5,
  "successRate": 97.0
}
```

---

### 6. Получить статистику за сегодня
```
GET /api/emails/stats/today
```
**Ответ:**
```json
{
  "dateFrom": "2026-04-07T00:00:00",
  "dateTo": "2026-04-07T23:59:59",
  "totalEmails": 25,
  "sentEmails": 24,
  "failedEmails": 0,
  "pendingEmails": 1,
  "successRate": 96.0
}
```

---

## Отправка и управление письмами

### 7. Отправить письмо сразу
```
POST /api/emails/send
Content-Type: application/json

{
  "toEmail": "client@example.com",
  "subject": "Ваша заявка принята",
  "body": "Здравствуйте, Иван!",
  "workspaceId": "default-workspace",
  "managerId": 1,
  "managerName": "Иван Петров"
}
```

---

### 8. Запланировать письмо
```
POST /api/emails/schedule
Content-Type: application/json

{
  "toEmail": "client@example.com",
  "subject": "Напоминание",
  "body": "Это письмо будет отправлено 10 апреля",
  "workspaceId": "default-workspace",
  "scheduledAt": "2026-04-10T14:30:00",
  "managerId": 1,
  "managerName": "Иван Петров"
}
```

---

### 9. Повторить отправку неудачного письма
```
POST /api/emails/{id}/retry
```
**Пример:** `POST /api/emails/123/retry`

---

### 10. Получить письмо по ID
```
GET /api/emails/{id}
```

---

### 11. Получить письма по статусу
```
GET /api/emails?status=SENT&page=0&size=20
```
**Параметры:**
- `status` (required): PENDING, SENT, FAILED, RECEIVED
- `page` (optional): индекс страницы (default: 0)
- `size` (optional): количество элементов (default: 20)

---

### 12. Получить письма менеджера
```
GET /api/emails/manager/{managerId}?page=0&size=20
```

---

## Система меток

### 13. Создать метку
```
POST /api/labels
Content-Type: application/json

{
  "name": "Важные",
  "color": "#FF0000"
}
```

---

### 14. Получить все метки
```
GET /api/labels
```

---

### 15. Добавить метку к письму
```
POST /api/labels/emails/{emailId}/labels/{labelId}
```

---

### 16. Удалить метку из письма
```
DELETE /api/labels/emails/{emailId}/labels/{labelId}
```

---

## Коды ответов

| Код | Значение |
|-----|----------|
| 200 | OK - успешно |
| 201 | Created - ресурс создан |
| 400 | Bad Request - неверный запрос |
| 404 | Not Found - ресурс не найден |
| 500 | Internal Server Error - ошибка сервера |

---

## Примеры статусов письма

- `PENDING` - письмо запланировано на отправку
- `SENT` - письмо успешно отправлено
- `FAILED` - ошибка при отправке
- `RECEIVED` - входящее письмо получено
