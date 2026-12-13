"""Publish a fresh five-seat demo and book its first four seats through the API."""
import json
import os
from datetime import datetime, timedelta, timezone
from http.cookiejar import CookieJar
from urllib.request import build_opener, HTTPCookieProcessor, Request

BASE = os.environ.get("API_ORIGIN", "http://127.0.0.1:8080").rstrip("/") + "/api"


def post(client, path, data=None):
    body = json.dumps(data).encode() if data is not None else None
    req = Request(BASE + path, data=body, method="POST",
                  headers={"Content-Type": "application/json", "X-TutorSlot": "1"})
    with client.open(req, timeout=15) as response:
        return json.load(response)


def login(name):
    client = build_opener(HTTPCookieProcessor(CookieJar()))
    post(client, "/auth/login", {"email": name + "@tutorslot.test", "password": "TutorSlot123!"})
    return client


def main():
    now = datetime.now(timezone.utc)
    title = "Java Basics · " + now.strftime("%d %b %H:%M:%S UTC")
    lesson = post(login("mira"), "/classes", {
        "title": title, "topic": "Java", "description": "Practice loops and methods in Java.",
        "startsAt": (now + timedelta(days=1)).isoformat(), "durationMinutes": 60, "capacity": 5
    })
    for name in ("diya", "ishan", "neha", "arjun"):
        post(login(name), f"/classes/{lesson['id']}/bookings")
    print(f"Class {lesson['id']} · {title}. Four of five seats booked.")


if __name__ == "__main__":
    main()
