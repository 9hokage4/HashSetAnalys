import sys
from importlib.metadata import version

pkgs = ["numpy", "scipy", "matplotlib", "pandas"]
lines = [f"Python {sys.version.split()[0]}"]
for p in pkgs:
    try:
        lines.append(f"{p}=={version(p)}")
    except Exception as e:
        lines.append(f"{p}: НЕ УСТАНОВЛЕН ({e})")
text = "\n".join(lines)
print(text)
open("requirements.txt", "w", encoding="utf-8").write(text + "\n")