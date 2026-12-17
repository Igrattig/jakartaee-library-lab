"""Сквозная проверка REST API запущенного приложения на порту 8084."""
import json
import xml.etree.ElementTree as ET
from urllib.error import HTTPError
from urllib.request import Request, urlopen
from uuid import uuid4

BASE = "http://127.0.0.1:8084"


def request(method, path, status=200, body=None, output="json"):
    headers = {"Accept": "application/" + output}
    data = None
    if isinstance(body, dict):
        data = json.dumps(body, ensure_ascii=False).encode()
        headers["Content-Type"] = "application/json"
    elif isinstance(body, str):
        data = body.encode()
        headers["Content-Type"] = "application/xml"
    try:
        response = urlopen(Request(BASE + path, data, headers, method=method), timeout=10)
    except HTTPError as error:
        response = error
    with response:
        raw = response.read()
        assert response.status == status, (method, path, response.status, raw)
        if status == 204:
            assert raw == b""
            return
        assert response.headers.get_content_type() == "application/" + output
        if output == "xml":
            assert raw.startswith(b'<?xml-stylesheet type="text/xsl" href="/library.xsl"?>')
            result = ET.fromstring(raw)
        else:
            result = json.loads(raw)
        if status == 201:
            record_id = result.findtext("id") if output == "xml" else result["id"]
            assert response.headers["Location"] == f"{path}/{record_id}"
        return result


def check():
    with urlopen(BASE + "/library.xsl", timeout=10) as response:
        assert ET.parse(response).getroot().tag == "{http://www.w3.org/1999/XSL/Transform}stylesheet"
    name = "Автор " + uuid4().hex
    author_path = book_path = None
    try:
        request("POST", "/api/authors", 400, {"fullName": " "})
        request("POST", "/api/books", 400, "<book>", "xml")
        request("POST", "/api/books", 400, "<book><title>Без автора</title></book>", "xml")
        author = request("POST", "/api/authors", 201, {"fullName": name}, "xml")
        aid = author.findtext("id")
        author_path = "/api/authors/" + aid
        assert request("GET", author_path)["fullName"] == name
        assert request("GET", "/api/authors", output="xml").find(f"author[id='{aid}']") is not None
        updated = request("PUT", author_path, 200,
                          f"<author><fullName>{name}</fullName><birthYear>1980</birthYear></author>")
        assert updated["birthYear"] == 1980
        assert request("GET", author_path, output="xml").findtext("birthYear") == "1980"
        assert request("GET", author_path + "/books")["books"] == []

        book = request("POST", "/api/books", 201,
                       f"<book><title>А &amp; Б</title><authorId>{aid}</authorId></book>")
        book_path = "/api/books/" + str(book["id"])
        assert book["title"] == "А & Б"
        assert request("GET", author_path + "/books")["books"] == [book]
        assert book in request("GET", "/api/books")["books"]
        assert request("DELETE", author_path, 409, output="xml").tag == "error"
        book.update(title="Издание II", pages=125)
        request("PUT", book_path, 200, book, "xml")
        assert request("GET", book_path) == book
        assert request("GET", book_path, output="xml").findtext("pages") == "125"
        request("DELETE", book_path, 204)
        request("GET", book_path, 404)
        book_path = None
        request("DELETE", author_path, 204, output="xml")
        request("GET", author_path, 404, output="xml")
        author_path = None
        print("OK — REST, JSON, XML, XSL, связь авторов и книг, ошибки 400/404/409")
    finally:
        for path in (book_path, author_path):
            if path:
                request("DELETE", path, 204)


if __name__ == "__main__":
    check()
