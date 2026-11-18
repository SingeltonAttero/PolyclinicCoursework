# Архив для сдачи

Проверьте [сценарии курсовой](coursework-requirements.md). Запишите скринкаст на сдаваемой версии приложения и подготовьте PDF пояснительной записки.

## SQL-дамп

Поднимите отдельный Compose-проект с чистой PostgreSQL:

```sh
APP_PORT=18089 docker compose -p polyclinic-review up --build -d
```

После запуска приложения проверьте учебные данные и сохраните дамп:

```sh
docker compose -p polyclinic-review exec -T db pg_dump -U polyclinic -d polyclinic --no-owner --no-privileges -f /tmp/polyclinic.sql
docker compose -p polyclinic-review cp db:/tmp/polyclinic.sql ./polyclinic.sql
docker compose -p polyclinic-review down
```

Команды рассчитаны на реквизиты из `.env.example`. Если порт 18089 занят, задайте свободный. В PowerShell задайте порт отдельно через `$env:APP_PORT`. [Параметры pg_dump](https://www.postgresql.org/docs/17/app-pgdump.html)

## Упаковка

Нужны JDK 21 и Python 3.10 или новее.

```sh
python3 tools/package_coursework.py --version v1.0 --report report.pdf --screencast screencast.mp4 --database-dump polyclinic.sql
```

Команда создаёт `dist/polyclinic-v1.0/` с ZIP, PDF, видео и файлом `SHA256SUMS`. В ZIP входят JAR, исходники, Gradle Wrapper, Compose, SQL-миграции, дамп и [инструкция запуска](reviewer.md). JAR собирается из исходников, которые попадут в архив.

Распакуйте ZIP в отдельную папку. Проверьте запуск с пустой базой, восстановление дампа и воспроизведение видео. Откройте PDF и проверьте оформление. Для новой сборки укажите другую версию.

Пробный запуск упаковки без PDF, видео и дампа:

```sh
python3 tools/package_coursework.py --version v0.0.1 --draft
```
