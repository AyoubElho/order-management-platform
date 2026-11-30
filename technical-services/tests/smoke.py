"""Create sample data and verify the CQRS routes through a running Gateway."""
import json
import os
import time
import urllib.error
import urllib.request
import uuid

BASE = os.environ.get("GATEWAY_URL", "http://localhost:8080")
TOKEN = os.environ.get("ACCESS_TOKEN")
if not TOKEN:
    raise SystemExit("Set ACCESS_TOKEN to a valid order-api access token before running this test.")


def request(method, path, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method,
                                 headers={"Content-Type": "application/json", "Authorization": f"Bearer {TOKEN}"})
    try:
        with urllib.request.urlopen(req, timeout=10) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"{method} {path}: HTTP {error.code}") from error


def projected(path, predicate):
    for _ in range(30):
        try:
            status, result = request("GET", path)
            if status == 200 and predicate(result):
                return result
        except RuntimeError as error:
            if "HTTP 404" not in str(error):
                raise
        time.sleep(1)
    raise RuntimeError(f"Projection not available: {path}")


suffix = uuid.uuid4().hex[:8]
status, customer = request("POST", "/customers", {
    "name": "Gateway Test", "address": "Casablanca",
    "email": f"gateway-{suffix}@example.com", "phone": "0612345678"})
assert status == 201
projected("/customers/" + customer["id"], lambda result: result["name"] == "Gateway Test")

status, category = request("POST", "/categories", {"name": "Gateway Test", "description": "Test category"})
assert status == 201
projected("/categories/" + category["id"], lambda result: result["name"] == "Gateway Test")
status, product = request("POST", "/products", {
    "name": "Gateway Product", "categoryId": category["id"],
    "price": 100, "quantity": 5, "status": "DISPONIBLE"})
assert status == 201
projected("/products/" + product["id"], lambda result: result["quantity"] == 5)

status, order = request("POST", "/orders", {
    "customerId": customer["id"], "deliveryAddress": "Casablanca",
    "lines": [{"productId": product["id"], "quantity": 2, "discount": 10}]})
assert status == 201
projected("/orders/" + order["id"], lambda result: result["status"] == "CREEE" and result["total"] == 180)
status, _ = request("PATCH", "/orders/" + order["id"] + "/status", {"status": "ACTIVEE"})
assert status == 204
projected("/orders/" + order["id"], lambda result: result["status"] == "ACTIVEE")
print("Gateway routes OK; created customer, category, product and order", order["id"])
