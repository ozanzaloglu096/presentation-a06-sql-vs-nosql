"""Small, honest latency measurement of the same API on both adapters.
Usage: python3 tests/measure.py http://localhost:8080 http://localhost:8081
Conditions are printed; results are only valid for this machine and this tiny data set."""
import sys, time, json, statistics, urllib.request, platform, os

def call(method, url, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, method=method, headers={"Content-Type": "application/json"})
    t = time.perf_counter()
    with urllib.request.urlopen(req) as r:
        payload = r.read()
    return (time.perf_counter() - t) * 1000, payload

def run(base, n=300):
    for _ in range(50): call("GET", base + "/api/products")          # warm-up (JIT, connection pools)
    res = {}
    res["GET list"] = [call("GET", base + "/api/products")[0] for _ in range(n)]
    res["GET by id"] = [call("GET", base + "/api/products/p-001")[0] for _ in range(n)]
    res["GET filter tag"] = [call("GET", base + "/api/products?tag=office")[0] for _ in range(n)]
    res["GET stats"] = [call("GET", base + "/api/stats/categories")[0] for _ in range(n)]
    ids, ins = [], []
    for i in range(n // 3):
        ms, p = call("POST", base + "/api/products", {"name": f"Bench {i}", "price": 1.5, "stock": 1, "categoryId": "stationery", "tags": ["bench"]})
        ins.append(ms); ids.append(json.loads(p)["id"])
    res["POST create"] = ins
    res["POST review"] = [call("POST", base + f"/api/products/{i}/reviews", {"author": "bench", "rating": 3})[0] for i in ids]
    for i in ids: call("DELETE", base + f"/api/products/{i}")
    return res

if __name__ == "__main__":
    print(f"Machine: {platform.machine()}, {os.cpu_count()} CPUs, {platform.system()}; client and servers on the same host; median of runs in ms")
    results = {}
    for base in sys.argv[1:]:
        engine = json.loads(call("GET", base + "/api/info")[1])["engine"]
        results[engine] = run(base)
    engines = list(results)
    print(f"{'operation':<16}" + "".join(f"{e:>14}" for e in engines))
    for op in results[engines[0]]:
        print(f"{op:<16}" + "".join(f"{statistics.median(results[e][op]):>14.2f}" for e in engines))
