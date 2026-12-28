from pathlib import Path
from urllib.request import urlopen, Request

root = Path(__file__).resolve().parents[1]
fonts = root / "app/src/main/res/font"
fonts.mkdir(parents=True, exist_ok=True)
licenses = root / "docs/font-licenses"
licenses.mkdir(parents=True, exist_ok=True)
def fetch(url, path):
    with urlopen(Request(url, headers={"User-Agent": "Kord-asset-setup"}), timeout=60) as r:
        path.write_bytes(r.read())

for family, filename, dest in [
    ("plusjakartasans", "PlusJakartaSans[wght].ttf", "plus_jakarta"),
    ("instrumentsans", "InstrumentSans[wdth,wght].ttf", "instrument_sans"),
    ("splinesansmono", "SplineSansMono[wght].ttf", "spline_mono"),
]:
    base = "https://raw.githubusercontent.com/google/fonts/main/ofl/" + family + "/"
    fetch(base + filename.replace("[", "%5B").replace("]", "%5D").replace(",", "%2C"), fonts / (dest + ".ttf"))
    fetch(base + "OFL.txt", licenses / (family + ".txt"))

wrapper = root / "gradle/wrapper"
wrapper.mkdir(parents=True, exist_ok=True)
base = "https://raw.githubusercontent.com/gradle/gradle/v8.9.0/"
for remote, local in [("gradlew", root / "gradlew"), ("gradlew.bat", root / "gradlew.bat"),
                      ("gradle/wrapper/gradle-wrapper.jar", wrapper / "gradle-wrapper.jar")]:
    fetch(base + remote, local)
(wrapper / "gradle-wrapper.properties").write_text(
    "distributionBase=GRADLE_USER_HOME\ndistributionPath=wrapper/dists\n"
    "distributionUrl=https\\://services.gradle.org/distributions/gradle-8.9-bin.zip\n"
    "zipStoreBase=GRADLE_USER_HOME\nzipStorePath=wrapper/dists\n", encoding="utf-8")
