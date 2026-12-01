import os
import zipfile

source_dir = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS"
target_zip = r"C:\Users\Usuario\Desktop\TienditaPOS.zip"

# Exclude temporary or scratch python scripts created during editing
exclude_prefixes = ("update_", "insert_", "test_", "temp_")
exclude_files = {"package_zip.py", "site.zip", "deployed_url.txt", "test_jasper.pdf"}
exclude_dirs = {".git", ".system_generated", "__pycache__", "target"}

print("Packaging TienditaPOS to:", target_zip)

with zipfile.ZipFile(target_zip, 'w', zipfile.ZIP_DEFLATED) as zipf:
    for root, dirs, files in os.walk(source_dir):
        dirs[:] = [d for d in dirs if d not in exclude_dirs]
        for file in files:
            if file.startswith(exclude_prefixes) or file in exclude_files:
                continue
            if file.endswith('.pyc'):
                continue
            full_path = os.path.join(root, file)
            rel_path = os.path.relpath(full_path, source_dir)
            zipf.write(full_path, rel_path)

print("ZIP successfully created. Total size:", os.path.getsize(target_zip), "bytes.")
