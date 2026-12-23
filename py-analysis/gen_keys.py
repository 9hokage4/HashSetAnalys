from pathlib import Path

MASK = (1 << 64) - 1
DATA = Path(r"C:\hash-course\data")

def splitmix64(seed):
    s = seed & MASK
    while True:
        s = (s + 0x9E3779B97F4A7C15) & MASK
        z = s
        z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & MASK
        z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & MASK
        yield z ^ (z >> 31)

(DATA / "keys").mkdir(parents=True, exist_ok=True)
(DATA / "results").mkdir(parents=True, exist_ok=True)
(DATA / "fig").mkdir(parents=True, exist_ok=True)

g = splitmix64(42)
with open(DATA / "keys" / "uniform_65536.csv", "w", encoding="utf-8") as f:
    for _ in range(65536):
        f.write(str(next(g)) + "\n")
print("готово")