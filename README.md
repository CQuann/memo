# Memo

Личный архив коротких записей и фотографий. Записи создаются на Android и синхронизируются с сервером на домашнем компьютере. Лента, галерея и события используют одну историю.

На Android можно создавать текстовые записи офлайн и читать их в ленте по дням. Сервер отвечает на проверку доступности. Первая тестовая версия `v0.1.0` появится после проверки сохранения записи с фото офлайн и синхронизации по домашней сети.

## Структура

| Путь | Назначение |
|---|---|
| [android/](android/) | Kotlin и Jetpack Compose. Записи хранятся в Room. |
| [server/](server/) | Python и FastAPI. Для метаданных запланирована SQLite, для оригиналов фото — отдельный каталог данных. Веб-панель будет частью этого сервера. |
| [docs/architecture.md](docs/architecture.md) | Границы компонентов и критерии первой тестовой версии. |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Ветки, проверки, версии и откат. |
| [.github/workflows/ci.yml](.github/workflows/ci.yml) | Сборка и lint Android, запуск сервера и HTTP-проверка. |

## Запуск каркаса

### Android

Нужны JDK 17 или 21, Android SDK Platform 36 и Build Tools 35.0.0. В Android Studio открой папку `android/` и выбери телефон или эмулятор. Gradle Wrapper загрузит Gradle 8.13 и проверит контрольную сумму. Минимальная версия устройства — Android 8.0 (API 26).

Из корня репозитория можно собрать APK и запустить lint.

```powershell
.\android\gradlew.bat -p android :app:assembleDebug :app:lintDebug
```

Файл сборки появится по пути `android/app/build/outputs/apk/debug/app-debug.apk`.

Для проверки на устройстве включи авиарежим, добавь две текстовые записи, закрой Memo и открой снова. Обе записи должны остаться в ленте. Кнопка сохранения для пустого текста недоступна.

С подключенным эмулятором или телефоном можно запустить проверку Room.

```powershell
.\android\gradlew.bat -p android :app:connectedDebugAndroidTest
```

### Сервер на Windows

Нужен Python 3.12 или 3.13. Из корня репозитория в PowerShell:

```powershell
Set-Location server
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn memo_server.main:app --host 127.0.0.1 --port 8080
```

Открой [страницу проверки сервера](http://127.0.0.1:8080/health). Ожидается ответ `{"status":"ok"}`. На Linux и macOS используй `python3` для создания окружения и `.venv/bin/python` для запуска.
