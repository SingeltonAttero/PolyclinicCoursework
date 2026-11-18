# Поликлиника

Учебное веб-приложение для курсового проекта ТУСУР по базам данных, вариант 8. Сейчас есть стартовая страница и подключение к PostgreSQL. Первый запланированный сценарий работы с данными — создание карточки пациента.

## Запуск

Нужен Docker с Compose v2.

```sh
docker compose up --build -d
docker compose logs app
```

Откройте [127.0.0.1:8088](http://127.0.0.1:8088). Если порт занят, скопируйте `.env.example` в `.env` и измените `APP_PORT`.

```sh
docker compose down
```

PostgreSQL доступен внутри сети Compose. Данные хранятся в именованном томе и остаются после остановки.

## Сборка

С JDK 21 выполните `./gradlew build`. В Windows используйте `gradlew.bat build`. Готовый JAR появится в `build/libs/polyclinic.jar`.

- [Запуск JAR и восстановление базы](docs/reviewer.md)
- [Сборка архива для сдачи](docs/delivery.md)
- [Требования курсовой](docs/coursework-requirements.md)
