# Phone Launcher – Senior Edition

**Phone Launcher – Senior Edition** là ứng dụng Android Home Launcher được thiết kế tối giản, chữ lớn, tương phản cao và dễ thao tác dành cho người lớn tuổi hoặc người ít rành công nghệ.

> Ứng dụng hoạt động offline cho các chức năng cốt lõi, không cần backend, không yêu cầu root hay mở khóa bootloader.

---

## Tính năng chính

- **Khu vực Header (Giờ, Ngày, Pin & Thời tiết):**
  - Đồng hồ và ngày/thứ tiếng Việt cỡ lớn, cập nhật offline theo thời gian thực của hệ thống.
  - Hiển thị phần trăm pin và trạng thái sạc thực tế từ Android.
  - Thời tiết từ **Open-Meteo** (hỗ trợ tự cập nhật theo vị trí gần đúng hoặc nhập tên thành phố thủ công; có xử lý trạng thái mất mạng/lỗi, không giả lập dữ liệu).
  - Cho phép thay ảnh nền khu vực Header bằng ảnh cá nhân qua **Android Photo Picker** (lưu cục bộ trong bộ nhớ riêng của app, không cần quyền đọc toàn bộ thư viện ảnh).
- **Khu vực Điều khiển nhanh:**
  - Nút **Bật / Tắt đèn pin** lớn, đồng bộ trạng thái đèn thực tế qua `CameraManager.TorchCallback`.
  - Thanh trượt và nút **`-` / `+`** tăng giảm **ánh sáng màn hình** (chỉnh độ sáng toàn hệ thống khi cấp quyền `WRITE_SETTINGS`).
- **Lưới 8 ô ứng dụng lớn (2 cột × 4 hàng):**
  - Bố cục cân đều, khoảng cách rộng, hạn chế bấm nhầm.
  - Tích hợp sẵn ô **Cài đặt** và **Ứng dụng khác** (mở danh sách toàn bộ ứng dụng có tìm kiếm và icon thật).
  - Xử lý an toàn khi ứng dụng bị gỡ hoặc không khả dụng, cho phép chọn ứng dụng thay thế.
- **Hệ thống Cài đặt & Chế độ người lớn tuổi:**
  - Tùy chỉnh từng ô (ứng dụng, tên, biểu tượng, màu nền, thứ tự).
  - Chỉnh cỡ chữ, kích thước icon, độ bo góc, khoảng cách ô, màu nền tổng thể kèm **Xem trước trực tiếp**.
  - Chế độ người lớn tuổi: chữ lớn, icon lớn, tương phản cao, giảm chuyển động, xác nhận thao tác quan trọng, nút **Gọi khẩn cấp (Người thân)** qua `ACTION_DIAL`.
  - Hỗ trợ đặt làm **Launcher mặc định** và quay lại **Launcher hệ thống (Xiaomi / HyperOS)** bất cứ lúc nào.
  - **Restore Default** có hộp thoại xác nhận.

---

## Công nghệ sử dụng

- **Ngôn ngữ:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Kiến trúc:** MVVM + StateFlow / Coroutines
- **Lưu trữ:** DataStore Preferences (kèm schema migration)
- **Tối ưu & Kiểm thử:** R8 minification, Android Lint, JUnit 4
- **SDK:** `minSdk = 26` (Android 8.0+), `compileSdk = 35`, `targetSdk = 35`
---
## Cấu trúc thư mục

```text
app/src/main/java/com/dang/launcher/
├── core/
│   ├── common/          # DeviceStatusMonitor, QuickControlsManager, LauncherRoleHelper, HeaderImageStorage
│   └── design/          # Color, Typography, Material 3 Theme
├── data/
│   ├── local/           # InstalledAppsManager (PackageManager + Android 11+ <queries>)
│   └── preferences/     # LauncherPreferencesRepository (DataStore)
├── domain/model/        # AppSlot, LauncherSettings, BatteryInfo, WeatherInfo, InstalledApp
├── feature/
│   ├── home/            # HomeScreen, HomeViewModel, HomeUiState, AllAppsDialog, AppSlotIconMapper
│   ├── settings/        # SettingsScreen (quản lý 8 ô, giao diện, người lớn tuổi, khôi phục mặc định)
│   └── weather/         # WeatherRepository (Open-Meteo + Geocoder)
└── MainActivity.kt
```

---

## Hướng dẫn cấu hình & Build

### 1. Yêu cầu môi trường
- **JDK 17**
- **Android SDK** (Platform 35, Build-Tools 35.0.0)

### 2. Cấu hình biến môi trường (`.env`)
Sao chép file mẫu `.env.example` thành `.env` ở thư mục gốc dự án và điền thông tin local của bạn *(file `.env` và `*.jks` đã được `.gitignore` loại trừ tự động)*:

```dotenv
ANDROID_SDK_DIR=<đường_dẫn_Android_SDK_của_bạn>
RELEASE_STORE_FILE=keystore/dang-launcher-release.jks
RELEASE_STORE_PASSWORD=<mật_khẩu_keystore>
RELEASE_KEY_ALIAS=<tên_alias>
RELEASE_KEY_PASSWORD=<mật_khẩu_key>
```

Nếu build **Release APK**, tạo keystore local (ví dụ bằng `keytool`) đặt tại đường dẫn đã khai báo trong `RELEASE_STORE_FILE`.

### 3. Build & Kiểm thử
```bash
# Chạy unit test và build bản Debug
./gradlew testDebugUnitTest assembleDebug

# Chạy Android Lint
./gradlew lintDebug

# Chạy unit test và build bản Release (đã bật R8 & ký APK)
./gradlew testReleaseUnitTest assembleRelease
```

---

## Quyền Android sử dụng

- `INTERNET`, `ACCESS_NETWORK_STATE`: Lấy dữ liệu thời tiết từ Open-Meteo (không thu thập dữ liệu cá nhân).
- `ACCESS_COARSE_LOCATION` *(tùy chọn)*: Chỉ xin khi người dùng muốn cập nhật thời tiết theo khu vực hiện tại.
- `WRITE_SETTINGS` *(tùy chọn)*: Chỉ dùng khi người dùng cấp quyền để chỉnh độ sáng màn hình toàn hệ thống.
- `<queries>` tối thiểu: Liệt kê các ứng dụng có thể khởi chạy trên Android 11+ mà không cần `QUERY_ALL_PACKAGES`.

---

## Lưu ý khi dùng trên Xiaomi HyperOS (Redmi Note )

- Để đặt làm màn hình chính mặc định: vào **Cài đặt (trong lưới 8 ô) → Hệ thống Launcher → Đặt làm Launcher mặc định** (hoặc trong **Cài đặt máy → Màn hình chính → Trình khởi chạy mặc định**).
- Để quay về màn hình gốc của Xiaomi: chọn **Chọn / Quay về Launcher Xiaomi** trong phần Cài đặt của app.
- Launcher thay thế **Màn hình chính**; màn hình khóa, trung tâm điều khiển và bảng thông báo hệ thống vẫn do HyperOS quản lý.
