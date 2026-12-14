# Flexa

离线中英、中法词典，附一小部分英法短译。Android 原生应用，词典本身不需要网络。

A small offline Chinese–English and Chinese–French dictionary for Android, with a shorter English–French set. The dictionary itself does not use the network.

作者 / Author: Simon QIN ([sinonchum](https://github.com/sinonchum))

## 它是什么

Flexa 用 Kotlin、Jetpack Compose 和 Material 3 写成。`minSdk` 26，`targetSdk` 37，安装包 id 是 `app.flexa.dictionary`。源码包名是 `app.cijing`。界面默认中文，可在设置里换成 English。

功能：

- 离线搜索，自动判断中文、拼音、英语、法语；支持前缀，结果很少时做有限的编辑距离；保留搜索历史。
- 拼音可无调、数字调或声调符号（`zhongguo`、`zhong1guo2`、`zhōngguó`）。简体和繁体都入库、都可搜。
- 法语动词的主要时态与语式。可以从释义里的不定式打开，也可以从变位形式搜回原形（`allons` → `aller`）。
- 词条附例句。
- 用系统 `TextToSpeech` 朗读中文、英语、法语。没有安装对应语音时，页面会说明。
- 生词本和闪卡。用户数据用 Room。复习是简化的 SM-2。
- 系统选词菜单（`ACTION_PROCESS_TEXT`）、可选的剪贴板建议（默认关）、拍照或相册查词。

拍照查词使用 Google Play 服务里的中文识别模型，没有把模型打进安装包。第一次识别需要联网下载该模型；之后可以离线。没有 Play 服务时，拍照页会说明原因，搜索、朗读、变位和生词本仍然可用。`INTERNET` 权限只为这一次下载。

## What it is

Flexa is a native Android app written with Kotlin, Jetpack Compose, and Material 3. `minSdk` is 26, `targetSdk` is 37, and the install id is `app.flexa.dictionary`. Sources live in the `app.cijing` package. The UI defaults to Chinese and can be switched to English in settings.

Features:

- Offline search with automatic language detection, prefix match, a short edit-distance fallback, and search history.
- Pinyin with or without tones (`zhongguo`, `zhong1guo2`, `zhōngguó`). Traditional and simplified forms are both stored and both searched.
- French conjugation for the main moods and tenses, from an infinitive in a gloss or from a conjugated form (`allons` → `aller`).
- Example sentences on entries.
- Offline speech through Android `TextToSpeech` for Chinese, English, and French. If that voice is missing, the entry says so.
- A wordbook and flashcards. User data is Room. Review uses a small SM-2-style schedule.
- Copy-to-lookup from the text-selection menu (`ACTION_PROCESS_TEXT`), an optional clipboard suggestion (off by default), and photo or camera lookup.

Camera lookup uses the unbundled Play services Chinese recognizer. It is not baked into the APK. The first scan needs a network connection so Play services can download that model; later scans can run offline. Without Play services, the camera screen explains why, and search, speech, conjugation, and the wordbook still work. The `INTERNET` permission exists only for that download.

## 界面 / Screenshots

查词、词条、法语变位、生词本、复习，以及深色词条。这些图由 JVM 上的 Roborazzi 渲染，不是模拟器截图。

Lookup, an entry, French conjugation, the wordbook, review, and a dark entry. These frames are Roborazzi renders from the JVM, not emulator screenshots.

| 查词 Lookup | 词条 Entry |
| --- | --- |
| ![Lookup](docs/screenshots/home-search.png) | ![Entry 中国](docs/screenshots/entry-china.png) |

| 变位 Conjugation | 生词本 Wordbook |
| --- | --- |
| ![aller](docs/screenshots/conjugation-aller.png) | ![Wordbook](docs/screenshots/wordbook.png) |

| 复习 Review | 深色 Dark |
| --- | --- |
| ![Review](docs/screenshots/review-card.png) | ![Dark entry](docs/screenshots/entry-china-dark.png) |

## 构建 / Build

需要 JDK 17+、Android SDK Platform 37.2、Build-Tools 36。

Requires JDK 17+, Android SDK platform 37.2, and build-tools 36.

```bash
export ANDROID_HOME="$HOME/android-sdk"   # or set sdk.dir in local.properties
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

调试包 / Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

`compileSdk` 是 37.2，因为当前 Jetpack Compose 要求这个平台。Release 打开 R8 和资源压缩，并用 debug 证书签名，这样没有私有密钥也能打出 release 包。不要把 keystore、`local.properties` 或 APK 提交进仓库。

`compileSdk` is 37.2 because current Jetpack Compose requires that platform. Release builds turn on R8 and resource shrinking and are signed with the debug key, so they can be produced without a private keystore. Do not commit a keystore, `local.properties`, or APKs.

预构建数据库已经在 `app/src/main/assets/dict.db.gz`（约 25 MB，低于 GitHub 单文件 100 MB 上限）。平常的 `assembleDebug` 不会重新下载语料。AGP 打包时会解开 `*.gz`，运行时资源名是 `dict.db`。第一次启动把这份 SQLite 复制到应用私有目录。

The prebuilt database is already at `app/src/main/assets/dict.db.gz` (about 25 MB, under GitHub’s 100 MB file limit). A normal `assembleDebug` does not re-download corpora. AGP unpacks `*.gz` assets while packaging; at runtime the asset is named `dict.db`. The first launch copies that SQLite file into app storage.

条目 / Counts: CC-CEDICT 125,589, CFDICT 56,299, English–French short phrases 1,699, example sentences 58,938, French infinitives indexed for conjugation 3,816.

### 重建数据 / Rebuild the data

```bash
python3 tools/build_dictionary.py
```

只需 Python 3.11+ 标准库。脚本下载 CC-CEDICT、CFDICT 和 Tatoeba 句库，再写出 gzip 的 SQLite（FTS4）、`verbs.txt` 和许可说明。原始下载留在 `tools/cache/`，不纳入版本库；那份缓存可以超过 100 MB。使用 FTS4 而不是 FTS5，是为了在 API 26 上也能打开。

Python 3.11+ and the standard library are enough. The script downloads CC-CEDICT, CFDICT, and the Tatoeba exports, then writes the gzip SQLite (FTS4), `verbs.txt`, and the license notices. Raw downloads stay in `tools/cache/` and are not committed; that cache can exceed 100 MB. FTS4 is used instead of FTS5 so the file opens on API 26.

### 测试 / Tests

```bash
./gradlew testDebugUnitTest
```

单测覆盖拼音规范化、语言判断、变位检索（含 `allons` → `aller`）和复习间隔。界面截图测试在 `app/src/test/java/app/cijing/ui/FlexaScreenshots.kt`。

Unit tests cover pinyin normalization, language detection, conjugation lookup (including `allons` → `aller`), and the review schedule. UI frames are recorded by `app/src/test/java/app/cijing/ui/FlexaScreenshots.kt`.

## 许可 / Licenses

**应用代码是 MIT**，见 [`LICENSE`](LICENSE)。版权归 Simon QIN。词典数据、例句和字体不适用 MIT，各自保留原来的许可。

**Application code is MIT.** See [`LICENSE`](LICENSE). Copyright Simon QIN. Dictionary data, example sentences, and the bundled font are not under MIT; each keeps its own license.

| 来源 Source | 内容 Content | 许可 License |
| --- | --- | --- |
| [CC-CEDICT](https://www.mdbg.net/chinese/dictionary?page=cc-cedict) / MDBG, from Paul Denisowski’s CEDICT | 汉英 Chinese–English | CC BY-SA 4.0 |
| [CFDICT](https://chine.in/mandarin/dictionnaire/CFDICT/) / David Houstin, Chine Informations, 14 Dec 2024 | 汉法 Chinese–French | CC BY-SA 3.0 |
| [Tatoeba](https://tatoeba.org/en/terms_of_use) contributors | 短例句，以及从短句对抽出的英法词头。Short examples, and English–French headwords taken from short pairs | CC BY 2.0 FR |
| [Gelasio](https://github.com/SorkinType/Gelasio) / Eben Sorkin | 西文词头与例句用的字体。度量上对齐 Georgia。Latin headwords and examples. Georgia-metric. | SIL Open Font License 1.1 |

数据库是改编后的汇编：做了结构化、加了检索键，例句只保留短句，每个词头最多两条。CC BY-SA 部分的改编仍以 CC BY-SA 提供。Tatoeba 句子仍是 CC BY 2.0 FR。原文头部和完整说明在 `data/licenses/` 与 `app/src/main/assets/NOTICE.txt`，应用内「数据许可」页也有一份。Gelasio 的 OFL 全文在 `third_party/gelasio/OFL.txt`。中文界面用系统字体。

The database is an adapted compilation: rows were normalized, search keys were added, and only short sentences were kept (at most two per headword). Adaptations of the CC BY-SA dictionaries stay under CC BY-SA. Tatoeba sentences remain CC BY 2.0 FR. Headers and the full notice are in `data/licenses/` and `app/src/main/assets/NOTICE.txt`, and on the in-app data-license screen. The Gelasio OFL text is `third_party/gelasio/OFL.txt`. Chinese uses the system face.

法语变位表由应用内的语法规则生成（规则动词、词干变化的 -er 动词，以及主要不规则动词族），不是 Wiktionary 或语法书的复制。

French conjugation tables are generated by grammar rules in the app (regular paradigms, stem-changing *-er* verbs, and the main irregular families). They are not a copy of Wiktionary or a published conjugation book.
