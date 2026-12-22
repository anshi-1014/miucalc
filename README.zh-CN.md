# Miucalc

[English](README.md) | **简体中文**

小米 HyperOS 风格的安卓科学计算器和单位换算，用 [miuix](https://github.com/compose-miuix-ui/miuix) 制作。

![Miucalc 界面预览](docs/preview.zh-CN.jpg)

## 下载

到 [Releases](https://github.com/anshi-1014/miucalc/releases/latest) 下载最新的 `.apk`，安卓 7.0 以上可用。

## 功能

- **真正的分数**：上下式显示，可以一层套一层，还能一键切换分数和小数
- **精确结果**：√8 显示 2√2，1/3 + 1/6 显示 1/2
- **科学计算**：次方、根号、三角函数、对数、阶乘、排列组合
- **14 种换算**：长度、质量、面积、时间、数据、体积、速度、温度、进制、折扣、税、BMI、日期、理财
- **两种键盘**：上滑展开科学键，或切换成经典样式
- **自由定制**：按键位置、换算排布、算式显示位置、主题色、圆角、字体、背景图，整套外观可以存成方案
- **流畅动画**：弹簧动画随时可以打断，速度和弹性可以调
- **历史记录和变量**：都存在手机里，App 不需要联网

## 自己编译

需要 JDK 17、Android SDK 37 和 Gradle 9.7.1：

```
gradle :app:assembleRelease
```

推送到 `main` 后，GitHub Actions 也会自动编译。

## 反馈

发现问题或有想法，欢迎[提 Issue](https://github.com/anshi-1014/miucalc/issues)，中文英文都可以。

---

以 [Apache License 2.0](LICENSE) 授权。用到的开源项目见 App 设置里的“开源授权”。

个人作品，与小米没有关系。
