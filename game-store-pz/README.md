# Game Store

Каталог ігор на Spring Boot. Потрібна Java 21. Дані зберігаються в пам’яті.

Запуск із папки `game-store-pz` у PowerShell.

```powershell
.\mvnw.cmd spring-boot:run
```

API доступне за адресою `http://localhost:8080/api/games`. У [requests.md](requests.md) є запити для перегляду, фільтрації, додавання, редагування й видалення ігор.

## ПЗ 1.5. Покриття тестами

| Рівень | Сценарії |
| --- | --- |
| Сервіс (Mockito) | Усі операції CRUD, фільтри за жанром і платформою, призначений репозиторієм ID, винятки під час пошуку, оновлення та видалення відсутньої гри. |
| Контролер (`@WebMvcTest`, MockMvc) | Усі п’ять ендпоінтів, передавання фільтрів, статуси `200`, `201`, `204`, JSON помилок `404` та помилки валідації `400` для POST і PUT. |

Сховище, мапер і запуск HTTP-сервера окремо не тестуються. У модульних тестах
репозиторій і мапер підмінено моками, а MockMvc перевіряє HTTP-контракт без
запуску сервера. Пошкоджений синтаксис JSON поза межами перевірок ПЗ 1.5,
де `400` стосується правил валідації полів.

Запуск тестів із папки `game-store-pz` під Java 21.

```powershell
.\mvnw.cmd test
```

## PostgreSQL і Liquibase (ГЗ 2.1, 2.2 та ПЗ 2.3)

Перед запуском застосунку підніміть PostgreSQL з папки `game-store-pz`.

```powershell
docker compose up -d
.\mvnw.cmd spring-boot:run
```

Liquibase створює таблицю `games` і додає 20 ігор двома наборами початкових даних
на чистій БД. Hibernate перевіряє схему в режимі `validate`. Liquibase зберігає
контрольну суму кожного застосованого changeSet у `DATABASECHANGELOG`. Якщо
відредагувати застосований changeSet, перевірка контрольної суми зупинить запуск.
Зміни схеми або даних додаються новим changeSet.

Для локальної перевірки збереження створіть гру через API, перезапустіть
застосунок і прочитайте її за тим самим ID. Перевірити таблицю та список міграцій
можна через psql.

```powershell
docker compose exec postgres psql -U game_store -d game_store -c 'SELECT id, title FROM games ORDER BY id;'
docker compose exec postgres psql -U game_store -d game_store -c 'SELECT id, author FROM databasechangelog ORDER BY orderexecuted;'
```

Для запуску каталогу без БД використайте профіль `inmemory`.

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=inmemory'
```
