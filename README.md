# Flexa

Offline dictionary for Chinese–English, Chinese–French, and a smaller English–French set. Search, pinyin, French conjugation, example sentences, on-device speech, a wordbook with simple spaced repetition, text-selection lookup, and photo lookup. Nothing in the dictionary itself needs a network.

界面默认中文，可在设置里换成 English。

安装包 id 是 `app.flexa.dictionary`（2.0.0）。Kotlin 包名仍是 `app.cijing`，所以这个版本会装成新应用，不会覆盖以前的 `app.cijing`。

## Build the app

Requirements: JDK 17+, Android SDK platform 37.2, build-tools 36.

```bash
export ANDROID_HOME="$HOME/android-sdk"   # or write sdk.dir into local.properties
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

`minSdk` is 26. `targetSdk` is 37 (Android 17). `compileSdk` is 37.2 because the current Compose libraries require that platform. Release builds enable R8 and resource shrinking and are signed with the debug key so they can be produced without a private keystore.

The prebuilt database is already in `app/src/main/assets/dict.db.gz`. A normal debug build does not re-download dictionary data.

AGP unpacks `*.gz` assets while packaging, then the APK zip compresses the SQLite. At runtime the asset is named `dict.db`. The first launch copies that stream into app storage.

Measured with this tree:

| Artifact | Size |
| --- | --- |
| SQLite before packaging | 53,841,920 bytes (51.4 MiB) |
| `dict.db.gz` in the repo | 25,708,613 bytes (24.5 MiB) |
| SQLite stored inside the APK | 27,670,258 bytes deflated |
| Debug APK | 43.5 MB |
| Release APK (R8, resource shrinking, debug key) | 27,891,747 bytes (26.6 MiB) |

Counts: CC-CEDICT 125,589, CFDICT 56,299, English–French short phrases 1,699, example sentences 58,938, French infinitives indexed for conjugation 3,816.

## Rebuild the data

```bash
python3 tools/build_dictionary.py
```

Python 3.11+ and the standard library are enough (`tools/requirements.txt`). The script downloads CC-CEDICT, CFDICT, and the Tatoeba sentence exports, then writes:

- `app/src/main/assets/dict.db.gz` — SQLite, gzip, FTS4 on folded glosses
- `app/src/main/assets/dict.version`
- `app/src/main/assets/verbs.txt`
- `app/src/main/assets/NOTICE.txt` and `data/licenses/`

Raw downloads stay in `tools/cache/` and are not committed. The gzip is what we commit; packaging and first launch are described above.

FTS4 is used instead of FTS5 so the file opens on API 26. Android’s SQLite did not ship FTS5 on every release this app still supports.

## What is in v1

- Offline search in every direction, with automatic language detection, prefix match, a short edit-distance fallback, and search history.
- Pinyin with or without tone numbers or tone marks (`zhongguo`, `zhong1guo2`, `zhōngguó`). Traditional and simplified are both stored and both searched.
- French conjugation for the main moods and tenses, opened from a French infinitive in a gloss and from a conjugated form (`allons` → `aller`).
- Example sentences on entries.
- Speech through Android `TextToSpeech` for Chinese, English, and French. If that voice is not installed, the entry says so.
- Wordbook and flashcards. User data is Room. Review uses a small SM-2-style schedule.
- `ACTION_PROCESS_TEXT` on the text-selection menu, an optional clipboard suggestion (off by default), and photo or camera lookup.

## Camera lookup and size

The Chinese recognizer is the unbundled Play services model (`play-services-mlkit-text-recognition-chinese`), not a model baked into the APK. The published “bundled” Chinese artifact is only a small API wrapper and still depends on Play services; it does not contain a self-contained Chinese model small enough to ship beside this dictionary. Bundling a real Chinese OCR model would add a large binary on top of the ~25 MB dictionary and push the install toward the size limit, while many of those models still expect Play services.

The first camera lookup needs a network connection so Play services can download the Chinese model (it also reads Latin text). After that, recognition can run offline. Search, speech, conjugations, and the wordbook never use the network. If the phone has no Play services, camera lookup explains that and the rest of the app still works. The test device is an OPPO Find X9 Ultra; a mainland build without Play services will hit that message.

Internet permission exists only for that one-time model download.

## Tests

```bash
./gradlew testDebugUnitTest
```

Unit tests cover pinyin normalization (toneless, numbered, tone marks, ü), language detection, conjugation lookup (`allons` → `aller`, regular and irregular paradigms), and the review schedule.

## Licenses

Application code is Apache-2.0. See `LICENSE`. The dictionary data is not covered by that license.

| Source | Content | License |
| --- | --- | --- |
| [CC-CEDICT](https://www.mdbg.net/chinese/dictionary?page=cc-cedict) / MDBG, from Paul Denisowski’s CEDICT | Chinese–English | CC BY-SA 4.0 |
| [CFDICT](https://chine.in/mandarin/dictionnaire/CFDICT/) / David Houstin, Chine Informations, 14 Dec 2024 | Chinese–French | CC BY-SA 3.0 |
| [Tatoeba](https://tatoeba.org/en/terms_of_use) contributors | Short example sentences, and English–French headwords taken from single-word pairs | CC BY 2.0 FR |

The database is an adapted compilation: rows were normalized, search keys were added, and only short sentences were kept (at most two per headword). CC BY-SA material stays under CC BY-SA. Tatoeba sentences stay CC BY 2.0 FR. Headers and the full notice are in `data/licenses/` and on the in-app 数据许可 screen.

French conjugation tables are generated by grammar rules in the app (regular paradigms, stem-changing *-er* verbs, and the main irregular families). They are not a copy of Wiktionary or a published conjugation book. The full kaikki.org French dump was not shipped; it is far larger than this dictionary.

## 构建应用

需要 JDK 17 或更高版本、Android SDK Platform 37.2、Build-Tools 36。

```bash
export ANDROID_HOME="$HOME/android-sdk"
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

调试包路径：`app/build/outputs/apk/debug/app-debug.apk`。

`minSdk` 26，`targetSdk` 37（Android 17）。`compileSdk` 为 37.2，因为当前 Jetpack Compose 要求这个平台。Release 打开 R8 与资源压缩，并用 debug 证书签名，这样没有私有密钥也能打出 release 包。安装包 id 是 `app.flexa.dictionary`。

预构建数据库在 `app/src/main/assets/dict.db.gz`。平常执行 `assembleDebug` 不会重新下载词典。

AGP 打包时会解开 `*.gz`，再由 APK 的 zip 压缩 SQLite。运行时资源名是 `dict.db`。第一次启动把这股数据复制到应用私有目录。

本次构建的体积：

| 文件 | 大小 |
| --- | --- |
| 打包前的 SQLite | 53,841,920 字节（51.4 MiB） |
| 仓库里的 `dict.db.gz` | 25,708,613 字节（24.5 MiB） |
| APK 内压缩后的 SQLite | 27,670,258 字节 |
| Debug APK | 43.5 MB |
| Release APK（R8、资源压缩、debug 签名） | 27,891,747 字节（26.6 MiB） |

条目：CC-CEDICT 125,589，CFDICT 56,299，英法短译 1,699，例句 58,938，纳入变位索引的法语不定式 3,816。

## 重建数据

```bash
python3 tools/build_dictionary.py
```

只需 Python 3.11+ 标准库。脚本会下载 CC-CEDICT、CFDICT 和 Tatoeba 句库，并生成 gzip 的 SQLite（含 FTS4）、动词表和许可说明。原始文件留在 `tools/cache/`，不纳入版本库。提交的是 gzip；打包和首次启动见上文。

使用 FTS4 而不是 FTS5，是为了在 API 26 上也能打开。这个范围内并不是每个 Android 版本都带 FTS5。

## 功能

- 离线搜索，自动判断中文、拼音、英语、法语；支持前缀，结果很少时做有限的编辑距离；保留搜索历史。
- 拼音可无调、数字调或声调符号。简体和繁体都入库、都可搜。
- 法语动词的主要时态与语式。可以从释义里的不定式打开，也可以从变位形式搜回原形（`allons` → `aller`）。
- 词条附例句。
- 用系统 `TextToSpeech` 朗读中文、英语、法语。没有安装对应语音时，页面会说明。
- 生词本和闪卡。用户数据用 Room。复习是简化的 SM-2。
- 系统选词菜单（`ACTION_PROCESS_TEXT`）、可选的剪贴板建议（默认关）、拍照或相册查词。

## 拍照查词与体积

中文识别用的是 Play 服务里的模型，没有把模型打进 APK。当前名为 bundled 的中文识别包只是很小的接口层，仍然依赖 Play 服务，并没有一份可以单独塞进词典、体积又合适的中文模型。若再塞进真正的中文 OCR 模型，会在大约 25 MB 的词典之外再增加一大块，安装包会明显变大。

第一次拍照需要联网，让 Play 服务下载中文模型（同时能读拉丁字母）。下载完成后可以离线识别。搜索、朗读、变位和生词本不使用网络。手机没有 Play 服务时，拍照页会说明原因，其余功能照常离线使用。测试机是 OPPO Find X9 Ultra；没有 Play 服务的国行系统会看到这条说明。

`INTERNET` 权限只为这一次模型下载。

## 测试

```bash
./gradlew testDebugUnitTest
```

单测覆盖拼音规范化、语言判断、变位检索，以及复习间隔。

## 许可

应用代码为 Apache-2.0，见 `LICENSE`。词典数据不适用这份许可。

| 来源 | 内容 | 许可 |
| --- | --- | --- |
| [CC-CEDICT](https://www.mdbg.net/chinese/dictionary?page=cc-cedict) / MDBG，源自 Paul Denisowski 的 CEDICT | 汉英 | CC BY-SA 4.0 |
| [CFDICT](https://chine.in/mandarin/dictionnaire/CFDICT/) / David Houstin，Chine Informations，2024-12-14 | 汉法 | CC BY-SA 3.0 |
| [Tatoeba](https://tatoeba.org/en/terms_of_use) 贡献者 | 短例句，以及从单词句对抽出的英法词头 | CC BY 2.0 FR |

数据库是改编后的汇编：做了结构化、加了检索键，例句只保留短句，每个词头最多两条。CC BY-SA 部分仍以 CC BY-SA 提供。Tatoeba 句子仍是 CC BY 2.0 FR。原文头部和完整说明在 `data/licenses/`，应用内「数据许可」页也有一份。

法语变位表由应用里的语法规则生成（规则动词、词干变化的 -er 动词，以及主要不规则动词族），不是 Wiktionary 或语法书的复制。没有附带 kaikki.org 的整份法语导出，那份数据比这本词典大得多。
