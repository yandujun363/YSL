// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.Version;
import ysl.service.AppContext;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

/** About page: AI statement, references, implemented scope, limitations and license. */
public final class AboutPage extends Page
{
    private static final int FULL_WIDTH = 640;
    private static final int COLUMN_WIDTH = 292;

    public AboutPage(AppContext ctx, AppFrame frame)
    {
        super(ctx, frame);
        JPanel content = Components.scrollColumn();
        content.setLayout(new GridBagLayout());
        content.setBorder(new EmptyBorder(18, 28, 24, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new java.awt.Insets(0, 0, 14, 0);

        c.gridy = 0;
        content.add(buildBrandCard(), c);
        c.gridy = 1;
        content.add(infoCard("AI 生成声明",
            "本项目全部源代码、界面、构建脚本和文档均由 AI 编写：DeepSeek Harness / deepseek-flash，2026-12-20。"
                + "人类只提供了产品需求、参考对象和取舍方向。\n\n"
                + "代码没有经过人工逐行审查，不保证正确性、安全性、可用性或数据完整性，也不提供任何形式的担保。"
                + "使用前请自行阅读源代码并评估风险。", FULL_WIDTH), c);
        c.gridy = 2;
        content.add(infoCard("参考了什么",
            "• Snap.Hutao.Remastered（MIT，DGP Studio / SnapHutaoRemasteringProject）：API 端点、DS 签名、"
                + "SToken / LToken / cookie_token 流程、login_auth_ticket、实时便笺与签到请求、设备指纹、"
                + "抽卡记录（含限速与增量停止）和 UIGF 字段映射。\n"
                + "• TeyvatGuide（MIT）：早期 Java 原型的祈愿记录处理参考，本版本沿用其协议思路。\n"
                + "• UIGF 4.1 规范与 Hoyolab.Salt 公开资料：导入导出格式与 DS 盐值。\n"
                + "• HMCL 3.17（GPL-3.0）：阅读了 RootPage / MainPage / Decorator / AdvancedListItem 与 root.css、blue.css 等界面源码，"
                + "按它的界面布局与配色独立重写了标题栏、半透明分类侧栏、账户条目、全屏背景和右下角启动面板；"
                + "代码、图标和背景图均为独立实现，未复制 HMCL 的源代码或素材。由于参照了 GPL-3.0 的 HMCL，\n"
                + "为避免许可兼容问题，YSL 整体以 GPL-3.0-only 发布。\n"
                + "• Gson 2.11.0、ZXing core 3.5.3、FlatLaf 3.6.1（Apache-2.0）。\n\n"
                + "完整声明见仓库中的 THIRD_PARTY_NOTICES.md 与 licenses/Apache-2.0.txt。", FULL_WIDTH), c);

        JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        GridBagConstraints cc = new GridBagConstraints();
        cc.gridy = 0;
        cc.fill = GridBagConstraints.BOTH;
        cc.weighty = 1;
        cc.gridx = 0;
        cc.weightx = 0.5;
        cc.insets = new java.awt.Insets(0, 0, 0, 7);
        columns.add(infoCard("已实现",
            "• 国服官服 / 国际服 SToken 传参启动（login_auth_ticket）\n"
                + "• 国服扫码登录、Cookie / SToken 导入、多账户切换\n"
                + "• LToken / cookie_token 自动换取，国服角色查询与主角色切换\n"
                + "• 实时便笺、米游社签到（国服）\n"
                + "• 通过账户 SToken 自动获取祈愿记录（国服），UIGF 2.2 / 3.x / 4.x 导入与 4.1 导出\n"
                + "• 本地多 UID 记录、卡池筛选、保底统计、五星出货图表\n"
                + "• .ysl 运行目录、可选账户密码加密（AES-256-GCM）\n"
                + "• Windows 下游戏需要管理员权限时通过 UAC（ShellExecute runas）启动，启动器自身不提权\n"
                + "• 单 jar + Windows exe 套壳，本机日志", COLUMN_WIDTH), cc);
        cc.gridx = 1;
        cc.insets = new java.awt.Insets(0, 7, 0, 0);
        columns.add(infoCard("未实现 / 已知限制",
            "• 注入、插件 / Mod、养成计算器、角色面板、成就、背包、Wiki、云同步、自动更新、遥测、注册表管理、启动器自身提权\n"
                + "• B 服登录与启动；国际服扫码登录、便笺、签到和角色自动查询\n"
                + "• 米游社验证码 / 极验 / 风控自动处理（触发时请到米游社 App 手动操作）\n"
                + "• 祈愿历史链接粘贴（游戏已不提供）；国际服自动获取祈愿记录（请用 UIGF 导入）\n"
                + "• 游戏下载、更新与校验，图形化分辨率设置，多语言，托盘\n"
                + "• 密码找回（忘记后只能删除 accounts.enc 重新登录）\n"
                + "• 非公开 API 可能随时变化，客户端区域需与账户区域一致", COLUMN_WIDTH), cc);
        c.gridy = 3;
        content.add(columns, c);

        c.gridy = 4;
        content.add(infoCard("许可证与免责声明",
            "YSL 的代码以 GNU General Public License v3.0（GPL-3.0-only）发布：你可以再分发和修改，但分发时必须附上完整源代码并以同一许可证发布。\n"
                + "参考的 Snap.Hutao.Remastered、TeyvatGuide（MIT）版权声明已保留；打包依赖 Gson、ZXing core、FlatLaf 为 Apache-2.0。\n\n"
                + "YSL 与米哈游 / HoYoverse、DGP Studio、HMCL 开发者没有关联。"
                + "本项目调用的是非公开接口，使用风险由使用者自行承担；请只在本人账号和本人设备上使用，不要分享 .ysl 目录中的凭据。",
            FULL_WIDTH), c);
        add(Components.scrollPane(content, false), BorderLayout.CENTER);
    }

    @Override
    public void refresh()
    {
        // Static content.
    }

    private JComponent buildBrandCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(18, 0));
        card.setGradient(new Color(0x3A, 0x68, 0xF6), new Color(0x78, 0x56, 0xF5));
        card.setBorderColor(null);
        card.setRadius(18);
        card.setBorder(new EmptyBorder(22, 24, 22, 24));
        card.setPreferredSize(new Dimension(600, 124));

        JLabel logo = new JLabel(new ImageIcon(Icons.appIcon(64)));
        card.add(logo, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(Version.APP_NAME + " " + Version.VERSION);
        name.setFont(Theme.bold(25f));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = new JLabel(Version.APP_LONG_NAME + " · " + Version.LICENSE + " License");
        sub.setFont(Theme.font(12.5f));
        sub.setForeground(new Color(255, 255, 255, 205));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel ai = new JLabel("界面参考 HMCL · API 参考 Snap.Hutao.Remastered · 代码由 AI 编写");
        ai.setFont(Theme.font(11.5f));
        ai.setForeground(new Color(255, 255, 255, 175));
        ai.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(name);
        text.add(Box.createVerticalStrut(4));
        text.add(sub);
        text.add(Box.createVerticalStrut(6));
        text.add(ai);
        card.add(text, BorderLayout.CENTER);

        RoundedPanel badge = new RoundedPanel(new BorderLayout(), new Color(255, 255, 255, 40), 12);
        badge.setBorder(new EmptyBorder(5, 10, 5, 10));
        JLabel badgeText = new JLabel("AI 编写");
        badgeText.setFont(Theme.bold(11.5f));
        badgeText.setForeground(Color.WHITE);
        badge.add(badgeText, BorderLayout.CENTER);
        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        wrap.setOpaque(false);
        wrap.add(badge);
        card.add(wrap, BorderLayout.EAST);
        return card;
    }

    private JComponent infoCard(String title, String text, int textWidth)
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(17, 20, 16, 20));

        JLabel titleLabel = Components.sectionTitle(title);
        card.add(titleLabel, BorderLayout.NORTH);
        javax.swing.JTextArea area = Components.wrappedText(text, textWidth, 12.5f, Theme.MUTED);
        card.add(area, BorderLayout.CENTER);
        return card;
    }
}
