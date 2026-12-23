"""Серии B и C: время поиска, регрессия, рисунки 4-5."""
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
M = 65536


def load(name):
    with open(RES / name, encoding="utf-8") as f:
        return list(csv.DictReader(f))


def group(rows):
    g = {}
    for r in rows:
        k = (float(r["alpha"]), r["mode"])
        g.setdefault(k, []).append(float(r["ns_med"]))
    return g


def med(x):
    return st.median(x)


def ci(x):
    return T29 * st.stdev(x) / math.sqrt(len(x))


def lsq(x, y):
    k = len(x)
    mx, my = sum(x) / k, sum(y) / k
    b = sum((a - mx) * (v - my) for a, v in zip(x, y))
    b /= sum((a - mx) ** 2 for a in x)
    a = my - b * mx
    ssr = sum((v - a - b * u) ** 2 for u, v in zip(x, y))
    sst = sum((v - my) ** 2 for v in y)
    return a, b, 1 - ssr / sst


def ws(n, m):
    """Оценка рабочего набора, МБ."""
    return (32 * n + 4 * m + 8 * n + 800000) / 2 ** 20


def main():
    FIG.mkdir(parents=True, exist_ok=True)
    b = group(load("java_time.csv"))
    rows_c = load("java_time_fixn.csv")
    c = group(rows_c)
    mc = {float(r["alpha"]): int(r["m"]) for r in rows_c}
    al = sorted({a for a, _ in b})
    ts = [med(b[(a, "s")]) for a in al]
    tu = [med(b[(a, "u")]) for a in al]

    print("Таблица 5 (серия B, m = 65536)")
    for a, s, u in zip(al, ts, tu):
        print(f"{a:5.2f} {s:7.3f} {ci(b[(a, 's')]):6.3f} "
              f"{u:7.3f} {ci(b[(a, 'u')]):6.3f}")

    k = sum(1 for a in al if a <= 2.0)
    a_s, b_s, r_s = lsq(al[:k], ts[:k])
    a_u, b_u, r_u = lsq(al[:k], tu[:k])
    print(f"\n(29) T_s={a_s:.2f}+{b_s:.2f}a R2={r_s:.3f}")
    print(f"     T_u={a_u:.2f}+{b_u:.2f}a R2={r_u:.3f}")
    print(f"B_u/B_s={b_u / b_s:.3f}  A_s-A_u={a_s - a_u:.3f}")
    for a, s, u in zip(al, ts, tu):
        ps, pu = a_s + b_s * a, a_u + b_u * a
        print(f"{a:5.2f} {ps:7.3f} {100 * (s - ps) / ps:+7.1f} "
              f"{pu:7.3f} {100 * (u - pu) / pu:+7.1f}")

    ac = sorted(mc)
    tsc = [med(c[(a, "s")]) for a in ac]
    tuc = [med(c[(a, "u")]) for a in ac]
    print("\nТаблица 6 (контроль, n = 65536)")
    for a, s, u in zip(ac, tsc, tuc):
        m = mc[a]
        print(f"{a:5.2f} {m:7d} {1 + 65535 / (2 * m):6.3f} "
              f"{65536 / m:6.2f} {s:7.3f} {u:7.3f} "
              f"{ws(65536, m):6.2f}")

    print("\nТаблица 7 (вклад размера таблицы)")
    ss, uu = [], []
    for a in (0.25, 0.5, 2.0):
        k2 = math.log2(mc[a] / M)
        ds = med(c[(a, "s")]) - med(b[(a, "s")])
        du = med(c[(a, "u")]) - med(b[(a, "u")])
        ss.append(ds / k2)
        uu.append(du / k2)
        print(f"{a:5.2f} {ds:+7.3f} {du:+7.3f} "
              f"{ds / k2:+7.3f} {du / k2:+7.3f}")
    print(f"среднее: T_s {st.mean(ss):.2f}, T_u {st.mean(uu):.2f}")

    plt.figure(figsize=(7, 4))
    plt.plot(al, ts, "ko", ms=5, label=r"$T_s$, эксперимент")
    plt.plot(al, tu, "ks", ms=5, label=r"$T_u$, эксперимент")
    xx = [0.25, 5.0]
    plt.plot(xx, [a_s + b_s * x for x in xx], "k-",
             label="регрессия (29)")
    plt.plot(xx, [a_u + b_u * x for x in xx], "k--")
    plt.axvline(2.0, color="0.6", ls=":")
    plt.xlabel(r"коэффициент заполнения $\alpha$")
    plt.ylabel("время одного поиска, нс")
    plt.legend(fontsize=10)
    plt.tight_layout()
    plt.savefig(FIG / "fig4.png", dpi=300)
    plt.close()

    fig, ax1 = plt.subplots(figsize=(7, 4))
    ax1.plot(ac, tsc, "ko-", ms=5, label=r"$T_s$")
    ax1.plot(ac, tuc, "ks-", ms=5, label=r"$T_u$")
    ax1.set_xlabel(r"коэффициент заполнения $\alpha$")
    ax1.set_ylabel("время одного поиска, нс")
    ax2 = ax1.twinx()
    ax2.plot(ac, [ws(65536, mc[a]) for a in ac], "k^--", ms=5,
             label="рабочий набор")
    ax2.set_ylabel("рабочий набор, МБ")
    h1, l1 = ax1.get_legend_handles_labels()
    h2, l2 = ax2.get_legend_handles_labels()
    ax1.legend(h1 + h2, l1 + l2, fontsize=10, loc="upper left")
    fig.tight_layout()
    fig.savefig(FIG / "fig5.png", dpi=300)
    plt.close(fig)
    print("\nрисунки сохранены:", FIG)


if __name__ == "__main__":
    main()