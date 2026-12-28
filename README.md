# CRYPTO INTELLIGENCE · Android MVP

第一阶段 Android 原生行情应用工程，采用 Kotlin、Jetpack Compose 和免费公开行情接口。

## 当前版本包含
- 深色科技风行情首页
- 无需登录
- Binance 公共现货 24 小时行情
- USDT 交易对筛选，并按成交额排序
- 币种搜索
- 每 15 秒自动刷新，支持手动刷新
- 网络错误提示

## 运行环境
- Android Studio 稳定版
- JDK 17
- Android SDK Platform 35
- Gradle 8.9（GitHub Actions 会自动安装）

## 本地运行
用 Android Studio 打开项目根目录，等待 Gradle Sync 后运行 `app`。

## 自动构建 APK
仓库包含 `.github/workflows/android-apk.yml`。将本工程文件和文件夹上传到 GitHub 仓库根目录并提交到 `main`，或在 Actions 页面手动运行 `Android APK` 工作流。

构建成功后，进入对应 Actions 运行记录，在 Artifacts 下载 `crypto-intelligence-debug-apk`，解压得到 `app-debug.apk`。

## 当前边界
这是行情 MVP，不是完整的 CRYPTO INTELLIGENCE 终版。当前尚未实现：
- CoinGecko 全市场资产目录及跨交易所去重
- K 线历史与图表
- 新闻、政策和公开人物动态聚合
- AI 多周期分析、交易区间、止盈止损与置信度
- 信号回测、后台服务和推送

当前数据来自 Binance 公共现货接口，因此只覆盖 Binance 可交易的现货交易对，不等于全球所有加密资产。免费接口可能有频率和可用性限制。应用不执行交易，不应将展示内容视为投资建议。
