import os
import urllib.request

lib_dir = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\lib"

artifacts = [
    ("net/sf/jasperreports/jasperreports/6.21.3", "jasperreports-6.21.3.jar"),
    ("commons-beanutils/commons-beanutils/1.9.4", "commons-beanutils-1.9.4.jar"),
    ("commons-digester/commons-digester/2.1", "commons-digester-2.1.jar"),
    ("commons-collections/commons-collections/3.2.2", "commons-collections-3.2.2.jar"),
    ("org/apache/commons/commons-collections4/4.4", "commons-collections4-4.4.jar"),
    ("org/jfree/jcommon/1.0.23", "jcommon-1.0.23.jar"),
    ("org/jfree/jfreechart/1.0.19", "jfreechart-1.0.19.jar"),
    ("org/eclipse/jdt/ecj/3.21.0", "ecj-3.21.0.jar"),
    ("com/fasterxml/jackson/core/jackson-core/2.15.3", "jackson-core-2.15.3.jar"),
    ("com/fasterxml/jackson/core/jackson-databind/2.15.3", "jackson-databind-2.15.3.jar"),
    ("com/fasterxml/jackson/core/jackson-annotations/2.15.3", "jackson-annotations-2.15.3.jar"),
    ("com/fasterxml/jackson/dataformat/jackson-dataformat-xml/2.15.3", "jackson-dataformat-xml-2.15.3.jar"),
    ("org/codehaus/woodstox/stax2-api/4.2.1", "stax2-api-4.2.1.jar"),
    ("com/fasterxml/woodstox/woodstox-core/6.5.1", "woodstox-core-6.5.1.jar"),
]

base = "https://repo1.maven.org/maven2/"
for path, jar in artifacts:
    dest = os.path.join(lib_dir, jar)
    if os.path.exists(dest) and os.path.getsize(dest) > 1000:
        print(f"Already exists: {jar}")
        continue
    url = f"{base}{path}/{jar}"
    print(f"Downloading {jar}...")
    urllib.request.urlretrieve(url, dest)
    print(f"  OK ({os.path.getsize(dest)} bytes)")

print("All JasperReports JARs ready!")
