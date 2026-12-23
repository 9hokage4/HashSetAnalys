"""Счётный контур на Python: эталон для сверки с Java."""
import csv
import math
from pathlib import Path

MASK = (1 << 64) - 1
M = 65536
SEED = 42
PROBE_SHIFT = 1_000_000
ALPHAS = [0.25, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 5.0]
DATA = Path(r"C:\hash-course\data")
FIELDS = ["alpha", "n", "L_var", "L_max", "nonempty",
          "Cs", "Cu", "Cu_sd", "inv", "hits"]


def uniform(seed, count):
    """Генератор splitmix64, идентичный Keys.uniform в Java."""
    s = seed & MASK
    out = []
    for _ in range(count):
        s = (s + 0x9E3779B97F4A7C15) & MASK
        z = s
        z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & MASK
        z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & MASK
        out.append(z ^ (z >> 31))
    return out


def fmix64(k):
    """Финализатор MurmurHash3, идентичный Hashes.fmix64."""
    k &= MASK
    k ^= k >> 33
    k = (k * 0xff51afd7ed558ccd) & MASK
    k ^= k >> 33
    k = (k * 0xc4ceb9fe1a85ec53) & MASK
    k ^= k >> 33
    return k


def measure(alpha):
    """Один набор ключей: структурные и счётные метрики."""
    n = round(alpha * M)
    pn = min(n, 100_000)
    keys = uniform(SEED, n)
    probes = uniform(SEED + PROBE_SHIFT, pn)
    slots = [[] for _ in range(M)]
    for k in keys:
        slots[fmix64(k) % M].insert(0, k)
    lengths = [len(c) for c in slots]
    mu = n / M
    s2 = sum(x * x for x in lengths)
    var = s2 / M - mu * mu
    inv = sum(x * (x + 1) // 2 for x in lengths)
    total = 0
    for k in keys:
        for x in slots[fmix64(k) % M]:
            total += 1
            if x == k:
                break
    cu_sum = 0
    cu_sq = 0
    hits = 0
    for k in probes:
        chain = slots[fmix64(k) % M]
        c = len(chain)
        if k in chain:
            hits += 1
        cu_sum += c
        cu_sq += c * c
    cu = cu_sum / pn
    cu_sd = math.sqrt(max(0.0, cu_sq / pn - cu * cu))
    row = {
        "alpha": alpha, "n": n, "L_var": var,
        "L_max": max(lengths),
        "nonempty": sum(1 for x in lengths if x),
        "Cs": total / n, "Cu": cu, "Cu_sd": cu_sd,
        "inv": int(total == inv), "hits": hits,
    }
    return row, lengths


def compare(rows):
    """Сверка с Java при том же зерне: строки rep = 0."""
    path = DATA / "results" / "java_counts_raw.csv"
    if not path.exists():
        print("java_counts_raw.csv не найден: сверка пропущена")
        return
    with open(path, encoding="utf-8") as f:
        java = {}
        for r in csv.DictReader(f):
            if r["rep"] == "0":
                java[float(r["alpha"])] = r
    worst = 0.0
    bad = []
    for r in rows:
        j = java.get(r["alpha"])
        if j is None:
            bad.append(("нет строки", r["alpha"]))
            continue
        for key in ("L_var", "Cs", "Cu", "Cu_sd"):
            worst = max(worst, abs(float(j[key]) - r[key]))
        for key in ("L_max", "nonempty", "inv"):
            if int(j[key]) != r[key]:
                bad.append((key, r["alpha"]))
    print(f"max |Java - Python| = {worst:.3e}")
    print("расхождения:", bad if bad else "нет")


def main():
    out = DATA / "results"
    out.mkdir(parents=True, exist_ok=True)
    rows = []
    hist = None
    print("alpha        Cs        Cu      D[L]  max  inv hits")
    for a in ALPHAS:
        r, lengths = measure(a)
        rows.append(r)
        if a == 1.0:
            hist = [0] * (max(lengths) + 1)
            for x in lengths:
                hist[x] += 1
        print(f"{a:5.2f} {r['Cs']:9.6f} {r['Cu']:9.6f} "
              f"{r['L_var']:9.6f} {r['L_max']:4d} "
              f"{r['inv']:4d} {r['hits']:4d}")
    with open(out / "py_counts.csv", "w", encoding="utf-8",
              newline="") as f:
        w = csv.DictWriter(f, fieldnames=FIELDS)
        w.writeheader()
        w.writerows(rows)
    if hist is not None:
        with open(out / "py_hist.csv", "w", encoding="utf-8",
                  newline="") as f:
            w = csv.writer(f)
            w.writerow(["k", "count"])
            for k, c in enumerate(hist):
                w.writerow([k, c])
    compare(rows)
    print("saved:", out)


if __name__ == "__main__":
    main()