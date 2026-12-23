"""Масштабная серия: alpha = 0.75, рост размера таблицы."""
import csv
import math
import statistics as st
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

plt.rcParams["font.family"] = "serif"
plt.rcParams["font.serif"] = ["Times New Roman"]
plt.rcParams["mathtext.fontset"] = "stix"
plt.rcParams["font.size"] = 12
plt.rcParams["axes.unicode_minus"] = False

RES = Path(r"C:\hash-course\data\results")
FIG = Path(r"C:\hash-course\data\fig")
T29 = 2.045


def ws(n, m):
    return (32 * n + 4 * m + 8 * n + 800000) / 2 ** 20


def ci(x):
    return T29 * st.stdev(x) / math.sqrt(len(x))


rows = list(csv.DictReader(open(RES / "java_time_scale.csv",
                               encoding="utf-8")))
g = {}
for r in rows:
    k = (int(r["m"]), r["mode"])
    g.setdefault(k, []).append(float(r["ns_med"]))
ms = sorted({int(r["m"]) for r in rows})

print("      m        n     C_s теор    T_s      ДИ     T_u      ДИ")
ts, tu, cs = [], [], []
for m in ms:
    n = round(0.75 * m)
    s, u = g[(m, "s")], g[(m, "u")]
    c = 1 + (n - 1) / (2 * m)
    ts.append(st.median(s))
    tu.append(st.median(u))
    cs.append(c)
    print(f"{m:8d} {n:8d}  {c:.6f} {st.median(s):7.3f} "
          f"{ci(s):6.3f} {st.median(u):7.3f} {ci(u):6.3f} "
          f"{ws(n, m):8.2f}")

print(f"\nрост T_s = {ts[-1] / ts[0]:.3f}; "
      f"T_u = {tu[-1] / tu[0]:.3f}")
print(f"изменение C_s = {100 * (cs[-1] - cs[0]) / cs[0]:.4f} %")
print("прирост на удвоение m:")
for i in range(len(ms) - 1):
    k = math.log2(ms[i + 1] / ms[i])
    print(f"  {ms[8 - 8 + i]:8d}->{ms[i + 1]:8d}: "
          f"{(ts[i + 1] - ts[i]) / k:+.3f} "
          f"{(tu[i + 1] - tu[i]) / k:+.3f}")

ns = [round(0.75 * m) for m in ms]
fig, ax1 = plt.subplots(figsize=(7, 4))
ax1.plot(ns, ts, "ko-", ms=5, label=r"$T_s$")
ax1.plot(ns, tu, "ks-", ms=5, label=r"$T_u$")
ax1.set_xscale("log", base=2)
ax1.set_xlabel("число элементов n")
ax1.set_ylabel("время одного поиска, нс")
ax1.set_xticks(ns)
ax1.set_xticklabels([str(v) for v in ns], rotation=30, fontsize=9)
ax2 = ax1.twinx()
ax2.plot(ns, cs, "k^--", ms=5, label=r"$C_s$ (теория)")
ax2.plot(ns, [0.75] * len(ns), "kv--", ms=5,
         label=r"$C_u$ (теория)")
ax2.set_ylim(0, 2)
ax2.set_ylabel("число сравнений")
h1, l1 = ax1.get_legend_handles_labels()
h2, l2 = ax2.get_legend_handles_labels()
ax1.legend(h1 + h2, l1 + l2, fontsize=10, loc="lower right")
fig.tight_layout()
fig.savefig(FIG / "fig6.png", dpi=300)
print("\nрисунок сохранён:", FIG / "fig6.png")