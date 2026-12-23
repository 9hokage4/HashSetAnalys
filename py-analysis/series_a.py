"""Серия A: расчёт таблиц 2-4 и построение рисунков 2-3."""
import csv
import math
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from scipy import stats

DATA = Path(r"C:\hash-course\data")
RES = DATA / "results"
FIG = DATA / "fig"
M = 65536


def read(name):
    with open(RES / name, encoding="utf-8") as f:
        return list(csv.DictReader(f))


def max_predict(alpha):
    """Наибольшее k, при котором m*P(L>=k) >= 1."""
    k = 1
    while M * stats.poisson.sf(k, alpha) >= 1.0:
        k += 1
    return k


def chi2_table(hist, alpha, kmax=5):
    obs, exp, labels = [], [], []
    cum = 0.0
    for k in range(kmax + 1):
        p = math.exp(-alpha) * alpha ** k / math.factorial(k)
        cum += p
        obs.append(hist.get(k, 0))
        exp.append(M * p)
        labels.append(str(k))
    obs.append(sum(v for k, v in hist.items() if k > kmax))
    exp.append(M * (1.0 - cum))
    labels.append(">=" + str(kmax + 1))
    chi2 = sum((o - e) ** 2 / e for o, e in zip(obs, exp))
    return obs, exp, labels, chi2, len(obs) - 1


def main():
    FIG.mkdir(parents=True, exist_ok=True)
    rows = read("java_counts.csv")
    hist = {int(r["k"]): int(r["count"]) for r in read("java_hist.csv")}

    print("Таблица 2")
    print("    a       n   D теор    D эксп   пуст т   пуст э  max")
    for r in rows:
        a = float(r["alpha"])
        print(f"{a:5.2f} {int(r['n']):7d} {a*(1-1/M):9.6f} "
              f"{float(r['L_var']):9.6f} {math.exp(-a):8.6f} "
              f"{float(r['empty_frac']):8.6f} {max_predict(a):4d}")

    print("\nТаблица 4")
    print("    a   Cu теор   Cu эксп   dCu%   Cs теор   Cs эксп  dCs%")
    for r in rows:
        a = float(r["alpha"])
        n = int(r["n"])
        ct = 1 + (n - 1) / (2 * M)
        ce = float(r["Cu_mean"])
        cs = float(r["Cs_mean"])
        print(f"{a:5.2f} {a:9.4f} {ce:9.6f} "
              f"{100*abs(ce-a)/a:6.3f} {ct:9.6f} {cs:9.6f} "
              f"{100*abs(cs-ct)/ct:6.3f}")

    obs, exp, labels, chi2, df = chi2_table(hist, 1.0)
    print("\nТаблица 3 (alpha = 1)")
    print("  k       E_i       O_i    вклад")
    for lb, o, e in zip(labels, obs, exp):
        print(f"{lb:>3} {e:9.1f} {o:9d} {(o-e)**2/e:8.3f}")
    print(f"chi2={chi2:.3f}  df={df}  "
          f"p={stats.chi2.sf(chi2, df):.3f}  "
          f"крит={stats.chi2.ppf(0.95, df):.2f}")

    for r in read("java_counts_raw.csv"):
        if r["rep"] == "0" and float(r["alpha"]) == 1.0:
            u = M * float(r["L_var"])
            z = (u - (M - 1)) / math.sqrt(2 * (M - 1))
            print(f"равномерность: {u:.1f}  z={z:+.2f}  "
                  f"p={2*stats.norm.sf(abs(z)):.3f}")

    ks = sorted(hist)
    plt.figure(figsize=(7, 4))
    plt.bar(ks, [hist[k] for k in ks], width=0.6, color="0.8",
            edgecolor="black", label="наблюдено")
    plt.plot(ks, [M * math.exp(-1.0) / math.factorial(k) for k in ks],
             "ko-", ms=4, label="пуассоновская модель")
    plt.xlabel("длина цепочки k")
    plt.ylabel("число слотов")
    plt.xticks(ks)
    plt.legend()
    plt.tight_layout()
    plt.savefig(FIG / "fig2.png", dpi=300)
    plt.close()

    a = [float(r["alpha"]) for r in rows]
    n = [int(r["n"]) for r in rows]
    plt.figure(figsize=(7, 4))
    plt.plot(a, a, "k-", label="теория: C_u = α")
    plt.plot(a, [1 + (x - 1) / (2 * M) for x in n], "k--",
             label="теория: C_s = 1 + α/2")
    plt.plot(a, [float(r["Cu_mean"]) for r in rows], "ks", ms=5,
             label="эксперимент, C_u")
    plt.plot(a, [float(r["Cs_mean"]) for r in rows], "ko", ms=5,
             label="эксперимент, C_s")
    plt.xlabel("коэффициент заполнения α")
    plt.ylabel("среднее число сравнений")
    plt.legend()
    plt.tight_layout()
    plt.savefig(FIG / "fig3.png", dpi=300)
    plt.close()
    print("рисунки сохранены:", FIG)


if __name__ == "__main__":
    main()