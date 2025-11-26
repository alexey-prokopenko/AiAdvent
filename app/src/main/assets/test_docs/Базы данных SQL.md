# Базы данных и SQL

## Введение
SQL (Structured Query Language) - это язык программирования, используемый для управления реляционными базами данных. SQL позволяет создавать, читать, обновлять и удалять данные в базе данных.

## Основные концепции

### Реляционные базы данных
Реляционная база данных хранит данные в таблицах, которые связаны между собой через ключи. Каждая таблица состоит из строк (записей) и столбцов (полей).

### Таблицы и схемы
```sql
-- Создание таблицы
CREATE TABLE users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL,
    age INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Создание таблицы с внешним ключом
CREATE TABLE orders (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    total DECIMAL(10, 2),
    status VARCHAR(20) DEFAULT 'pending',
    FOREIGN KEY (user_id) REFERENCES users(id)
);
```

## Основные SQL операции

### SELECT - выборка данных
```sql
-- Выбор всех данных
SELECT * FROM users;

-- Выбор конкретных столбцов
SELECT username, email FROM users;

-- С условием
SELECT * FROM users WHERE age > 18;

-- Сортировка
SELECT * FROM users ORDER BY created_at DESC;

-- Ограничение количества
SELECT * FROM users LIMIT 10;

-- Пропуск записей
SELECT * FROM users LIMIT 10 OFFSET 20;
```

### WHERE - условия
```sql
-- Простые условия
SELECT * FROM users WHERE age = 25;
SELECT * FROM users WHERE age > 18 AND age < 65;
SELECT * FROM users WHERE city IN ('Moscow', 'SPB', 'Kazan');

-- LIKE для поиска
SELECT * FROM users WHERE username LIKE 'john%';
SELECT * FROM users WHERE email LIKE '%@gmail.com';

-- NULL проверка
SELECT * FROM users WHERE email IS NOT NULL;
```

### JOIN - объединение таблиц
```sql
-- INNER JOIN
SELECT users.username, orders.total
FROM users
INNER JOIN orders ON users.id = orders.user_id;

-- LEFT JOIN
SELECT users.username, orders.total
FROM users
LEFT JOIN orders ON users.id = orders.user_id;

-- RIGHT JOIN
SELECT users.username, orders.total
FROM users
RIGHT JOIN orders ON users.id = orders.user_id;

-- FULL OUTER JOIN (не во всех СУБД)
SELECT users.username, orders.total
FROM users
FULL OUTER JOIN orders ON users.id = orders.user_id;
```

### INSERT - вставка данных
```sql
-- Вставка одной записи
INSERT INTO users (username, email, age)
VALUES ('john_doe', 'john@example.com', 30);

-- Вставка нескольких записей
INSERT INTO users (username, email, age)
VALUES 
    ('alice', 'alice@example.com', 25),
    ('bob', 'bob@example.com', 35);

-- Вставка из другой таблицы
INSERT INTO users (username, email)
SELECT name, email FROM old_users;
```

### UPDATE - обновление данных
```sql
-- Обновление всех записей
UPDATE users SET age = age + 1;

-- Обновление с условием
UPDATE users 
SET email = 'newemail@example.com'
WHERE username = 'john_doe';

-- Обновление нескольких полей
UPDATE users 
SET age = 31, email = 'updated@example.com'
WHERE id = 1;
```

### DELETE - удаление данных
```sql
-- Удаление с условием
DELETE FROM users WHERE id = 1;

-- Удаление всех записей
DELETE FROM users;

-- Безопасное удаление (с проверкой)
DELETE FROM users 
WHERE id = 1 
AND NOT EXISTS (
    SELECT 1 FROM orders WHERE user_id = 1
);
```

## Агрегатные функции

### COUNT, SUM, AVG, MIN, MAX
```sql
-- Подсчет записей
SELECT COUNT(*) FROM users;
SELECT COUNT(DISTINCT city) FROM users;

-- Сумма
SELECT SUM(total) FROM orders;

-- Среднее значение
SELECT AVG(age) FROM users;

-- Минимум и максимум
SELECT MIN(age), MAX(age) FROM users;
```

### GROUP BY
```sql
-- Группировка
SELECT city, COUNT(*) as user_count
FROM users
GROUP BY city;

-- С условием HAVING
SELECT city, COUNT(*) as user_count
FROM users
GROUP BY city
HAVING COUNT(*) > 10;

-- Множественная группировка
SELECT city, status, COUNT(*) as order_count
FROM orders
JOIN users ON orders.user_id = users.id
GROUP BY city, status;
```

## Подзапросы

### Подзапросы в WHERE
```sql
-- Подзапрос возвращает одно значение
SELECT * FROM users
WHERE age > (SELECT AVG(age) FROM users);

-- Подзапрос возвращает список
SELECT * FROM users
WHERE id IN (SELECT user_id FROM orders WHERE total > 1000);

-- EXISTS
SELECT * FROM users
WHERE EXISTS (
    SELECT 1 FROM orders 
    WHERE orders.user_id = users.id
);
```

### Подзапросы в SELECT
```sql
SELECT 
    username,
    (SELECT COUNT(*) FROM orders WHERE orders.user_id = users.id) as order_count
FROM users;
```

## Индексы

### Создание индексов
```sql
-- Простой индекс
CREATE INDEX idx_email ON users(email);

-- Составной индекс
CREATE INDEX idx_city_age ON users(city, age);

-- Уникальный индекс
CREATE UNIQUE INDEX idx_username ON users(username);

-- Удаление индекса
DROP INDEX idx_email ON users;
```

## Транзакции

### Управление транзакциями
```sql
-- Начало транзакции
START TRANSACTION;

-- Операции
INSERT INTO users (username, email) VALUES ('user1', 'user1@example.com');
UPDATE accounts SET balance = balance - 100 WHERE user_id = 1;
UPDATE accounts SET balance = balance + 100 WHERE user_id = 2;

-- Подтверждение
COMMIT;

-- Откат
ROLLBACK;
```

## Представления (Views)

### Создание представлений
```sql
-- Создание представления
CREATE VIEW active_users AS
SELECT username, email, created_at
FROM users
WHERE is_active = 1;

-- Использование представления
SELECT * FROM active_users;

-- Обновление представления
CREATE OR REPLACE VIEW active_users AS
SELECT username, email, created_at, last_login
FROM users
WHERE is_active = 1;
```

## Хранимые процедуры

### Создание процедур
```sql
DELIMITER //
CREATE PROCEDURE GetUserOrders(IN user_id INT)
BEGIN
    SELECT * FROM orders
    WHERE orders.user_id = user_id
    ORDER BY created_at DESC;
END //
DELIMITER ;

-- Вызов процедуры
CALL GetUserOrders(1);
```

## Нормализация

### Первая нормальная форма (1NF)
Каждая ячейка содержит только одно значение, нет повторяющихся групп.

### Вторая нормальная форма (2NF)
Таблица в 1NF, и все неключевые атрибуты полностью зависят от первичного ключа.

### Третья нормальная форма (3NF)
Таблица в 2NF, и нет транзитивных зависимостей между неключевыми атрибутами.

## Заключение
SQL - это мощный язык для работы с реляционными базами данных. Понимание основных операций SELECT, INSERT, UPDATE, DELETE, JOIN, а также концепций индексов, транзакций и нормализации необходимо для эффективной работы с базами данных.

