"""Сквозной тест «Библиотеки» через настоящие формы Jakarta Faces (только стандартная библиотека Python).

Запуск:  python3 tests/e2e.py https://library.108-165-184-144.sslip.io:8445/library/
Тест рассчитан на исходные данные (7 авторов, 11 книг) и меняет их, поэтому после него: ./reset-data.sh
Локально с доступом к БД (psql на хосте) можно задать PGPORT — тогда добавятся проверки прямо в базе.
"""
import html
import http.cookiejar
import re
import sys
import urllib.parse
import urllib.request
from html.parser import HTMLParser

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080/library/"
jar = http.cookiejar.CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar))
failures = []


def check(cond, label):
    print(("  OK   " if cond else "  FAIL ") + label)
    if not cond:
        failures.append(label)


def get(path):
    with opener.open(urllib.parse.urljoin(BASE, path)) as r:
        return r.geturl(), r.read().decode("utf-8")


def post(action, data):
    body = urllib.parse.urlencode(data).encode("utf-8")
    req = urllib.request.Request(urllib.parse.urljoin(BASE, action), data=body,
                                 headers={"Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"})
    with opener.open(req) as r:   # follows the post-redirect-get automatically
        return r.geturl(), r.read().decode("utf-8")


class FormParser(HTMLParser):
    """Collects forms: action, fields, submit buttons, and table rows (text + buttons)."""

    def __init__(self):
        super().__init__()
        self.forms = {}
        self.cur = None
        self.rows = []
        self.row = None
        self.select = None

    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if tag == "form":
            self.cur = {"action": a.get("action"), "fields": {}, "buttons": {}}
            self.forms[a.get("id")] = self.cur
        elif self.cur is not None and tag == "input":
            t = a.get("type", "text")
            if t == "submit":
                self.cur["buttons"][a.get("name")] = a.get("value")
                if self.row is not None:
                    self.row["buttons"][a.get("value")] = a.get("name")
            else:
                self.cur["fields"][a.get("name")] = a.get("value") or ""
        elif self.cur is not None and tag == "select":
            self.select = a.get("name")
            self.cur["fields"][self.select] = ""
        elif self.select and tag == "option" and "selected" in a:
            self.cur["fields"][self.select] = a.get("value")
        elif tag == "tr":
            self.row = {"text": "", "buttons": {}}
        if self.row is not None and tag == "a" and a.get("href"):
            self.row.setdefault("links", []).append(a["href"])

    def handle_endtag(self, tag):
        if tag == "form":
            self.cur = None
        elif tag == "select":
            self.select = None
        elif tag == "tr" and self.row is not None:
            self.rows.append(self.row)
            self.row = None

    def handle_data(self, data):
        if self.row is not None:
            self.row["text"] += data


def parse(page):
    p = FormParser()
    p.feed(page)
    return p


def messages(page):
    return [html.unescape(re.sub(r"<[^>]+>", "", m)).strip()
            for m in re.findall(r'<li class="msg [^"]+">(.*?)</li>', page, re.S)]


def field_errors(page):
    return [html.unescape(m).strip() for m in re.findall(r'<span[^>]*class="field-error"[^>]*>(.*?)</span>', page, re.S)]


def submit_form(page_url, page, form_id, values, button_suffix=":save"):
    p = parse(page)
    f = p.forms[form_id]
    data = dict(f["fields"])
    for k, v in values.items():
        data[f"{form_id}:{k}"] = v
    btn = next(n for n in f["buttons"] if n.endswith(button_suffix))
    data[btn] = f["buttons"][btn]
    return post(f["action"], data)


def click_row_button(list_path, form_id, row_text, button_value):
    url, page = get(list_path)
    p = parse(page)
    row = next(r for r in p.rows if row_text in r["text"])
    f = p.forms[form_id]
    data = dict(f["fields"])
    data[row["buttons"][button_value]] = button_value
    return post(f["action"], data)


def row_for(page, text):
    return next((r for r in parse(page).rows if text in r["text"]), None)


print("1. Pages render")
url, page = get("")
check("Как устроено приложение" in page and "<!DOCTYPE html>" in page[:200], "index.xhtml (welcome file) renders, DOCTYPE first")
url, page = get("authors.xhtml")
check(page.count("<tr") == 8, f"authors table: 7 authors + header (found {page.count('<tr') - 1})")
r = row_for(page, "Пушкин")
check(r is not None and re.search(r"1799\s*2", " ".join(r["text"].split())) is not None, "Пушкин: year 1799, 2 books")
check(row_for(page, "Оруэлл") is not None and " 0 " in " " + " ".join(row_for(page, "Оруэлл")["text"].split()) + " ", "Оруэлл: 0 books")
url, page = get("books.xhtml")
check(page.count("<tr") == 12, f"books table: 11 books + header (found {page.count('<tr') - 1})")
check("451° по Фаренгейту" in page and "Рэй Брэдбери" in page, "book with author name shown")
check("css/style.css" in page or "style.css" in page, "stylesheet linked")

print("2. Author validation")
url, page = get("author-form.xhtml")
check("Новый автор" in page, "empty form shows 'Новый автор'")
url, page = submit_form(url, page, "form", {"fullName": "", "country": "", "birthYear": "abc"})
errs = field_errors(page)
check("Укажите ФИО автора" in errs, f"required full name message ({errs})")
check("Год рождения — целое число" in errs, "converter message for birth year")
url, page = submit_form(url, page, "form", {"fullName": "Тест", "country": "", "birthYear": "500"})
check("Год рождения — от 1000 до 2100" in field_errors(page), f"range message ({field_errors(page)})")

print("3. Create author (Cyrillic, empty country -> NULL)")
url, page = submit_form(url, page, "form", {"fullName": "Иван Сергеевич Тургенев", "country": "", "birthYear": "1818"})
check(url.endswith("authors.xhtml"), f"redirected to list ({url})")
check(any("Тургенев» добавлен" in m for m in messages(page)), f"flash message after redirect ({messages(page)})")
r = row_for(page, "Тургенев")
check(r is not None, "new author in table")
new_author_id = re.search(r"id=(\d+)", next(l for l in r["links"] if "author-form" in l)).group(1)
url, page = get("authors.xhtml")
check(not messages(page), "flash message not repeated on next request")
import os, subprocess
if os.environ.get("PGPORT"):
    out = subprocess.run(["psql", "-h", "127.0.0.1", "-U", "library_user", "-d", "library", "-tAc",
                          f"SELECT coalesce(country, '<NULL>') FROM author WHERE id = {new_author_id}"],
                         capture_output=True, text=True, env={**os.environ, "PGPASSWORD": "library_pass"}).stdout.strip()
    check(out == "<NULL>", f"empty country stored as NULL in DB (got {out!r})")

print("4. Edit author")
url, page = get(f"author-form.xhtml?id={new_author_id}")
check("Редактирование автора" in page and "Иван Сергеевич Тургенев" in page, "edit form prefilled")
url, page = submit_form(url, page, "form", {"fullName": "И. С. Тургенев", "country": "Российская империя", "birthYear": "1818"})
check("Изменения сохранены" in messages(page) and row_for(page, "И. С. Тургенев") is not None, "author updated")
url, page = get("author-form.xhtml?id=99999")
check(url.endswith("authors.xhtml") and any("не найден" in m for m in messages(page)), "unknown id -> redirect with message")

print("5. Delete author: business rule")
url, page = click_row_button("authors.xhtml", "authors", "Пушкин", "Удалить")
check(any("Нельзя удалить автора «Александр Сергеевич Пушкин»" in m for m in messages(page)), f"refused ({messages(page)})")
check(row_for(page, "Пушкин") is not None, "Пушкин still present")
url, page = click_row_button("authors.xhtml", "authors", "Оруэлл", "Удалить")
check("Автор удалён" in messages(page) and row_for(page, "Оруэлл") is None, "author without books deleted")

print("6. Book create / validate / edit / delete")
url, page = get("book-form.xhtml")
check("— выберите автора —" in page and "И. С. Тургенев" in page, "author dropdown filled")
url, page = submit_form(url, page, "form", {"title": "", "author": "", "pages": "0"})
errs = field_errors(page)
check("Укажите название книги" in errs and "Выберите автора" in errs, f"required title/author ({errs})")
check("Количество страниц должно быть больше нуля" in errs, "positive pages")
url, page = submit_form(url, page, "form", {"title": "Отцы и дети", "author": new_author_id, "genre": "роман",
                                            "publishYear": "1862", "pages": "288"})
check(url.endswith("books.xhtml") and any("Отцы и дети» добавлена" in m for m in messages(page)), f"book created ({messages(page)})")
r = row_for(page, "Отцы и дети")
check(r is not None and "И. С. Тургенев" in r["text"], "book row shows its author")
book_id = re.search(r"id=(\d+)", next(l for l in r["links"] if "book-form" in l)).group(1)
url, page = get(f"book-form.xhtml?id={book_id}")
p = parse(page)
check(p.forms["form"]["fields"].get("form:author") == new_author_id, "edit form preselects author")
url, page = submit_form(url, page, "form", {"title": "Отцы и дети (2-е изд.)", "author": "1", "pages": "300"})
r = row_for(page, "Отцы и дети (2-е изд.)")
check(r is not None and "Пушкин" in r["text"], "book updated incl. author change")
url, page = get("authors.xhtml")
r = row_for(page, "Пушкин")
check(re.search(r"1799\s*3", " ".join(r["text"].split())) is not None, "Пушкин now has 3 books")
url, page = click_row_button("books.xhtml", "books", "Отцы и дети (2-е изд.)", "Удалить")
check("Книга удалена" in messages(page) and row_for(page, "Отцы и дети") is None, "book deleted")
url, page = click_row_button("authors.xhtml", "authors", "Тургенев", "Удалить")
check("Автор удалён" in messages(page), "author deleted after its book was removed")

if os.environ.get("PGPORT"):
    print("7. Record deleted while its edit form is open")
    url, page = get("author-form.xhtml")
    url, page = submit_form(url, page, "form", {"fullName": "Временный автор", "country": "", "birthYear": ""})
    tmp_id = re.search(r"id=(\d+)", next(l for l in row_for(page, "Временный автор")["links"] if "author-form" in l)).group(1)
    url, page = get(f"author-form.xhtml?id={tmp_id}")
    subprocess.run(["psql", "-h", "127.0.0.1", "-U", "library_user", "-d", "library", "-qc",
                    f"DELETE FROM author WHERE id = {tmp_id}"], env={**os.environ, "PGPASSWORD": "library_pass"}, check=True)
    url, page = submit_form(url, page, "form", {"fullName": "Временный автор 2"})
    check("author-form.xhtml" in url and "Автор уже удалён — изменения не сохранены" in messages(page),
          f"stays on form with message ({url}, {messages(page)})")
    url, page = get("authors.xhtml")
    check(row_for(page, "Временный") is None, "deleted author was not resurrected by merge")

print()
print("FAILURES:", failures if failures else "none")
sys.exit(1 if failures else 0)
