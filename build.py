import glob
import os
import shutil
import subprocess
import sys

base_dir = os.path.dirname(os.path.abspath(__file__))

def encontrar_javafx_lib():
    # 1. Variable de entorno PATH_TO_FX o JAVAFX_HOME
    for env_var in ('PATH_TO_FX', 'JAVAFX_HOME', 'JAVAFX_LIB'):
        val = os.environ.get(env_var, '').strip().strip('"')
        if val:
            if os.path.isfile(os.path.join(val, 'javafx.controls.jar')):
                return val
            sub = os.path.join(val, 'lib')
            if os.path.isfile(os.path.join(sub, 'javafx.controls.jar')):
                return sub

    # 2. Búsqueda automática en rutas comunes de Windows
    user_home = os.path.expanduser('~')
    patrones = [
        r'D:\javafx-sdk*\lib',
        r'C:\javafx-sdk*\lib',
        r'C:\Program Files\Java\javafx-sdk*\lib',
        os.path.join(base_dir, 'javafx-sdk*', 'lib'),
        os.path.join(user_home, 'Desktop', '*javafx*', 'lib'),
        os.path.join(user_home, 'Desktop', '*javafx*', 'javafx-sdk*', 'lib'),
        os.path.join(user_home, 'Downloads', '*javafx*', 'lib'),
        os.path.join(user_home, 'Downloads', '*javafx*', 'javafx-sdk*', 'lib'),
    ]
    for pat in patrones:
        for cand in sorted(glob.glob(pat), reverse=True):
            if os.path.isfile(os.path.join(cand, 'javafx.controls.jar')):
                return cand
    return None

javafx_lib = encontrar_javafx_lib()
if not javafx_lib:
    print("ERROR: No se encontró JavaFX SDK (javafx.controls.jar).")
    print("Defina la variable de entorno PATH_TO_FX apuntando a la carpeta 'lib' de su JavaFX SDK,")
    print("o descomprima javafx-sdk en C:\\javafx-sdk-21\\lib.")
    sys.exit(1)

print(f"Usando JavaFX SDK: {javafx_lib}")
lib_dir = os.path.join(base_dir, 'lib')
src_dir = os.path.join(base_dir, 'src')
bin_dir = os.path.join(base_dir, 'bin')

if os.path.exists(bin_dir):
    shutil.rmtree(bin_dir)
os.makedirs(bin_dir, exist_ok=True)

jdk21_javac = r'C:\Program Files\Java\jdk-21.0.12\bin\javac.exe'
javac_cmd = jdk21_javac if os.path.exists(jdk21_javac) else 'javac'

module_jars = [
    javafx_lib,
    os.path.join(lib_dir, 'core-3.5.3.jar'),
    os.path.join(lib_dir, 'javase-3.5.3.jar'),
    os.path.join(lib_dir, 'openpdf-1.3.39.jar'),
    os.path.join(lib_dir, 'jasperreports-6.21.3.jar'),
]
module_path = ';'.join(module_jars)

classpath_jars = [
    os.path.join(lib_dir, f) for f in os.listdir(lib_dir) if f.endswith('.jar')
]
class_path = ';'.join(classpath_jars)

java_files = []
for root, _, files in os.walk(src_dir):
    for f in files:
        if f.endswith('.java'):
            java_files.append(os.path.join(root, f))

cmd = [
    javac_cmd,
    '--release', '21',
    '-encoding', 'UTF-8',
    '-d', bin_dir,
    '--module-path', module_path,
    '--class-path', class_path,
    '--add-modules', 'javafx.controls,javafx.fxml,javafx.graphics,com.google.zxing,com.github.librepdf.openpdf,jasperreports',
    *java_files
]

print(f"Compiling {len(java_files)} java files...")
res = subprocess.run(cmd, capture_output=True)
stdout = res.stdout.decode('cp1252', errors='replace')
stderr = res.stderr.decode('cp1252', errors='replace')

if res.returncode != 0:
    print("Compilation ERROR:")
    print(stderr)
    sys.exit(1)
else:
    print("Compilation SUCCESSFUL (0 errors)!")
    if stderr.strip():
        print("Warnings/Notes:")
        print(stderr)

for root, _, files in os.walk(src_dir):
    for f in files:
        if not f.endswith('.java'):
            src_file = os.path.join(root, f)
            rel_path = os.path.relpath(src_file, src_dir)
            dest_file = os.path.join(bin_dir, rel_path)
            os.makedirs(os.path.dirname(dest_file), exist_ok=True)
            shutil.copy2(src_file, dest_file)

print("Resources copied to bin/ successfully!")
