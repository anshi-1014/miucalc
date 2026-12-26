# Miucalc

**English** | [简体中文](README.zh-CN.md)

A HyperOS-style scientific calculator and unit converter for Android, built with [miuix](https://github.com/compose-miuix-ui/miuix).

**[Try it in your browser](https://anshi-1014.github.io/miucalc/)** on a phone, tablet or computer. The web version has the calculator itself; currency, converters and history are in the app.

![Miucalc screenshots](docs/preview.jpg)

![Liquid glass and the landscape layout](docs/liquid.jpg)

## Download

Get the latest `.apk` from [Releases](https://github.com/anshi-1014/miucalc/releases/latest). It needs Android 7.0 or later.

The app comes in English and Chinese. It follows your phone's language, and you can change it in Settings.

## Features

- **Real fractions**: shown stacked, can be nested, and switch to decimals with one tap
- **Exact results**: √8 gives 2√2, and 1/3 + 1/6 gives 1/2
- **Scientific functions**: powers, roots, trigonometry, logarithms, factorials, permutations and combinations
- **15 converters**: currency (several at once), length, mass, area, time, data, volume, speed, temperature, number bases, discount, tax, BMI, dates and finance
- **Two keypads**: swipe up for the scientific keys, or switch to the classic layout
- **Landscape and tablets**: turn your phone sideways and the scientific keys open out to the left of the numbers
- **Flat or glass**: switch styles at any time. Both use blur, which is worked out once and reused, so it stays smooth and works on older phones too. You can set how strong it is
- **Liquid glass**: optional and off by default. Edges bend the wallpaper behind them. Pick the miuix or the iOS version, and set the blur, clarity and refraction. Needs Android 13 or later, and may lag on some phones
- **Wallpapers**: built-in ones, or up to eight of your own photos, with a full-screen preview before you apply. The theme colour can follow that wallpaper or, on Android 12 or later, your phone's own colours
- **App icons**: eight to choose from, and a hidden one to find
- **Your own look**: move keys and converters around, pick a frame for the converter icons, choose where the text sits, change the theme colour, corners and font, and save it all as a preset
- **Smooth animations**: spring animations you can interrupt at any point, with adjustable speed and bounce. Styles, dark mode, wallpapers and theme colours fade gently from one to the next
- **Undo, redo, history and variables**: step back after a mistake, pick up old calculations, and pin the ones you need
- **Private**: your calculations, amounts and photos never leave your phone

## When it goes online

The app only connects for two things, and works offline for everything else:

- **Exchange rates**, from [Frankfurter](https://frankfurter.dev), when you open Currency. Offline, it uses the last rates and shows their date. These are reference rates, so banks and money changers will differ.
- **Update checks**, from GitHub, at most once a day. You can turn them off in About.

## Build it yourself

You need JDK 17, Android SDK 37 and Gradle 9.9.3:

```
gradle :app:assembleRelease
```

GitHub Actions also builds every push to `main`.

## Feedback

Found a bug or have an idea? [Open an issue](https://github.com/anshi-1014/miucalc/issues), in English or Chinese.

---

Licensed under the [Apache License 2.0](LICENSE). The open-source projects used in the app are listed under **Open-source licences** in its settings.

A personal project, not affiliated with Xiaomi.
