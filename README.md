# Лабораторна робота №7 — варіант 16
## Servlet та REST API

### Реалізовано

Вбудований сервер Jetty 12 (`jetty-ee10-servlet`) запускається з `Main`. Порт задається ключем `server.port` у `src/main/resources/app.properties`; значення `0` дозволяє ОС вибрати вільний порт, а `ApiServer.port()` повертає фактичний порт. Для сутностей `Student` і `Course` створено окремі сервлети `StudentServlet` та `CourseServlet`, які напряму успадковують `HttpServlet` і отримують репозиторії та `JsonSupport` через конструктор.

### Ендпоінти

| Метод | Шлях | Параметри | Успіх | Можливі помилки |
|---|---|---|---|---|
| GET | `/api/students` | `q`, `from`, `to`, `sort`, `order`, `limit`, `offset` | 200, масив | 400 |
| GET | `/api/students/{studentId}` | — | 200, студент | 404 |
| POST | `/api/students` | JSON-об'єкт | 201, об'єкт і `Location` | 400, 409, 415 |
| PUT | `/api/students/{studentId}` | JSON-об'єкт | 200, оновлений студент | 400, 404, 415 |
| DELETE | `/api/students/{studentId}` | — | 204 без тіла | 404, 405 |
| GET | `/api/students/stats` | — | 200, кількість студентів за доменом email | — |
| GET | `/api/courses` | `q`, `minPrice`, `maxPrice`, `sort`, `order`, `limit`, `offset` | 200, масив | 400 |
| GET | `/api/courses/{courseCode}` | — | 200, курс | 404 |
| POST | `/api/courses` | JSON-об'єкт | 201, об'єкт і `Location` | 400, 409, 415 |
| PUT | `/api/courses/{courseCode}` | JSON-об'єкт | 200, оновлений курс | 400, 404, 415 |
| DELETE | `/api/courses/{courseCode}` | — | 204 без тіла | 404, 405 |
| GET | `/api/courses/stats` | — | 200, кількість курсів за рівнем | — |

Для студентів текстовий фільтр `q` використовує `findByName`, а діапазон дат `from`/`to` — `findByBirthDateBetween`. Для курсів `q` використовує `findByTitle`, а `minPrice`/`maxPrice` — `findByPriceBetween`. Сортування вибирається через `Map<String, Comparator<T>>`, напрямок — через `SortOrder`; після фільтрації застосовується пагінація `limit`/`offset`. Для сортування доступні `studentId`, `name`, `birthDate`, а для курсів — `courseCode`, `title`, `price`.

### JSON і помилки

`MapperFactory` є спільним місцем налаштування Jackson для `FileStorage` та `JsonSupport`: дати передаються рядками ISO, а невідомі поля JSON відхиляються. `JsonSupport.readValid` перевіряє `Content-Type`, читає JSON і запускає той самий Jakarta `Validator`, який використовується `DataLoader` у ЛР6; у відповіді на помилку валідації повертаються всі порушення. Усі відповіді з тілом мають `Content-Type: application/json; charset=UTF-8`.

Невідомі поля в JSON відхиляються з 400, оскільки Jackson налаштований через `FAIL_ON_UNKNOWN_PROPERTIES`. Невідомі параметри query string ігноруються, щоб додаткові параметри клієнта не ламали сумісність API; значення відомих параметрів, які не відповідають формату, повертають 400. Усі помилки мають спільний формат `ApiError`; `violations` заповнюється лише для помилок валідації. Stack trace не передається клієнту, а непередбачена помилка записується в лог фільтром `ErrorHandlingFilter`.

### Паралельність

Операції `add`, `addIfAbsent`, `replace` і `removeByIdentity` у `GenericRepository` синхронізовані, тому перевірка identity та зміна `Map` виконуються як одна атомарна операція відносно інших запитів. Окремі кроки «перевірити, чи є ключ» і «додати» не підходять, бо між ними інший потік міг би вставити той самий ключ; синхронізація гарантує, що з двох одночасних POST лише один створить запис, а другий отримає 409.

### Логування

`LoggingFilter` записує метод, шлях разом із query string, остаточний HTTP-статус і тривалість у мілісекундах. Для 2xx використовується `INFO`, для 4xx — `WARN`, для 5xx — `ERROR`. `ErrorHandlingFilter` перетворює виключення на `ApiError` і записує stack trace лише для непередбачених помилок.

### Запуск

```bash
./gradlew test
./gradlew run
```

Порт і шляхи до вхідних та вихідних файлів задаються тільки в `src/main/resources/app.properties`. `Main` завантажує обидва набори даних через `DataLoader`, виводить підсумки, запускає сервер, а під час завершення JVM зупиняє його та зберігає репозиторії в `output/students-saved.json` і `output/courses-saved.yaml`, не перезаписуючи початкові файли з навмисними помилками. `requests.http` містить приклади запитів для маршрутів і статусів помилок.

### Тести

Інтеграційні тести використовують справжній Jetty на порту `0` і `java.net.http.HttpClient`. Перевіряються колекції, пошук за identity, CRUD, `Location`, валідація, дублікати, битий JSON, Content-Type, 405, сортування, фільтри, пагінація, агрегація, кирилиця та конкурентні POST з однаковою identity.

### Використання AI

Під час виконання ЛР7 ChatGPT використовувався як допоміжний інструмент. Дослівний ключовий промпт наведено у файлі `AI.md` разом з описом конкретних помилок AI щодо обробки `Throwable`, порядку фільтрів `LoggingFilter` та `ErrorHandlingFilter` і потокобезпечності репозиторію.
