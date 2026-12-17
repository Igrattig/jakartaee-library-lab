"""Сквозная проверка запущенной лабораторной. Нужен только Python 3."""
import re
from http.cookiejar import CookieJar
from urllib.parse import urlencode
from urllib.request import build_opener, HTTPCookieProcessor
from uuid import uuid4

client = build_opener(HTTPCookieProcessor(CookieJar()))


def page(path, fields=None):
    data = None if fields is None else urlencode(fields).encode()
    with client.open("http://127.0.0.1:8083" + path, data, timeout=10) as response:
        return response.read().decode()


def record_id(html, value):
    row = next(row for row in html.split("</tr>") if f">{value}</td>" in row)
    return re.search(r"/(\d+)/edit", row).group(1)


def check():
    key = uuid4().hex
    name = "Автор " + key
    title = "Книга " + key
    authors = []
    book = None
    try:
        assert "Каталог библиотеки" in page("/")
        assert 'name="fullName"' in page("/authors/new")
        assert 'name="author.id"' in page("/books/new")
        assert "Укажите ФИО автора" in page("/authors/new", {"fullName": " "})
        invalid = page("/books/new", {"title": "", "author.id": "", "pages": 0})
        assert "Укажите название книги" in invalid
        assert "Количество страниц должно быть больше нуля" in invalid
        assert 'class="field-error">Выберите автора' in invalid

        for suffix in (" А", " Б"):
            html = page("/authors/new", {"fullName": name + suffix})
            authors.append(record_id(html, name + suffix))
        first, second = authors
        assert name in page(f"/authors/{first}/edit")
        assert name in page(f"/authors/{first}/edit", {"fullName": name, "birthYear": 1980})
        assert 'value="1980"' in page(f"/authors/{first}/edit")

        html = page("/books/new", {"title": title, "author.id": first})
        book = record_id(html, title)
        assert "Нельзя удалить автора" in page(f"/authors/{first}/delete", {})
        assert title in page(f"/books/{book}/edit")
        html = page(f"/books/{book}/edit", {"title": title + " II", "author.id": second})
        assert record_id(html, title + " II") == book
        assert f'value="{second}" selected' in page(f"/books/{book}/edit")
        assert f">{name}</td>" not in page(f"/authors/{first}/delete", {})
        authors.remove(first)
        assert title not in page(f"/books/{book}/delete", {})
        book = None
        assert key not in page(f"/authors/{second}/delete", {})
        authors.remove(second)
        print("OK — формы, валидация, CRUD, запрет удаления автора и смена автора")
    finally:
        if book:
            page(f"/books/{book}/delete", {})
        for author in authors:
            page(f"/authors/{author}/delete", {})


if __name__ == "__main__":
    check()
