# Lemme · 中英法词典

在 Android 上读英语和法语，遇到不认识的词，按原样输入就能查。Lemme 先显示本地释义，再从中文维基词典补充在线释义。没有网络也能查内置词库和个人词典。

[下载 Android 测试版](https://github.com/sinonchum/lemme/releases) · [报告词条或应用问题](https://github.com/sinonchum/lemme/issues)

## 从一个词开始

- 输入 `went`、`children` 或 `chevaux`，查看原形 `go`、`child` 或 `cheval` 的释义。
- 输入 `pain`，在「融合」里对照英语的“疼痛”和法语的“面包”。只想看一种语言时，直接切换「中英」或「中法」。
- 输入 `repasser`，查看中文义项和双语例句，再点「查看变位表」按语式和时态浏览。
- 输入 `rogue state`，点英音或美音旁的扬声器听读音。音标随词库覆盖而异，短语没有整条音标时会分词标注，不能反映所有连读和重音变化。

输入时在本机联想，点候选或提交查询打开词条。支持中文反查、系统选词查词、生词收藏和复习。

## 网络和语音

**联网查词默认开启。** 打开词条时，Lemme 会通过 HTTPS 将查询词或词头发送给[中文维基词典](https://zh.wiktionary.org/)，包括从个人词典打开的词头。对方可以看到请求 IP。在线结果按语言筛选并链接到原词条，可能与内置释义重复；网络不可用时可继续阅读本地结果。查阅保密词汇前，请在「设置 → 联网查词」关闭此功能。

朗读使用 Android 系统文字转语音服务，选择设备上已安装的对应地区离线声音。可在「设置 → 离线语音包」自行安装英式英语、美式英语或法国法语。可选语音和下载方式取决于设备与语音引擎。拍照识别首次使用可能需要 Google Play 服务下载模型。

## 导入个人词典

在「设置 → 我的词典」选择语言并导入合法持有的 **UTF-8 TSV** 或 **StarDict 纯文本 ZIP**。TSV 每行一条，词头和释义之间用一个制表符分隔。[下载示例 TSV](https://github.com/sinonchum/lemme/releases/download/v3.1.0-alpha.1/Lemme-demo.tsv)。词典文件保存在本机，不会整包上传，可单独停用或移除。暂不支持 MDX/MDD。

## 安装与构建

Android 8.0 及以上。请在 Releases 中选择预发布版的 `.apk`，不要下载源码压缩包。测试包使用调试签名；遇到签名冲突时不要直接卸载，以免丢失本地数据。

使用 JDK 17、Android SDK 37.2 和仓库中的 Gradle Wrapper。本文对应 3.2 测试版，请检出对应标签而非旧版主线：

```sh
git clone --branch v3.2.0-alpha.1 https://github.com/sinonchum/lemme.git
cd lemme
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

输出：`app/build/outputs/apk/debug/app-debug.apk`。Windows 可使用 `gradlew.bat`。

## 数据与许可

应用代码使用 [MIT](LICENSE)。词典数据、音标和字体各自保留原许可，不随代码统一授权。内置数据包括 CC-CEDICT、CFDICT、中文维基词典、FreeDict、Ouimot 和 ipa-dict。详见[测试版数据声明](https://github.com/sinonchum/lemme/blob/v3.2.0-alpha.1/data/licenses/NOTICE.txt)、应用内「数据许可」及 [Gelasio 字体许可](third_party/gelasio/OFL.txt)。在线摘录来自中文维基词典贡献者，按 [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) 使用，摘取义项并调整排版。
