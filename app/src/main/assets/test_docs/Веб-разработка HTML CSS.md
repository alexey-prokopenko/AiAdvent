# Веб-разработка: HTML и CSS

## Введение
HTML (HyperText Markup Language) и CSS (Cascading Style Sheets) - это фундаментальные технологии для создания веб-страниц. HTML определяет структуру контента, а CSS отвечает за его визуальное представление.

## HTML Основы

### Структура HTML документа
```html
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Моя страница</title>
</head>
<body>
    <h1>Заголовок</h1>
    <p>Параграф текста</p>
</body>
</html>
```

### Основные HTML элементы

#### Заголовки
```html
<h1>Главный заголовок</h1>
<h2>Подзаголовок</h2>
<h3>Меньший заголовок</h3>
```

#### Параграфы и текст
```html
<p>Это параграф текста.</p>
<strong>Жирный текст</strong>
<em>Курсивный текст</em>
<span>Инлайн элемент</span>
```

#### Списки
```html
<!-- Неупорядоченный список -->
<ul>
    <li>Элемент 1</li>
    <li>Элемент 2</li>
    <li>Элемент 3</li>
</ul>

<!-- Упорядоченный список -->
<ol>
    <li>Первый</li>
    <li>Второй</li>
    <li>Третий</li>
</ol>
```

#### Ссылки и изображения
```html
<a href="https://example.com">Ссылка</a>
<a href="#section">Якорная ссылка</a>
<img src="image.jpg" alt="Описание изображения">
```

#### Формы
```html
<form action="/submit" method="POST">
    <label for="name">Имя:</label>
    <input type="text" id="name" name="name" required>
    
    <label for="email">Email:</label>
    <input type="email" id="email" name="email" required>
    
    <label for="message">Сообщение:</label>
    <textarea id="message" name="message" rows="4"></textarea>
    
    <button type="submit">Отправить</button>
</form>
```

### Семантические элементы HTML5
```html
<header>
    <nav>
        <ul>
            <li><a href="/">Главная</a></li>
            <li><a href="/about">О нас</a></li>
        </ul>
    </nav>
</header>

<main>
    <article>
        <h1>Заголовок статьи</h1>
        <p>Содержимое статьи</p>
    </article>
    
    <aside>
        <h2>Боковая панель</h2>
        <p>Дополнительная информация</p>
    </aside>
</main>

<footer>
    <p>&copy; 2024 Мой сайт</p>
</footer>
```

## CSS Основы

### Подключение CSS
```html
<!-- Внешний файл -->
<link rel="stylesheet" href="styles.css">

<!-- Внутри <head> -->
<style>
    body {
        font-family: Arial, sans-serif;
    }
</style>

<!-- Инлайн стили -->
<div style="color: red;">Текст</div>
```

### Селекторы
```css
/* По тегу */
p {
    color: blue;
}

/* По классу */
.button {
    background-color: #007bff;
}

/* По ID */
#header {
    background-color: #333;
}

/* Комбинаторы */
div > p {
    color: red;
}

.container .item {
    margin: 10px;
}

/* Псевдоклассы */
a:hover {
    color: red;
}

button:active {
    transform: scale(0.95);
}
```

### Свойства CSS

#### Цвета и фон
```css
.element {
    color: #ff0000;
    background-color: rgba(0, 0, 0, 0.5);
    background-image: url('image.jpg');
    background-size: cover;
    background-position: center;
}
```

#### Текст
```css
.text {
    font-family: 'Arial', sans-serif;
    font-size: 16px;
    font-weight: bold;
    line-height: 1.5;
    text-align: center;
    text-decoration: underline;
    text-transform: uppercase;
}
```

#### Размеры и отступы
```css
.box {
    width: 300px;
    height: 200px;
    padding: 20px;
    margin: 10px;
    border: 2px solid #000;
    border-radius: 10px;
}
```

#### Flexbox
```css
.container {
    display: flex;
    justify-content: center;
    align-items: center;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 20px;
}

.item {
    flex: 1;
    min-width: 200px;
}
```

#### Grid
```css
.grid-container {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    grid-template-rows: auto;
    gap: 20px;
}

.grid-item {
    grid-column: span 2;
    grid-row: span 1;
}
```

### Медиа-запросы (Responsive Design)
```css
/* Мобильные устройства */
@media (max-width: 768px) {
    .container {
        flex-direction: column;
    }
    
    .sidebar {
        display: none;
    }
}

/* Планшеты */
@media (min-width: 769px) and (max-width: 1024px) {
    .container {
        grid-template-columns: repeat(2, 1fr);
    }
}

/* Десктоп */
@media (min-width: 1025px) {
    .container {
        grid-template-columns: repeat(4, 1fr);
    }
}
```

### Анимации
```css
@keyframes fadeIn {
    from {
        opacity: 0;
    }
    to {
        opacity: 1;
    }
}

.element {
    animation: fadeIn 1s ease-in-out;
}

/* Transition */
.button {
    transition: all 0.3s ease;
}

.button:hover {
    transform: scale(1.1);
    background-color: #0056b3;
}
```

### Переменные CSS
```css
:root {
    --primary-color: #007bff;
    --secondary-color: #6c757d;
    --font-size-base: 16px;
    --spacing-unit: 8px;
}

.element {
    color: var(--primary-color);
    font-size: var(--font-size-base);
    margin: calc(var(--spacing-unit) * 2);
}
```

## JavaScript основы

### Переменные
```javascript
let name = "JavaScript";
const age = 25;
var oldWay = "Не рекомендуется";

// Типы данных
let number = 42;
let string = "Hello";
let boolean = true;
let array = [1, 2, 3];
let object = { name: "John", age: 30 };
```

### Функции
```javascript
function greet(name) {
    return `Hello, ${name}!`;
}

const arrowFunction = (a, b) => a + b;

const asyncFunction = async () => {
    const data = await fetch('/api/data');
    return data.json();
};
```

### DOM манипуляции
```javascript
// Выбор элементов
const element = document.querySelector('.class');
const elements = document.querySelectorAll('.class');

// Изменение контента
element.textContent = "Новый текст";
element.innerHTML = "<strong>HTML</strong>";

// Добавление классов
element.classList.add('active');
element.classList.remove('inactive');
element.classList.toggle('visible');

// События
element.addEventListener('click', (e) => {
    console.log('Clicked!');
});
```

## Заключение
HTML, CSS и JavaScript образуют основу современной веб-разработки. HTML создает структуру, CSS делает её красивой и адаптивной, а JavaScript добавляет интерактивность. Понимание этих технологий необходимо для создания современных веб-приложений.

