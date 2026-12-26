# Obscura for Android

A simple dark Android app that brings Obscura-style page tools to your phone using Android WebView for rendering. The original Obscura is a Rust + V8 headless browser engine; this app does not cross-compile that engine, it recreates the core workflow natively on Android.

## Download

[Download the latest APK (nightly)](https://github.com/aesthetic-dhruv/obscura-android/releases/download/nightly/obscura.apk)

## Features

- Enter a URL and fetch/render the page in WebView
- Extract the page's visible text
- Extract a de-duplicated list of links from the page
- Take a screenshot of the rendered page and save it to Pictures/Obscura
- Simple dark UI with a single launcher icon

## Build

GitHub Actions builds the APK on every push to `main` and publishes it to the `nightly` release.
