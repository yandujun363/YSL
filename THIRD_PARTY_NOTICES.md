# Third-party notices / 第三方声明

YSL 自身的代码以 GNU General Public License v3.0 only（GPL-3.0-only）发布，见根目录
`LICENSE`。本文件列出它在协议、界面设计与依赖方面的参考和第三方组件。

YSL 是独立实现，不包含 HMCL 的源代码、SVG 图标或壁纸素材，也不包含
Snap.Hutao.Remastered 的源代码或二进制文件；但因为 YSL 在界面设计上参照了
GPL-3.0 的 HMCL，为了避免许可兼容性和“是否构成衍生作品”的争议，YSL 整体统一以
GPL-3.0-only 发布。再分发 YSL 或它的修改版本时，需要遵守 GPL-3.0 的条款（提供
对应源代码、保留版权与许可声明等）。

## 界面设计参考（只参考源码结构和样式，不包含其代码或素材）

### HMCL（Hello Minecraft! Launcher）

- 源码：<https://github.com/HMCL-dev/HMCL>
- 许可证：GPL-3.0-or-later（源码文件头注明带 AdditionRef-HMCL 附加条款）
- 参考时查看的提交：`676ba2e`（2026-12-20，主界面为 3.17.x 风格）
- 阅读过的源码/样式：`ui/main/RootPage.java`、`ui/main/MainPage.java`、
  `ui/decorator/Decorator.java`、`ui/decorator/MainWindowPane.java`、
  `ui/decorator/DecoratorAnimatedPage.java`、`ui/construct/AdvancedListItem*.java`、
  `ui/construct/AdvancedListBox.java`、`ui/construct/ClassTitle.java`、
  `ui/account/AccountAdvancedListItem.java`、`ui/instances/GameAdvancedListItem.java`、
  `assets/css/root.css`、`assets/css/blue.css`、`theme/Themes.java` 等。
- 参考的内容：40px 自定义标题栏、右上角窗口按钮、半透明深色分类侧栏、
  两行列表项、全屏背景图上的主页、右下角“启动游戏 + 菜单”启动面板、
  默认蓝色主题的 `#5C6BC0` 标题栏与启动按钮配色。
- YSL 的实现：所有 Java/Swing 代码、矢量图标（`Icons.java`）、背景插画
  （`BackgroundArt.java`，由 Java2D 程序化生成）均为独立编写，没有复制 HMCL
  的任何代码、SVG 资源或壁纸图片。尽管如此，YSL 仍决定以 GPL-3.0-only 发布：
  HMCL 界面结构带来的是参考关系而非代码复制，但 GPL-3.0 对“衍生作品”的边界存在
  解释空间，统一为 GPL-3.0-only 可以避免争议，也符合本项目“参考了 GPL 项目就以
  GPL 发布”的许可策略。后续若引入 HMCL 代码或素材，也不会产生授权冲突。

### UIGF 与 Hoyolab.Salt

- UIGF 组织公开的 UIGF v4.1 数据格式：<https://github.com/UIGF-org>
- 公开的 Hoyolab.Salt 资料：<https://github.com/UIGF-org/Hoyolab.Salt>
- 用途：UIGF 导入/导出字段和 DS 签名盐值；未包含其代码或数据文件。

## API 协议参考（MIT，保留版权与许可声明）

YSL 的登录、令牌交换、角色查询、实时便笺、米游社签到、`login_auth_ticket`、
设备指纹（`device-fp/api/getFp` 与 `x-rpc-device_fp`）、祈愿 `genAuthKey` /
`getGachaLog` 请求格式、限速节奏和 UIGF 字段映射，参考并改编自以下 MIT 项目。
YSL 是 Java 重新实现，没有复制它们的源代码或二进制文件。

### Snap.Hutao.Remastered

- 源码：<https://github.com/SnapHutaoRemasteringProject/Snap.Hutao.Remastered>
- 许可证：MIT
- Copyright (c) 2022-2025 DGP Studio
- Copyright (c) 2026 DGP Studio (Snap.Nicole)
- Copyright (c) 2026 SnapHutaoRemasteringProject

```text
MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

### TeyvatGuide

- 源码：<https://github.com/BTMuli/TeyvatGuide>
- 许可证：MIT
- Copyright (C) 2023-present BTMuli <bt-muli@outlook.com>
- 说明：YSL 之前的 Java 原型参考过它的祈愿记录处理；本版本沿用其协议思路。

```text
The MIT License (MIT)

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## 打包的第三方库（Apache License 2.0）

以下 JAR 位于仓库的 `libs/` 下，并被合并进 `dist/YSL.jar`：

| 组件 | 版本 | 许可证 | 版权声明 |
|---|---|---|---|
| Gson | 2.11.0 | Apache-2.0 | Copyright 2008 Google Inc. |
| ZXing core | 3.5.3 | Apache-2.0 | Copyright 2007 ZXing authors |
| FlatLaf | 3.6.1 | Apache-2.0 | Copyright 2019-2025 FormDev Software GmbH |

- Gson：<https://github.com/google/gson>
- ZXing：<https://github.com/zxing/zxing>
- FlatLaf：<https://github.com/JFormDesigner/FlatLaf>

Apache License 2.0 的完整文本位于 `licenses/Apache-2.0.txt`，也随 fat jar
放在 `META-INF/ysl/` 中。

## 无关联声明

YSL 与米哈游 / HoYoverse、DGP Studio、SnapHutaoRemasteringProject、HMCL 开发者、
TeyvatGuide 作者均无关联。YSL 调用的部分接口是非公开接口，可能随时变化。

