# iOS: сборка на Mac

Весь код приложения — в `shared`, он общий с Android. Папка `iosApp` — только оболочка,
как `androidApp`: точка входа, Info.plist, иконка, права.

| Android (`androidApp`)                         | iOS (`iosApp`)                                      |
|-----------------------------------------------|-----------------------------------------------------|
| `MainActivity.kt` — Koin, `App()`, ссылки     | `iosApp/iOSApp.swift`                               |
| `AndroidManifest.xml` — разрешения, ссылки    | `iosApp/Info.plist`, `iosApp/iosApp.entitlements`   |
| `res/` — иконка, название                     | `iosApp/Assets.xcassets`, `CFBundleDisplayName`     |
| `build.gradle.kts` — id, версия               | `project.yml`                                       |

## 1. Один раз на Mac

```bash
brew install xcodegen
cd mebelshow-mobile/iosApp
xcodegen              # создаёт iosApp.xcodeproj
open iosApp.xcodeproj
```

Нужны Xcode и JDK 17, Android SDK не нужен. Первая сборка долгая: Gradle собирает Kotlin.

В Xcode → target iosApp → Signing & Capabilities: выбрать Team (или вписать `DEVELOPMENT_TEAM`
в `project.yml` и снова запустить `xcodegen`).

## 2. Ссылки mebelshow.com в приложении (Universal Links)

Права в приложении уже есть (`iosApp.entitlements`). На сервере нужен файл
`https://mebelshow.com/.well-known/apple-app-site-association` (без расширения, `Content-Type: application/json`):

```json
{
  "applinks": {
    "details": [{
      "appIDs": ["TEAMID.com.mebelshow.app"],
      "components": [
        { "/": "/mahsulot/*" }, { "/": "/dokon/*" }, { "/": "/dokonlar" },
        { "/": "/katalog*" }, { "/": "/chegirmalar" }, { "/": "/search" }, { "/": "/sevimlilar" }
      ]
    }]
  }
}
```

`TEAMID` — Team ID из Apple Developer. Пути те же, что в AndroidManifest.xml.

## 3. Проверить на iPhone

- Поиск → 📷 → «Сфотографировать» и «Выбрать из галереи».
- Выключить интернет → снизу плашка «Нет интернета».
- Товар → «Позвонить», Telegram, WhatsApp, «Поделиться».
- Просмотр фото товара → значки часов и батареи белые.
- Ссылка на товар из Telegram → открывается в приложении.

Камеру проверять на настоящем iPhone: в симуляторе её нет, там сразу откроется галерея.
