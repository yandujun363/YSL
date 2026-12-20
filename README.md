# YSL — YuanShen Launcher

一个 Java 17 的**单 jar 原神启动器**。界面按照 HMCL 3.17 的主窗口源码结构重做，
米哈游 API 交互参考 Snap.Hutao.Remastered；不注入、不写注册表，统一通过
`login_auth_ticket=<ticket>` 参数登录，方便切换账户。

![YSL 主页](docs/screenshot-home.png)

![YSL 抽卡分析](docs/screenshot-gacha.png)

> 截图是用 `PreviewRenderer` 离屏渲染的界面预览，演示账户、UID 和抽卡数据都是虚构的；
> 实际窗口会跟随 Windows 缩放。

## 它是什么，不是什么

- **是**：一个只做米哈游账号、启动和抽卡分析的启动器；配置与凭据放在运行目录下的
  `.ysl/`。
- **不是**：不是模组加载器，不注入游戏进程，不读写游戏注册表，不含养成计算器、
  角色面板、成就、背包、Wiki、云同步、自动更新、遥测或插件系统。
- **单 jar**：`dist/YSL.jar` 是完整程序；`dist/YSL.exe` 只是查找 Java 并运行这个
  jar 的外壳，所以仍然需要安装 **Java 17 或更高版本**。

## 功能

### 启动游戏

- 国服官服 / 国际服：用账户 SToken 创建一次性登录票据，以
  `login_auth_ticket=<ticket>` 启动 `YuanShen.exe`（国服）或
  `GenshinImpact.exe`（国际服）。
- 账户区域与客户端区域不一致时拒绝启动，避免拿错票据。
- 支持全屏 / 窗口化（`-screen-fullscreen 0/1`）、无边框
  （`-popupwindow`）、附加启动参数；`login_auth_ticket` 由程序自动附加，
  不允许在附加参数中覆盖。
- 原神客户端带有 `requireAdministrator` 清单，Windows 上直接 `CreateProcess`
  会报 `error=740`（请求的操作需要提升）。YSL 会自动改用 ShellExecute 的
  `runas`（通过 PowerShell `Start-Process -Verb RunAs`）弹出系统 UAC 以管理员
  身份启动游戏；**启动器本身不提权**，取消 UAC 则不会启动。
- 自动检测游戏：优先读 Unity 的 `output_log.txt`，再检查 HoYoPlay /
  官方客户端的常见安装目录；**不使用注册表**。
- 启动后可以自动退出 YSL，也可以保留窗口。

### 账户

- 国服：米游社 App 扫码登录；或粘贴包含 `stuid` / `mid` / `stoken` 的 Cookie。
- 国际服：粘贴包含 `mid` / `stoken` 的 HoYoLAB Cookie；用于启动和 UIGF 导入。
- 多账户：点击账户即可切换当前启动账户；右下角启动面板的菜单也能快速切换。
- 国服账户自动用 SToken 换取 `ltoken_v2`、`cookie_token_v2`，并查询绑定的原神
  角色；多个角色时可选择“主角色”。
- 国际服不提供自动刷新角色；需要时由 UIGF 数据体现 UID。

### 抽卡分析

- **不再要求粘贴祈愿历史链接**（游戏内也无法复制）。在抽卡分析页点击
  **“从账户获取”**：
  1. 用当前国服账户的 SToken 调 `binding/api/genAuthKey` 生成临时 `authkey`；
  2. 再用它调用官方 `getGachaLog`，分页读取 100 / 200 / 301 / 302 / 500 号卡池；
  3. 按记录 `id` 合并进本地 `.ysl/gacha/<UID>.json`。
  临时 `authkey` 只在内存中使用，不写日志、不落盘。
- 请求节奏与 Snap.Hutao.Remastered 一致：每页随机等待 1–2 秒、卡池之间再等 1–2 秒，
  并在遇到本机已有记录时提前停止该卡池的翻页（增量拉取）。遇到
  `retcode=-110`（visit too frequently）时会提示等待并最多自动重试 2 次。
- 国际服暂不支持自动获取（与 Hutao 的 SToken Provider 限制一致）；使用 UIGF 导入。
- 导入 **UIGF 2.2 / 3.x（顶层 `list`）和 4.x（顶层 `hk4e`）**；导出 **UIGF 4.1**。
- 本地按 UID 保存多份记录；角色活动祈愿 301 / 400 合并计算保底；支持卡池筛选、
  总抽数、五星数量、平均出金、当前垫抽、最近 24 个五星出货曲线和五星记录表
  （可点击表头排序）。
- “删除本地记录”只删 `.ysl/gacha/<UID>.json`，不会影响游戏内祈愿历史。

### 实时便笺与签到（国服）

- 读取实时树脂、每日委托、洞天宝钱、周本折扣、参量质变仪、探索派遣。
- 米游社签到；显示今日是否已签到和本月累计签到天数。
- 国服账户会获取并携带 `x-rpc-device_fp`（设备指纹，7 天更新一次，等效于 Hutao 的
  `UserFingerprintService`），以减少 `1034` / `5003` 风控响应。
- 如果米游社要求验证码 / 风控验证（`1034`、`5003` 等），YSL 不会尝试绕过，会给出中文
  提示：请检查米游社 App 是否开启实时便笺权限、登录状态、设备时间和网络，或稍后再试。
- 国际服暂不支持。

### 界面（参考 HMCL 3.17）

查看过 HMCL 3.17 的 `RootPage`、`MainPage`、`Decorator`、`MainWindowPane`、
`AdvancedListItem` / `AdvancedListBox`、`ClassTitle` 以及 `root.css` / `blue.css`
后，重做了以下结构：

- 40px 靛蓝色自定义标题栏（`#5C6BC0`）：左侧应用图标、标题和返回按钮；右侧
  账户管理、帮助、最小化、关闭按钮；可拖动标题栏，双击最大化。
- 半透明深色分类侧栏：`账户` / `游戏` / `通用` 分类标题和分隔线，
  当前账户条目直接显示头像、昵称与 UID，下面用两行列表项进入各功能页。
- 主页只保留全屏背景插画 + 右下角的 **启动游戏** 按钮（带账户菜单），与 HMCL 的
  `MainPage` 布局一致。
- 功能页使用深色内容面板和卡片；配色、选中态和底部启动按钮沿用截图中的 HMCL
  默认蓝色主题。
- `YSL.jar` 不包含任何 HMCL 代码、SVG 图标或壁纸；背景插画
  （`BackgroundArt.java`）由 Java2D 程序化生成，图标（`Icons.java`）为独立绘制。

### 配置与密码保护

所有持久文件都在 **运行目录** 下的 `.ysl/`：

```text
.ysl/
  config.json            # 启动器设置：当前账户、游戏路径、启动参数等
  accounts.json          # 未加密的账户凭据（明文）
  accounts.enc           # 启用密码后的加密账户文件
  gacha/<uid>.json       # 每个 UID 的抽卡记录
  logs/ysl.log           # 本地日志（不记录 token / cookie / authkey）
  cache/
```

- **运行目录**：双击 `YSL.exe` 时是 exe 所在目录（`YSL.exe` 会把工作目录切到这里）；
  手动执行 `java -jar YSL.jar` 时是当前工作目录。也可以用 `--home <目录>` 指定。
- 密码保护可在“设置 → 账户文件”中启用 / 修改 / 关闭：
  - 文件格式以 `YSLV` 开头，使用 **PBKDF2-HMAC-SHA256（210,000 次）** 从密码派生
    256 位密钥，再用 **AES-256-GCM** 加密，头部作为 AAD 参与认证；
  - 启用后明文 `accounts.json` 会被删除，下次启动需要输入密码解锁；
  - **忘记密码无法恢复**，只能删除 `.ysl/accounts.enc` 后重新登录；
  - 它只防“直接把文件拷走”的君子，不防能读取进程内存、记录键盘或控制系统的恶意软件。
- 未启用密码时 `accounts.json` 中的 SToken / LToken / cookie_token 是明文的，请勿
  把 `.ysl/` 分享给别人。

## 运行

需要 **Java 17 或更高版本**（例如 Eclipse Temurin 17/21）。在 Windows 上：

```powershell
java -jar .\dist\YSL.jar
```

或者双击 `dist\YSL.exe`。exe 会按以下顺序寻找 Java：

1. 环境变量 `YSL_JAVA` / `JAVA_HOME` 下的 `bin\javaw.exe`；
2. `PATH` 中的 `javaw.exe` / `java.exe`；
3. 常见 JDK 安装目录（Eclipse Adoptium、Oracle Java、Microsoft OpenJDK、
   Zulu、BellSoft、Corretto、Android Studio JBR 等）。

找不到 Java 17+ 时会弹出提示，不会静默失败。

命令行选项（不启动界面）：

```text
java -jar YSL.jar --version      # 版本
java -jar YSL.jar --data-dir     # 打印 .ysl 绝对路径
java -jar YSL.jar --home <目录>  # 覆盖运行目录
java -jar YSL.jar --help
```

## 使用

1. 在“账户”页点击 **扫码登录**（国服，用米游社 App 扫描）或 **导入 Cookie**
   （国服 / 国际服）。国服账户会自动换取令牌并读取游戏角色。
2. 在“设置”中选择 `YuanShen.exe` 或 `GenshinImpact.exe`，按需设置全屏、无边框、
   附加参数，然后点 **保存设置**。
3. 回到主页，点击右下角 **启动游戏**。点击按钮右侧的箭头可以快速切换账户。
4. 在“抽卡分析”页点击 **从账户获取**，或导入 UIGF 文件；导出、删除都只影响本机数据。
5. 需要时在“设置”里开启账户密码保护；再次启动会先要求解锁。

## 已实现 / 未实现

### 已实现

- 国服官服、国际服 SToken 传参启动（`login_auth_ticket`）
- 国服扫码登录、Cookie / SToken 导入、多账户切换
- SToken → LToken / cookie_token 自动换取，国服角色查询与主角色切换
- 实时便笺、米游社签到（国服）
- 通过账户 SToken 自动获取祈愿记录（国服）
- UIGF 2.2 / 3.x / 4.x 导入、UIGF 4.1 导出、本地多 UID 管理
- 卡池筛选、保底/五星统计、出货曲线、五星记录表
- `.ysl` 数据目录、可选密码加密（PBKDF2 + AES-256-GCM）、本地日志
- HMCL 风格的标题栏、侧栏、主页背景与启动面板
- 单 jar + Windows exe 套壳

### 未实现 / 已知限制

- 注入、插件 / Mod、养成计算器、角色面板、成就、背包、Wiki、云同步、自动更新、
  遥测、注册表管理（启动器自身不提权；游戏需要时通过 UAC 启动游戏）
- B 服登录与启动
- 国际服扫码登录、实时便笺、米游社签到、角色自动查询、自动获取祈愿记录
  （请用 UIGF 导入）
- 米游社验证码 / 极验 / 风控自动处理（触发时请到米游社 App 手动操作）
- 游戏下载 / 更新 / 校验、图形化分辨率设置、多语言、系统托盘
- 密码找回：忘记密码只能删除 `.ysl/accounts.enc` 后重新登录
- 祈愿历史链接粘贴：游戏已不提供可复制的链接，YSL 不再接受链接输入
- 非公开 API 可能随时变化；客户端区域必须与账户区域一致

## 从源码构建

需要 JDK 17+；要生成 `YSL.exe` 还需要 Go 1.21+（没有 Go 时会跳过 exe，只构建 jar）。

Linux / WSL / macOS：

```bash
chmod +x build.sh test.sh run.sh
./test.sh
./build.sh
```

Windows PowerShell：

```powershell
.\test.ps1
.\build.ps1
```

输出：

```text
dist/YSL.jar        # 完整可运行的 fat jar（包含 Gson / ZXing / FlatLaf 与许可证文本）
dist/YSL.exe        # 只负责寻找 Java 并启动 YSL.jar 的 Windows 外壳
```

运行测试：

```bash
./test.sh
```

`ysl.SelfTest` 覆盖配置路径、密码加密生命周期、固定 DS 向量、Cookie、UIGF
导入导出、保底统计、启动参数和一套本地 mock 的米哈游 API 流程（扫码、换票、角色、
便笺、签到、`genAuthKey` → `getGachaLog`）。测试不访问真实米哈游服务器。

重新生成界面预览：

```bash
javac --release 17 -encoding UTF-8 -cp "libs/*" -d build/classes $(find src/main/java -name '*.java')
javac --release 17 -encoding UTF-8 -cp "build/classes:libs/*" -d build/test-classes $(find src/test/java -name '*.java')
java -Djava.awt.headless=true -cp "build/classes:build/test-classes:libs/*" \
  ysl.ui.PreviewRenderer .tmpf/preview-home docs
```

预览工具使用虚构账户和抽卡数据，不访问网络。

## 参考了什么

- **Snap.Hutao.Remastered**（MIT，DGP Studio / SnapHutaoRemasteringProject）：
  API 端点、DS 签名、SToken / LToken / cookie_token 流程、`login_auth_ticket`、
  实时便笺与签到请求、设备指纹 `x-rpc-device_fp`、`binding/api/genAuthKey`、
  `getGachaLog`（含 1–2 秒限速与增量停止）、UIGF 字段映射。
- **TeyvatGuide**（MIT）：早期 Java 原型的祈愿记录处理参考，本版本沿用协议思路。
- **HMCL 3.17**（GPL-3.0，查看源码提交 `676ba2e`）：按它的源码与 CSS 重做了标题栏、
  半透明分类侧栏、账户条目、主页背景和右下角启动面板的布局与配色；
  **没有复制 HMCL 的代码、SVG 图标或壁纸素材**。由于参照了 GPL-3.0 的 HMCL，
  为避免许可兼容性争议，YSL 整体以 GPL-3.0-only 发布，详见下方“许可证”。
- **UIGF 4.1 / Hoyolab.Salt**：导入导出格式和公开盐值。
- **Gson 2.11.0、ZXing core 3.5.3、FlatLaf 3.6.1**（Apache-2.0）。

完整许可证与声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)、
[LICENSE](LICENSE) 和 [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt)。

## AI 生成声明

**本项目全部源代码、界面绘制、背景插画、构建脚本和文档均由 AI 编写**：
DeepSeek Harness / `deepseek-flash`，2026-12-20。人类提供了产品需求、参考对象、
HMCL 界面截图和验收意见。代码没有经过人工逐行审查，不保证正确性、安全性、可用性
或数据完整性，也不提供任何担保；使用前请自行阅读源代码并评估风险。

YSL 与米哈游 / HoYoverse、DGP Studio、HMCL 开发者没有关联。部分接口是非公开接口，
使用风险由使用者自行承担。

## 许可证

YSL 自身代码采用 **GNU General Public License v3.0 only（GPL-3.0-only）**。
再分发 YSL 或它的修改版本时，需要提供完整对应源代码并沿用同一许可证；完整文本见
[LICENSE](LICENSE)。第三方组件与参考项目的声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
