# Phát triển ClassWake

## Môi trường

- JDK 21
- Android SDK Platform 37
- Android Studio tương thích với Android Gradle Plugin 9.1.1 và Gradle 9.3.1

Mở thư mục gốc bằng Android Studio, đồng bộ Gradle và chọn thiết bị Android có API 24 trở lên.

## Build và kiểm thử

Windows:

    .\gradlew.bat assembleDebug
    .\gradlew.bat testDebugUnitTest

macOS/Linux:

    bash ./gradlew assembleDebug
    bash ./gradlew testDebugUnitTest

APK debug nằm tại app/build/outputs/apk/debug/app-debug.apk. GitHub Actions chạy cả hai tác vụ khi push lên main hoặc mở pull request vào main.

## Cấu trúc

- app/src/main/java/com/example/data: dữ liệu cục bộ và repository
- app/src/main/java/com/example/domain: quy tắc lịch học, báo thức và OCR
- app/src/main/java/com/example/ui: giao diện Jetpack Compose
- app/src/main/res/values/strings.xml: nội dung tiếng Việt
- app/src/main/res/values-en/strings.xml: nội dung tiếng Anh
- docs/: đặc tả, kiến trúc và hướng dẫn

Đọc [tài liệu kiến trúc](architecture.md) để xem các luồng và thành phần chính.
