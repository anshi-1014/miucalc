# Miucalc

**English** | [简体中文](README.zh-CN.md)

A HyperOS-style scientific calculator and unit converter for Android, built with [miuix](https://github.com/compose-miuix-ui/miuix).

![Miucalc screenshots](docs/preview.jpg)

## Download

Get the latest `.apk` from [Releases](https://github.com/anshi-1014/miucalc/releases/latest). It needs Android 7.0 or later.

The app comes in English and Chinese. It follows your phone's language, and you can change it in Settings.

## Features

- **Real fractions**: shown stacked, can be nested, and switch to decimals with one tap
- **Exact results**: √8 gives 2√2, and 1/3 + 1/6 gives 1/2
- **Scientific functions**: powers, roots, trigonometry, logarithms, factorials, permutations and combinations
- **14 converters**: length, mass, area, time, data, volume, speed, temperature, number bases, discount, tax, BMI, dates and finance
- **Two keypads**: swipe up for the scientific keys, or switch to the classic layout
- **Your own look**: move keys and converters around, choose where the text sits, change the theme colour, corners, font and background, and save it all as a preset
- **Smooth animations**: spring animations you can interrupt at any point, with adjustable speed and bounce
- **History and variables**: kept on your phone, and the app never needs the internet

## Build it yourself

You need JDK 17, Android SDK 37 and Gradle 9.7.1:

```
gradle :app:assembleRelease
```

GitHub Actions also builds every push to `main`.

## Feedback

Found a bug or have an idea? [Open an issue](https://github.com/anshi-1014/miucalc/issues), in English or Chinese.

---

Licensed under the [Apache License 2.0](LICENSE). The open-source projects used in the app are listed under **Open-source licences** in its settings.

A personal project, not affiliated with Xiaomi.
