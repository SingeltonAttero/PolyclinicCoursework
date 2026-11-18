#!/usr/bin/env python3
import argparse
import hashlib
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
ROOT_FILES = {
    ".dockerignore", ".env.example", ".gitattributes", "Dockerfile", "compose.yaml",
    "build.gradle.kts", "settings.gradle.kts", "gradlew", "gradlew.bat",
    "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties",
}
MIGRATION_DIR = Path("src/main/resources/db/migration")


def source_paths():
    git_files = subprocess.check_output(
        ["git", "ls-files", "--cached", "--others", "--exclude-standard", "-z"], cwd=ROOT
    )
    paths = sorted({Path(os.fsdecode(name)) for name in git_files.split(b"\0") if name})
    selected = []
    for path in paths:
        if path.as_posix() not in ROOT_FILES:
            if path.parts[:2] not in {("src", "main"), ("src", "test")}:
                continue
            if any(part.startswith(".") for part in path.parts):
                continue
            if path.suffix.lower() in {".key", ".pem", ".pfx", ".p12", ".jks", ".keystore", ".accdb", ".dump", ".backup"}:
                continue
        full_path = ROOT / path
        if full_path.is_file() and full_path.resolve() == full_path:
            selected.append(path)
    missing = ROOT_FILES - {path.as_posix() for path in selected}
    if missing:
        raise ValueError("В исходниках отсутствуют файлы: " + ", ".join(sorted(missing)))
    if not any(path.parts[:2] == ("src", "main") for path in selected):
        raise ValueError("В комплект не попали исходники приложения.")
    return selected


def check_file(path, suffixes, label):
    if path is None or path.suffix.lower() not in suffixes or not path.is_file() or path.stat().st_size == 0:
        raise ValueError(f"Укажите непустой файл {label} ({', '.join(sorted(suffixes))}).")
    return path


def check_materials(args, paths):
    if args.draft:
        if any((args.report, args.screencast, args.database_dump)):
            raise ValueError("Для пробной сборки укажите только версию и --draft.")
        return None

    report = check_file(args.report, {".pdf"}, "--report")
    with report.open("rb") as pdf:
        if pdf.read(5) != b"%PDF-":
            raise ValueError(f"{report} не начинается с заголовка PDF.")
    video = check_file(args.screencast, {".mp4", ".mov", ".webm", ".mkv"}, "--screencast")
    dump = check_file(args.database_dump, {".sql"}, "--database-dump")
    if not any(MIGRATION_DIR in path.parents and path.suffix == ".sql" for path in paths):
        raise ValueError("В исходниках пока нет SQL-миграций Flyway.")
    return report, video, dump


def checksum(path):
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return f"{digest.hexdigest()}  {path.name}\n"


def package(version, draft, paths, materials):
    package_name = f"polyclinic-{version}" + ("-draft" if draft else "")
    dist = ROOT / "dist"
    dist.mkdir(exist_ok=True)
    output = dist / package_name
    if output.exists():
        raise ValueError(f"Комплект уже существует: {output}. Выберите новую версию.")

    with tempfile.TemporaryDirectory(prefix=".package-", dir=dist) as temporary:
        workspace = Path(temporary)
        snapshot = workspace / "source"
        ready = workspace / package_name
        ready.mkdir()
        for path in paths:
            destination = snapshot / path
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(ROOT / path, destination)

        wrapper = "gradlew.bat" if os.name == "nt" else "gradlew"
        subprocess.run([str(snapshot / wrapper), "--no-daemon", "build"], cwd=snapshot, check=True)
        jar = snapshot / "build/libs/polyclinic.jar"
        if not jar.is_file() or jar.stat().st_size == 0:
            raise ValueError("Сборка не создала исполняемый polyclinic.jar.")

        archive_path = ready / f"{package_name}.zip"
        upload = [archive_path]
        with ZipFile(archive_path, "w", ZIP_DEFLATED) as archive:
            reviewer = (ROOT / "docs/reviewer.md").read_text(encoding="utf-8")
            if draft:
                reviewer = "> Пробная сборка для проверки запуска. Сдаваемые материалы появятся в итоговом комплекте.\n\n" + reviewer
            archive.writestr("README.md", reviewer)
            archive.write(jar, "app/polyclinic.jar")
            for path in paths:
                archive.write(snapshot / path, (Path("source") / path).as_posix())
            if materials:
                report, video, dump = materials
                archive.write(dump, "database/polyclinic.sql")
                upload.extend((
                    Path(shutil.copyfile(report, ready / "report.pdf")),
                    Path(shutil.copyfile(video, ready / f"screencast{video.suffix.lower()}")),
                ))

        (ready / "SHA256SUMS").write_text("".join(map(checksum, upload)), encoding="utf-8")
        ready.rename(output)
    return output


def main():
    parser = argparse.ArgumentParser(description="Сборка локального комплекта курсовой «Поликлиника»")
    parser.add_argument("--version", required=True, help="Например, v1.0")
    parser.add_argument("--report", type=Path, help="PDF пояснительной записки")
    parser.add_argument("--screencast", type=Path, help="Видео демонстрации")
    parser.add_argument("--database-dump", type=Path, help="SQL-дамп учебной PostgreSQL")
    parser.add_argument("--draft", action="store_true", help="Собрать пробный технический архив")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}", args.version) or args.version.endswith("."):
        parser.error("Версия должна начинаться с буквы или цифры и содержать до 64 символов: a-z, 0-9, точка, _ и -.")

    try:
        paths = source_paths()
        materials = check_materials(args, paths)
        output = package(args.version, args.draft, paths, materials)
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"Комплект не собран. {error}\n")
    print(output)


if __name__ == "__main__":
    main()
