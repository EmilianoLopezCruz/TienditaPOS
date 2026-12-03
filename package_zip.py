import os
import zipfile

source_dir = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS"
target_zip = r"C:\Users\Usuario\Desktop\TienditaPOS.zip"

exclude_prefixes = ("update_", "insert_", "test_", "temp_", "generate_", "download_")
exclude_files = {
    "package_zip.py", "site.zip", "deployed_url.txt", "test_jasper.pdf",
    "SRS_TienditaPOS.pdf", "Reporte_Cambios_TienditaPOS.pdf", "img_bundle.json"
}
exclude_dirs = {".git", ".system_generated", "__pycache__", "target", "backup_diseno_v2", "backup_diseno_anterior"}

print("Packaging Sistema de Tienda to:", target_zip)

with zipfile.ZipFile(target_zip, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as zipf:
    for root, dirs, files in os.walk(source_dir):
        dirs[:] = [d for d in dirs if d not in exclude_dirs]
        norm_root = root.replace("\\", "/")
        if "/bin/application/recursos/productos" in norm_root:
            continue
        for file in files:
            if file.startswith(exclude_prefixes) or file in exclude_files:
                continue
            if file.endswith('.pyc') or file.endswith('.docx'):
                continue
            if norm_root.endswith("/web/img") and file not in ("logo_tiendita.png", "placeholder.svg"):
                continue
            full_path = os.path.join(root, file)
            rel_path = os.path.relpath(full_path, source_dir)
            zipf.write(full_path, rel_path)

print("ZIP successfully created. Total size:", os.path.getsize(target_zip), "bytes.")
