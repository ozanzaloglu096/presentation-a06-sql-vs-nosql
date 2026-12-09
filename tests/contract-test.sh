#!/usr/bin/env bash
# Shared HTTP contract verification. Run it against a running API in either mode:
#   ./tests/contract-test.sh http://localhost:8080
# It performs the same requests and checks the same status codes for PostgreSQL and MongoDB.
set -u
BASE="${1:-http://localhost:8080}"
PASS=0; FAIL=0
check() { # name expected actual
  if [ "$2" = "$3" ]; then echo "  PASS  $1 ($3)"; PASS=$((PASS+1)); else echo "  FAIL  $1 expected $2 got $3"; FAIL=$((FAIL+1)); fi
}
code() { curl -s -o /tmp/ct_body -w "%{http_code}" "$@"; }

ENGINE=$(curl -s "$BASE/api/info" | sed -E 's/.*"engine":"([^"]+)".*/\1/')
echo "Contract test against $BASE (engine: $ENGINE)"

check "GET list"                 200 "$(code "$BASE/api/products")"
check "GET filter by category"   200 "$(code "$BASE/api/products?categoryId=books")"
check "GET by id"                200 "$(code "$BASE/api/products/p-001")"
check "GET unknown id"           404 "$(code "$BASE/api/products/nope")"
check "POST invalid body"        400 "$(code -X POST -H 'Content-Type: application/json' -d '{"name":"","price":-1}' "$BASE/api/products")"
check "POST unknown category"    400 "$(code -X POST -H 'Content-Type: application/json' -d '{"name":"X","price":1,"stock":1,"categoryId":"garden"}' "$BASE/api/products")"
check "POST malformed JSON"      400 "$(code -X POST -H 'Content-Type: application/json' -d '{"name":' "$BASE/api/products")"
check "POST valid"               201 "$(code -X POST -H 'Content-Type: application/json' -d '{"name":"Contract Pen","price":3.50,"stock":5,"categoryId":"stationery","tags":["pen"]}' "$BASE/api/products")"
ID=$(grep -o '"id":"[^"]*"' /tmp/ct_body | head -1 | cut -d'"' -f4)
check "PUT update"               200 "$(code -X PUT -H 'Content-Type: application/json' -d '{"name":"Contract Pen v2","price":4.00,"stock":6,"categoryId":"stationery"}' "$BASE/api/products/$ID")"
check "POST review"              201 "$(code -X POST -H 'Content-Type: application/json' -d '{"author":"tester","rating":5}' "$BASE/api/products/$ID/reviews")"
check "POST review bad rating"   400 "$(code -X POST -H 'Content-Type: application/json' -d '{"author":"tester","rating":9}' "$BASE/api/products/$ID/reviews")"
check "DELETE"                   204 "$(code -X DELETE "$BASE/api/products/$ID")"
check "DELETE again"             404 "$(code -X DELETE "$BASE/api/products/$ID")"
check "GET stats"                200 "$(code "$BASE/api/stats/categories")"

echo "Result: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
