"""Серии D и E: рисунок 7 (логарифмическая шкала C_s)."""
import csv
from pathlib import Path
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
plt.rcParams["font.family"] = "serif"
plt.rcParams["font.serif"] = ["Times New Roman"]
plt.rcParams["mathtext.fontset"] = "stix"
plt.rcParams["font.size"] = 11
plt.rcParams["axes.unicode_minus"] = False

RES = Path(r"C:\hash-course\data\results")
FIG = Path(r"C:\hash-course\data\fig")

rows = list(csv.DictReader(open(RES / "java_quality.csv",
                                encoding="utf-8")))
labels, values = [], []
for r in rows:
    if r["set"] == "HashMap":
        name = "HashMap, дерево"
    else:
        name = r["set"] + ", " + r["hash"]
    if r["m"] != "65536":
        name += " (m=" + r["m"] + ")"
    labels.append(name)
    values.append(float(r["Cs"]))

order = sorted(range(len(values)), key=lambda i: values[i])
labels = [labels[i] for i in order]
values = [values[i] for i in order]

FIG.mkdir(parents=True, exist_ok=True)
fig, ax = plt.subplots(figsize=(7.5, 5))
ax.barh(range(len(values)), values, color="0.8",
        edgecolor="black")
ax.set_yticks(range(len(values)))
ax.set_yticklabels(labels, fontsize=9)
ax.set_xscale("log")
ax.set_xlabel(r"среднее число сравнений $C_s$")
ax.axvline(1.5, color="0.4", ls=":")
for i, v in enumerate(values):
    ax.text(v * 1.15, i, f"{v:g}", va="center", fontsize=8)
fig.tight_layout()
fig.savefig(FIG / "fig7.png", dpi=300)
print("рисунок сохранён:", FIG / "fig7.png")