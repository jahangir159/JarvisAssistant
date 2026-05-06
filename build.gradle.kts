// Top-level build file
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
name: Build Jarvis APK

on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: কোড ডাউনলোড করো
        uses: actions/checkout@v4

      - name: Java 17 সেটআপ করো
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Android SDK সেটআপ (License accept সহ)
        uses: android-actions/setup-android@v3

      - name: gradlew executable বানাও
        run: chmod +x gradlew

      - name: Debug APK বানাও
        run: ./gradlew assembleDebug --no-daemon

      - name: APK আপলোড করো
        uses: actions/upload-artifact@v4
        with:
          name: Jarvis-APK
          path: app/build/outputs/apk/debug/app-debug.apk
          retention-days: 30
