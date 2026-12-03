import os
import shutil
import subprocess

base_dir = os.path.dirname(os.path.abspath(__file__))
javafx_candidates = [
    r'D:\javafx-sdk-26.0.2\lib',
    r'C:\Users\Usuario\Desktop\openjfx-21.0.12_windows-x64_bin-sdk\javafx-sdk-21.0.12\lib',
    r'C:\javafx-sdk-21\lib',
]
javafx_lib = next((p for p in javafx_candidates if os.path.isdir(p)), javafx_candidates[0])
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
    exit(1)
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
