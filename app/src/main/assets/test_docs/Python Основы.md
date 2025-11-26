# Python Основы

## Введение в Python
Python - это высокоуровневый интерпретируемый язык программирования общего назначения. Python известен своей простотой и читаемостью кода, что делает его популярным выбором для начинающих программистов и опытных разработчиков.

## Переменные и типы данных

### Переменные
В Python переменные создаются простым присваиванием:

```python
name = "Python"
age = 30
is_active = True
```

### Типы данных
Python имеет динамическую типизацию:

```python
# Числовые типы
x = 10          # int
y = 3.14        # float
z = 5 + 3j      # complex

# Строки
text = "Hello, World!"
multiline = """Это
многострочная
строка"""

# Списки
numbers = [1, 2, 3, 4, 5]
mixed = [1, "two", 3.0, True]

# Словари
person = {
    "name": "Alice",
    "age": 30,
    "city": "Moscow"
}

# Кортежи
coordinates = (10, 20)

# Множества
unique_numbers = {1, 2, 3, 4, 5}
```

## Функции

### Определение функций
```python
def greet(name):
    return f"Hello, {name}!"

def add(a, b):
    return a + b

# Функция с параметрами по умолчанию
def power(x, n=2):
    return x ** n

# Функция с переменным количеством аргументов
def sum_all(*args):
    return sum(args)

# Функция с именованными аргументами
def create_user(name, age, email=None):
    return {"name": name, "age": age, "email": email}
```

### Lambda функции
```python
square = lambda x: x ** 2
add = lambda a, b: a + b

# Использование с map, filter, reduce
numbers = [1, 2, 3, 4, 5]
squared = list(map(lambda x: x ** 2, numbers))
evens = list(filter(lambda x: x % 2 == 0, numbers))
```

## Классы и объекты

### Определение классов
```python
class Person:
    def __init__(self, name, age):
        self.name = name
        self.age = age
    
    def introduce(self):
        return f"Hi, I'm {self.name} and I'm {self.age} years old"
    
    def have_birthday(self):
        self.age += 1

# Создание объекта
person = Person("Alice", 30)
print(person.introduce())
person.have_birthday()
```

### Наследование
```python
class Animal:
    def __init__(self, name):
        self.name = name
    
    def speak(self):
        raise NotImplementedError

class Dog(Animal):
    def speak(self):
        return f"{self.name} says Woof!"

class Cat(Animal):
    def speak(self):
        return f"{self.name} says Meow!"
```

## Работа с файлами

### Чтение файлов
```python
# Чтение всего файла
with open("file.txt", "r") as f:
    content = f.read()

# Чтение построчно
with open("file.txt", "r") as f:
    for line in f:
        print(line.strip())

# Чтение всех строк
with open("file.txt", "r") as f:
    lines = f.readlines()
```

### Запись в файлы
```python
# Запись в файл
with open("output.txt", "w") as f:
    f.write("Hello, World!")

# Добавление в файл
with open("log.txt", "a") as f:
    f.write("New log entry\n")
```

## Работа с данными

### Списки (Lists)
```python
# Создание списка
numbers = [1, 2, 3, 4, 5]

# Добавление элементов
numbers.append(6)
numbers.insert(0, 0)
numbers.extend([7, 8, 9])

# Удаление элементов
numbers.remove(5)
del numbers[0]
popped = numbers.pop()

# Срезы
first_three = numbers[:3]
last_two = numbers[-2:]
middle = numbers[1:4]

# List comprehension
squares = [x ** 2 for x in range(10)]
evens = [x for x in range(20) if x % 2 == 0]
```

### Словари (Dictionaries)
```python
# Создание словаря
person = {"name": "Alice", "age": 30}

# Доступ к значениям
name = person["name"]
age = person.get("age", 0)  # С значением по умолчанию

# Добавление/изменение
person["city"] = "Moscow"
person["age"] = 31

# Итерация
for key, value in person.items():
    print(f"{key}: {value}")

# Dictionary comprehension
squares = {x: x ** 2 for x in range(10)}
```

## Модули и пакеты

### Импорт модулей
```python
import math
from math import sqrt, pi
import numpy as np
from datetime import datetime, timedelta

# Использование
result = math.sqrt(16)
area = pi * 5 ** 2
```

### Создание модулей
```python
# mymodule.py
def greet(name):
    return f"Hello, {name}!"

class Calculator:
    def add(self, a, b):
        return a + b

# Использование
import mymodule
mymodule.greet("Alice")
calc = mymodule.Calculator()
```

## Обработка исключений

### Try-except
```python
try:
    result = 10 / 0
except ZeroDivisionError:
    print("Division by zero!")
except Exception as e:
    print(f"An error occurred: {e}")
else:
    print("No errors occurred")
finally:
    print("This always executes")
```

### Создание исключений
```python
def validate_age(age):
    if age < 0:
        raise ValueError("Age cannot be negative")
    if age > 150:
        raise ValueError("Age seems unrealistic")
    return age

try:
    validate_age(-5)
except ValueError as e:
    print(e)
```

## Работа с библиотеками

### NumPy
```python
import numpy as np

# Создание массивов
arr = np.array([1, 2, 3, 4, 5])
matrix = np.array([[1, 2], [3, 4]])

# Операции
result = arr * 2
sum_all = arr.sum()
mean = arr.mean()
```

### Pandas
```python
import pandas as pd

# Создание DataFrame
data = {
    "name": ["Alice", "Bob", "Charlie"],
    "age": [25, 30, 35],
    "city": ["Moscow", "SPB", "Kazan"]
}
df = pd.DataFrame(data)

# Операции
filtered = df[df["age"] > 28]
grouped = df.groupby("city")["age"].mean()
```

## Веб-разработка

### Flask
```python
from flask import Flask, render_template, request

app = Flask(__name__)

@app.route("/")
def home():
    return "Hello, World!"

@app.route("/user/<name>")
def user(name):
    return f"Hello, {name}!"

if __name__ == "__main__":
    app.run(debug=True)
```

## Заключение
Python - это мощный и универсальный язык программирования, который используется в различных областях: веб-разработка, наука о данных, машинное обучение, автоматизация и многое другое. Его простота и богатая экосистема библиотек делают его отличным выбором для многих проектов.

