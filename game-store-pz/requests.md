# Перевірка API магазину ігор

У папці `game-store-pz` запустіть сервер командою `.\mvnw.cmd spring-boot:run` з Java 21.
В IntelliJ IDEA можна запустити клас `GameStoreApplication`.

У другому вікні PowerShell виконайте запити.

```powershell
curl.exe -i http://localhost:8080/api/games
curl.exe -i http://localhost:8080/api/games/1
curl.exe -i http://localhost:8080/api/games/999
```

Перший запит повертає `200 OK` і стартові ігри, другий — `200 OK`
і деталі Hollow Knight, третій — `404 Not Found`.

## Фільтр за жанром

```powershell
curl.exe -i "http://localhost:8080/api/games?genre=%D1%80%D0%BE%D0%B3%D0%BB%D0%B0%D0%B9%D1%82"
```

Запит надсилає жанр «роглайт» і повертає Hades. Регістр літер у фільтрі не має значення.

## Фільтр за платформою (ПЗ 1.3)

```powershell
curl.exe -i 'http://localhost:8080/api/games?platform=PC'
curl.exe -i 'http://localhost:8080/api/games?platform=Nintendo%20Switch'
```

Фільтр ігнорує регістр і може працювати разом із `genre`. Поле `platform`
необов’язкове у тілі запиту та повертається в деталях гри.

## Створення, оновлення і видалення

Виконайте блок у PowerShell. ID береться з відповіді на створення.

```powershell
$base = 'http://localhost:8080/api/games'
$game = @{
    title = 'Dead Cells'
    studio = 'Motion Twin'
    genre = 'Roguelite'
    price = 429.00
    releaseYear = 2018
    platform = 'PC'
    description = 'Explore a cursed island.'
}
# POST: 201 Created. Статус виводиться в консоль, тіло містить створений ID.
$response = $game | ConvertTo-Json -Compress | curl.exe -sS --fail -w '%{stderr}HTTP %{http_code}\n' -H 'Content-Type: application/json' --data-binary '@-' $base
if ($LASTEXITCODE -ne 0) { throw 'Не вдалося створити гру.' }
$id = ($response | ConvertFrom-Json).id
# PUT: 200 OK і оновлені деталі.
$game.price = 399.00
$game.description = 'Exploration and combat on a cursed island.'
$game | ConvertTo-Json -Compress | curl.exe -i -X PUT -H 'Content-Type: application/json' --data-binary '@-' "$base/$id"

# POST: 400 Bad Request через порожню назву і від’ємну ціну.
$invalid = $game.Clone()
$invalid.title = ''
$invalid.price = -1
$invalid | ConvertTo-Json -Compress | curl.exe -i -H 'Content-Type: application/json' --data-binary '@-' $base

# DELETE: 204 No Content. Повторний DELETE: 404 Not Found.
curl.exe -i -X DELETE "$base/$id"
curl.exe -i -X DELETE "$base/$id"
```

Ціни наведено в гривнях.

## Пагінація та SQL-запити (ПЗ 2.3)

```powershell
curl.exe -i 'http://localhost:8080/api/games/page?page=0&size=5&sort=price,desc'
curl.exe -i 'http://localhost:8080/api/games/page?page=1&size=5&sort=price,desc'
curl.exe -i 'http://localhost:8080/api/games/page?platform=PC&sort=title,asc'
curl.exe -i 'http://localhost:8080/api/games/affordable'
curl.exe -i 'http://localhost:8080/api/games/count-by-genre?genre=%D0%A0%D0%BE%D0%B3%D0%BB%D0%B0%D0%B9%D1%82'
```

`/affordable` читає SQL-view і повертає ігри ціною до 350 грн включно.
`/count-by-genre` викликає збережену функцію PostgreSQL.

## Пошук і відгуки (ГЗ 2.4)

У прикладі `1` — ID наявної гри.

```powershell
curl.exe -i 'http://localhost:8080/api/games/search?q=Hollow'
$reviews = 'http://localhost:8080/api/games/1/reviews'
$review = @{ author = 'Ira'; rating = 5; text = 'Great combat' }
$created = $review | ConvertTo-Json -Compress | curl.exe -fsS -H 'Content-Type: application/json' --data-binary '@-' $reviews
if ($LASTEXITCODE -ne 0) { throw 'Не вдалося додати відгук.' }
$reviewId = ($created | ConvertFrom-Json).id
curl.exe -i $reviews
curl.exe -i "$reviews/$reviewId"
$review.rating = 4
$review | ConvertTo-Json -Compress | curl.exe -i -X PUT -H 'Content-Type: application/json' --data-binary '@-' "$reviews/$reviewId"
curl.exe -i -X DELETE "$reviews/$reviewId"
```

## Перевірка запитів каталогу (ПЗ 2.5)

```powershell
curl.exe -i 'http://localhost:8080/api/games/page?page=0&size=5&sort=title,asc'
curl.exe -i 'http://localhost:8080/api/games/page?page=1&size=5&sort=title,asc'
curl.exe -i 'http://localhost:8080/api/games/page?platform=PC&sort=price,desc'
curl.exe -i 'http://localhost:8080/api/games/search?q=Hollow'
curl.exe -i 'http://localhost:8080/api/games/search?q=Hollow%20Knight'
```

## Відгуки та вкладені відповіді (ПЗ 2.6)

У прикладі `1` — ID наявної гри. Для останнього запиту виберіть ID, якого немає в каталозі.

```powershell
$reviews = 'http://localhost:8080/api/games/1/reviews'
$review = @{ author = 'Ira'; rating = 5; text = 'Great combat' }
$created = $review | ConvertTo-Json -Compress | curl.exe -fsS -H 'Content-Type: application/json' --data-binary '@-' $reviews
if ($LASTEXITCODE -ne 0) { throw 'Не вдалося додати відгук.' }
$reviewId = ($created | ConvertFrom-Json).id
$reply = @{ author = 'Alex'; text = 'Agreed' }
$reply | ConvertTo-Json -Compress | curl.exe -i -H 'Content-Type: application/json' --data-binary '@-' "$reviews/$reviewId/replies"
curl.exe -i $reviews
curl.exe -i "${reviews}?replyAuthor=Alex"
$review | ConvertTo-Json -Compress | curl.exe -i -H 'Content-Type: application/json' --data-binary '@-' 'http://localhost:8080/api/games/999999/reviews'
$review.text = ''
$review | ConvertTo-Json -Compress | curl.exe -i -H 'Content-Type: application/json' --data-binary '@-' $reviews
```

## Пошук OpenSearch (ГЗ 3.1)

Після запуску застосунку з `OPENSEARCH_ENABLED=true`:

```powershell
curl.exe -fsS 'http://localhost:9200/_cluster/health'
curl.exe -fsS 'http://localhost:9200/games/_count'
curl.exe -fsS 'http://localhost:8080/api/games/search?mode=opensearch&q=Hollow'
curl.exe -G -fsS 'http://localhost:8080/api/games/search' --data-urlencode 'mode=opensearch' --data-urlencode 'q=підземного'
```
