<div align="center">

<img src="docs/title.png" width="520" alt="HiSplash" />

**Настраиваемые сплэши главного меню для Minecraft Fabric и Quilt**

[English](README.md) | [Русский](README.ru.md)

![Loaders](https://img.shields.io/badge/loaders-Fabric%20|%20Quilt-dbd0b4?style=flat-square)
![Minecraft](https://img.shields.io/badge/minecraft-1.20.1%20|%201.21.x%20|%2026.x-5b8731?style=flat-square)
![Client](https://img.shields.io/badge/side-client-4f9ec4?style=flat-square)
![License](https://img.shields.io/badge/license-All%20Rights%20Reserved-b06c1e?style=flat-square)

</div>

Управляйте своими `.txt`-списками сплэшей во встроенном редакторе с живым превью, перетаскиванием файлов, включением/выключением списков в один клик, выбором цвета и сменой по клику. Работает на клиенте без обязательных зависимостей кроме Fabric Loader или Quilt Loader.

## Демонстрация

| Свои сплэши и цвета | Смена по клику |
| :---: | :---: |
| ![Свои сплэши](docs/custom.gif) | ![Смена по клику](docs/click_cycle.gif) |

| Цвет сплэша | Пульсация |
| :---: | :---: |
| ![Цвет сплэша](docs/colors.gif) | ![Пульсация](docs/animation.gif) |

### Настройки и редактор

| Настройки | Редактор сплэшей |
| :---: | :---: |
| ![Настройки HiSplash](docs/settings.ru.png) | ![Редактор HiSplash](docs/editor.ru.png) |

## Возможности

- Встроенный **Редактор сплэшей**: создавайте, редактируйте и удаляйте `.txt`-файлы прямо в игре с живым наклонным превью
- Перетаскивайте `.txt`-файлы прямо в окно редактора для импорта в `config/hisplash/`
- Включение и выключение любого файла в один клик (`ВКЛ`/`ВЫКЛ`) без удаления с диска
- Кнопки вставки форматов (`%player%`, `&a`-`&r`, `#hex`) прямо в позицию курсора
- Режимы **Смешанно**, **Свои** и **Ванильные** (если своих нет, используются ванильные)
- Поддержка комментариев `#`, кодов `&0`-`&f`, `&l`, `&o`, `&n`, `&m`, `&r` и HEX-цветов `&#RRGGBB`
- Смена сплэша на главном меню по клику мышью
- Режим без повторов, праздничные сплэши, `<НИК> IS YOU!`, выбор базового цвета и отключение пульсации
- Настройки через опциональные **Mod Menu** + **YetAnotherConfigLib (YACL)** с анимированным превью каждой опции
- Русский и английский языки

## Скачать

| Minecraft | Fabric / Quilt JAR | Java |
| --- | --- | :---: |
| `26.4`, `26.4.1` | `hisplash-1.0.0+mc26.4.jar` | 25 |
| `26.3` | `hisplash-1.0.0+mc26.3.jar` | 25 |
| `26.2` | `hisplash-1.0.0+mc26.2.jar` | 25 |
| `26.1` .. `26.1.2` | `hisplash-1.0.0+mc26.1.jar` | 25 |
| `1.21.11` | `hisplash-1.0.0+mc1.21.11.jar` | 21 |
| `1.21.4` | `hisplash-1.0.0+mc1.21.4.jar` | 21 |
| `1.21.1` | `hisplash-1.0.0+mc1.21.1.jar` | 21 |
| `1.20.1` | `hisplash-1.0.0+mc1.20.1.jar` | 17 |

- Нужный JAR лежит во вкладке **Releases**. Обязательных зависимостей кроме Fabric Loader или Quilt Loader нет.
- **Quilt**: использует те же самые JAR (`0.30.2+` для `1.20.1` .. `26.3`; `0.31.0-beta.9+` для `26.4` и `26.4.1`).

## Настройки

Открываются в **Mod Menu -> HiSplash -> Configure** либо в файле `config/hisplash.json`:

| Параметр | По умолчанию | Описание |
| --- | :---: | --- |
| `sourceMode` | `MIXED` | `MIXED`, `CUSTOM` или `VANILLA` |
| `showHolidaySplashes` | `true` | Особые надписи на Рождество, Новый год и Хэллоуин |
| `showPlayerNameSplash` | `true` | Редкая надпись `<НИК> IS YOU!` |
| `shuffleBag` | `true` | Показывать каждый сплэш по разу перед повтором |
| `clickToCycle` | `true` | Нажать на сплэш, чтобы сменить его |
| `splashColor` | `#FFFF00` | Базовый цвет надписи |
| `pulseAnimation` | `true` | Классическая анимация покачивания |
| `disabledFiles` | `[]` | Файлы в `config/hisplash/`, временно выключенные без удаления |

Кладите UTF-8 `.txt`-файлы в папку `config/hisplash/` или перетаскивайте прямо в **Редактор сплэшей** (один сплэш на строку; строки с `#` игнорируются). Горячие клавиши редактора: `Ctrl+Tab` / `Ctrl+PageUp`/`PageDown` переключение файлов, `Ctrl+N` новый файл, `Ctrl+S` сохранить. Старые параметры `splashFile` и `customSplashes` продолжают поддерживаться.

## Лицензия

All Rights Reserved (Source-Available), см. [LICENSE](LICENSE). (c) 2026 Ambar-Bochka Team.
