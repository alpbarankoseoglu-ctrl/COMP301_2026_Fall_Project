"""Replay the public workflow against a dedicated local demo. Python 3.10+ standard library."""
import concurrent.futures
import json
import os
import secrets
import time
import urllib.error
import urllib.request
from decimal import Decimal, ROUND_HALF_UP

BASE = os.getenv("BASE_URL", "http://127.0.0.1:8080") + "/api/"
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def call(path, method="GET", token="", body=None, expected=200):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        response = opener.open(request, timeout=16)
    except urllib.error.HTTPError as e:
        response = e
    raw = response.read()
    if response.status not in (expected if isinstance(expected, tuple) else (expected,)):
        raise AssertionError(f"{method} {path}: expected {expected}, got {response.status} {raw[:250]}")
    return json.loads(raw) if raw else None


def account():
    data = {"email": secrets.token_hex(8)+"@example.test", "password": secrets.token_hex(12)}
    call("auth/register", "POST", body=data, expected=201)
    return call("auth/login", "POST", body=data)["token"]


def run():
    for _ in range(100):
        try:
            if call("stations") and isinstance(call("reservations/occupied"), list):
                for resource in ["sessions", "bills"]:
                    call(resource, expected=401)
                break
        except (AssertionError, OSError):
            pass
        time.sleep(3)
    else:
        raise RuntimeError("API did not become ready. Inspect the service logs.")
    a, b = account(), account()
    call("reservations", expected=401)
    call("reservations", token="invalid", expected=401)
    call("reservations", "POST", a, {"pointId":-1},400)
    call("reservations", "POST", a, {"pointId":99999},404)
    call("reservations", "POST", a, {"pointId":501},409)
    print("PASS  Sign-up, login, invalid JWT, missing auth, invalid, missing and offline points")
    points = call("stations?connector=CCS2")
    assert points and all(p["connector"]=="CCS2" for p in points)
    busy = call("reservations/occupied")
    point = next(p for p in points if p["online"] and p["id"] not in busy)
    assert call("stations/"+str(point["id"])) == point
    payload = {"pointId":point["id"]}
    temp = call("reservations","POST",a,payload,201)
    path = "reservations/"+temp["id"]
    call(path,"DELETE",b,expected=404)
    assert call(path,"DELETE",a)["status"]=="CANCELLED"
    call("sessions/"+temp["id"]+"/start","POST",a,expected=409)
    print("PASS  Filtering, details, owner-only cancellation and invalid state")
    with concurrent.futures.ThreadPoolExecutor(2) as pool:
        results=list(pool.map(lambda t:call("reservations","POST",t,payload,(201,409)), [a,b]))
    assert sum("id" in r for r in results)==1
    i=next(i for i,r in enumerate(results) if "id" in r)
    owner, other=[a,b][i], [b,a][i]
    booking=results[i]["id"]
    assert point["id"] in call("reservations/occupied")
    print("PASS  Two drivers race for one connector, exactly one succeeds")
    start="sessions/"+booking+"/start"
    call(start,"POST",other,expected=404)
    session=call(start,"POST",owner,expected=201)
    assert call(start,"POST",owner)["id"]==session["id"]
    call("reservations/"+booking,"DELETE",owner,expected=409)
    stop="sessions/"+session["id"]+"/stop"
    call(stop,"PUT",other,expected=404)
    assert not call("bills",token=owner)
    time.sleep(1.2)
    done=call(stop,"PUT",owner)
    assert done["kwh"]>0 and done["status"]=="COMPLETED"
    assert call(stop,"PUT",owner)["kwh"]==done["kwh"]
    print("PASS  Start, replay, owner checks, stop and replay")
    for _ in range(45):
        bills=call("bills",token=owner)
        if bills and point["id"] not in call("reservations/occupied"):
            break
        time.sleep(1)
    else:
        raise AssertionError("No asynchronous bill or connector still occupied")
    assert len(bills)==1 and bills[0]["sessionId"]==session["id"]
    total=(Decimal(str(done["kwh"]))*Decimal(str(point["rate"]))).quantize(Decimal(".01"),rounding=ROUND_HALF_UP)
    assert Decimal(str(bills[0]["amount"]))==total
    assert not call("bills",token=other)
    assert call("sessions",token=owner)[0]["published"]
    assert next(r for r in call("reservations",token=owner) if r["id"]==booking)["status"]=="COMPLETED"
    print("PASS  RabbitMQ delivery, one correct bill, isolated history and release")


if __name__ == "__main__":
    run()
