"""Проверка JMS в локальном окружении Compose с Mailpit."""
import json
import subprocess
import time
from urllib.request import urlopen
from uuid import uuid4

from rest import BASE, request


def inbox(path="messages"):
    with urlopen("http://127.0.0.1:8025/api/v1/" + path, timeout=5) as response:
        return json.load(response)


def journal(key):
    result = subprocess.check_output([
        "docker", "compose", "exec", "-T", "db", "psql", "-U", "spring_library_user",
        "-d", "spring_library", "-Atc", f"""
            SELECT row_to_json(c) FROM change_log c
            WHERE details::text LIKE '%{key}%' ORDER BY changed_at
        """
    ])
    return [json.loads(line) for line in result.splitlines()]


def check():
    key = uuid4().hex
    initial = inbox()["total"]
    author = request("POST", "/api/authors", 201, {"fullName": key})
    aid = author["id"]
    author_path = f"/api/authors/{aid}"
    book_path = None
    try:
        request("PUT", author_path, 200, {"fullName": key, "country": "Россия"})
        book = request("POST", "/api/books", 201, {"title": key, "authorId": aid})
        bid = book["id"]
        book_path = f"/api/books/{bid}"
        request("DELETE", author_path, 409)
        request("PUT", book_path, 200, {"title": key, "authorId": aid, "pages": 42})
    finally:
        if book_path:
            request("DELETE", book_path, 204)
        request("DELETE", author_path, 204)

    deadline = time.monotonic() + 15
    while time.monotonic() < deadline:
        rows = journal(key)
        if len(rows) >= 6 and inbox()["total"] > initial:
            break
        time.sleep(0.4)
    assert [(r["entity_type"], r["entity_id"], r["operation"]) for r in rows] == [
        ("Author", aid, "INSERT"), ("Author", aid, "UPDATE"), ("Book", bid, "INSERT"),
        ("Book", bid, "UPDATE"), ("Book", bid, "DELETE"), ("Author", aid, "DELETE")
    ], rows
    assert rows[1]["details"]["country"] == "Россия"
    assert rows[4]["details"]["pages"] == 42
    with urlopen(BASE + "/changes", timeout=5) as response:
        assert key in response.read().decode()
    messages = inbox()
    assert messages["total"] == initial + 1
    letter = inbox("message/" + messages["messages"][0]["ID"])
    assert letter["To"][0]["Address"] == "reader@example.test"
    assert key in letter["Text"] and str(rows[2]["event_id"]) in letter["Text"]
    print("OK — 6 записей в журнале, 1 письмо о новой книге, отклонённое удаление без события")


if __name__ == "__main__":
    check()
