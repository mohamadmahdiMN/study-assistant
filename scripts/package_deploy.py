"""Build a source-only upload archive. Keep development files and user data out."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(__file__).resolve().parents[1]
paths = [root / path for path in (
    "compose.yaml", "Caddyfile", ".env.example", "DEPLOY.md", "backend/Dockerfile",
    "backend/.dockerignore", "backend/pom.xml", "frontend/Dockerfile",
    "frontend/.dockerignore", "frontend/package.json", "frontend/package-lock.json",
    "frontend/server.mjs", "frontend/index.html", "frontend/postcss.config.js",
    "frontend/tailwind.config.js", "frontend/tsconfig.app.json", "frontend/tsconfig.json",
    "frontend/tsconfig.node.json", "frontend/vite.config.ts",
)]
for directory in ("backend/src","frontend/src","frontend/public"):
    paths.extend(sorted(p for p in (root/directory).rglob("*") if p.is_file() and p.name != ".DS_Store"))

output = root / "work" / "study-assistant-deploy.zip"
output.parent.mkdir(exist_ok=True)
with ZipFile(output, "w", ZIP_DEFLATED) as archive:
    for path in paths:
        if path.is_symlink() or not path.resolve().is_relative_to(root) or path.suffix in (".db",".key",".pem",".log") or (
                path.name.startswith(".env") and path != root / ".env.example"):
            raise ValueError(f"Unexpected deployment file {path}")
        archive.write(path,path.relative_to(root))
with ZipFile(output) as archive:
    assert archive.testzip() is None
    assert "compose.yaml" in archive.namelist()
    assert "backend/.env" not in archive.namelist()
print(output)
