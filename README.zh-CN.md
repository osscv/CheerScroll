<div align="center">

# CheerScroll

**把手机变成发光的 LED 应援牌。**
演唱会、球赛、接机、求婚、生日都能用。

[English](README.md) · **简体中文** · [Bahasa Melayu](README.ms.md)

![CheerScroll 标语](docs/banner.jpg)

</div>

## 怎么用

1. **输入**你想说的话。
2. **点一个**喜欢的造型。
3. 按**展示**，举起手机。

点一下标语即可继续编辑。人多的地方改按**锁定**按钮：只有长按才能解锁。

![编辑界面：开始、样式和特效](docs/editor.png)

## 66 款现成造型

每款造型都能配上你自己的文字。选不出来？按**随机一个**。

![部分造型](docs/looks.jpg)

## 功能

| | |
|---|---|
| **文字** | 6 种字体，也可导入自己的 `.ttf` / `.otf`；支持任何语言、表情、多行、竖排，还能突出某个词 |
| **填充** | 纯色、渐变、彩虹、逐字彩色、霓虹灯管、糖果条纹、黄金、金属、冰霜、全息、火焰 |
| **修饰** | 发光、描边、3D、波浪、LED 点阵、流光、颜色循环、呼吸、镜像 |
| **背景** | 纯色、渐变、星空、极光、光芒、条纹、波点、复古网格、脉冲、彩虹、迪斯科 |
| **特效** | 表情雨、上升表情、彩纸、闪光、爱心、花瓣、泡泡、下雪、烟花 |
| **动态** | 静止、四个方向滚动、弹跳 |
| **现场** | 倒计时后彩纸揭晓、跟拍律动、摇一摇撒彩纸、两句话轮流显示、背景音乐 |
| **多人** | 最多 6 台手机排成一排，拼出一句话 |
| **已保存** | 全屏时左右滑动切换，也可以自动轮播 |
| **分享** | 发送图片，或发送代码，让朋友打开同一个标语 |

编辑时始终有实时预览，**撤销**最多可退回 50 步。

**隐私：** 无需账号，没有广告，没有跟踪，应用从不申请联网权限。
**护眼：** 闪烁是缓慢的明暗变化，绝不频闪，而且默认关闭。

## 构建

需要 **JDK 17 或更新版本**和 **Android SDK**。应用支持 **Android 7.0（API 24）**及以上。

```bash
./gradlew :app:installDebug        # 构建并安装到已连接的手机
./gradlew :app:testDebugUnitTest   # 运行单元测试
```

Windows 请用 `gradlew.bat`。也可以用 Android Studio 打开文件夹，然后按 **Run**。

<details>
<summary><b>给开发者</b></summary>

<br>

Kotlin 2.5、Jetpack Compose 和 Material 3，单 Activity，不依赖第三方库。

| 位置 | 内容 |
|---|---|
| `SignConfig.kt` | 用一个数据类描述整个标语 |
| `Presets.kt` | 内置造型。在这里加一个 `Preset`，它就会出现在列表里 |
| `SignRenderer.kt` | 把文字一次画成位图：填充、发光、描边、3D、LED |
| `SignBackground.kt`、`ParticleField.kt` | 背景和特效 |
| `SignDisplay.kt` | 每帧移动画好的文字，不触发重组 |
| `CheerScrollApp.kt` | 预览、全屏、锁定和倒计时 |
| `StartTab.kt`、`EditorTabs.kt` | 编辑界面 |

</details>

## 以后想做

保存为 GIF · 桌面小部件 · 手绘霓虹图形

---

<div align="center">

**DKLY** 出品 · [www.dkly.net](https://www.dkly.net)

[隐私政策](app/src/main/res/raw-zh-rCN/privacy.md) · [使用条款](app/src/main/res/raw-zh-rCN/terms.md) · [免责声明](app/src/main/res/raw-zh-rCN/disclaimer.md)

<sub>图标来自 [Material Symbols](https://fonts.google.com/icons)，Apache License 2.0</sub>

</div>
