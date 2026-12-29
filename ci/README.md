# CI Checker

Checker trước khi commit (local) và trên GitHub Actions (PR/push vào `master`)
giúp chặn các lỗi hay gặp khi build app ads (quên đổi App ID, quên gọi checkUpdate, thứ tự UMP/AdMob sai...).

Copy nguyên 3 thư mục này vào root của project:

```
.githooks/        # git hook pre-commit, gọi ci/checker.sh
ci/                # script kiểm tra + config
.github/workflows/ # workflow GitHub Actions chạy checker trên PR/push
```

Sau đó ở root project:

```bash
chmod +x ci/checker.sh ci/install-hooks.sh .githooks/pre-commit
```

## 2. Cấu hình `ci/config.env`

Sau khi copy, mở `ci/config.env` và chỉnh lại cho đúng project mới:

| Biến | Ý nghĩa |
|---|---|
| `BASE_BRANCH` | Branch gốc dùng để so diff khi chạy local (mặc định `master`) |
| `FORBIDDEN_PATTERNS` | Các path không được phép commit (mặc định: `keystore/`, `cpp/`) |
| `GRADLE_FILE` | Đường dẫn `build.gradle.kts` của module app |
| `STRINGS_FILE` | Đường dẫn `strings.xml` chứa `fb_app_id`, `fb_client_token` |
| `PRODUCT_FLAVOR` | Tên flavor cần kiểm tra `ad_app_id` (vd. `product`) |
| `MAIN_ACTIVITY_FILE` | Đường dẫn `MainActivity.kt` |
| `SPLASH_ACTIVITY_FILE` | Đường dẫn `SplashActivity.kt` |
| `SPLASH_ENTRY_FUNCTION` | Tên hàm trong `SPLASH_ACTIVITY_FILE` gọi/await `requestUmp()` trước `initAds()` (mặc định `updateUI`, đổi nếu project gọi từ hàm khác như `onCreate`, `initView`...) |
| `AD_CONFIG_DIR` | Thư mục chứa config ad unit mặc định (quét tìm test ad unit id còn sót khi release) |
| `PLACEHOLDER_TEST_AD_UNIT_IDS` | Danh sách AdMob test ad unit ID (Android) theo [tài liệu Google](https://developers.google.com/admob/android/test-ads) |
| `PLACEHOLDER_*` | Các giá trị placeholder/test mặc định cần được thay trước khi release |

Với `MAIN_ACTIVITY_FILE`/`SPLASH_ACTIVITY_FILE`/`AndroidManifest.xml`: nếu path khai báo bị sai/lệch, script sẽ tự fallback bằng cách tìm file cùng tên trong toàn bộ project (bỏ qua thư mục `build`).

## 3. Cài git hook (chạy local trước mỗi commit)

```bash
./ci/install-hooks.sh
```

Lệnh này set `core.hooksPath` trỏ về `.githooks`, nên từ lần commit tiếp theo, `ci/checker.sh` sẽ tự chạy (chế độ `pre-commit`, chỉ kiểm tra các file đã `git add`). Nếu checker fail, commit sẽ bị chặn.

Chạy checker thủ công (không cần commit) để test:

```bash
./ci/checker.sh
```

## 4. GitHub Actions

Workflow `.github/workflows/ci-checker.yml` tự chạy khi:
- Mở/update Pull Request vào `master`
- Push trực tiếp vào `master`

Không cần cấu hình gì thêm — chỉ cần đảm bảo `ci/` và `.github/workflows/` đã được commit lên repo

## 5. Các mục kiểm tra (5 section)

1. **Forbidden folders** — chặn commit các file nằm trong `keystore/` hoặc `cpp/`.
2. **Release placeholder values** — chỉ chạy khi `versionName` trong `GRADLE_FILE` khác `1.0.0` (coi như bản release thật). Kiểm tra:
   - `fb_app_id` / `fb_client_token` trong `STRINGS_FILE` không còn là giá trị test.
   - Adjust token trong file `MyApplication` không còn là placeholder.
   - `ad_app_id` của flavor `PRODUCT_FLAVOR` trong `GRADLE_FILE` không còn là AdMob test id.
   - Toàn bộ file `.kt`/`.java`/`.xml` trong `AD_CONFIG_DIR` không còn chứa AdMob test ad unit ID nào (App Open, Banner, Interstitial, Rewarded, Rewarded Interstitial, Native, Native Video — danh sách trong `PLACEHOLDER_TEST_AD_UNIT_IDS`). Mỗi vị trí tìm thấy sẽ in ra `file:line` cụ thể.
3. **MainActivity** — `checkUpdate()` phải được gọi đúng 1 lần khi vào activity (đi kèm `AppUpdateManager...checkUpdateApp(this)`).
4. **SplashActivity** — `requestUmp()` phải được `await` xong (qua `awaitAll(...)` hoặc `.await()`) trước khi `initAds()` (trực tiếp hoặc qua hàm wrapper) chạy trong hàm `SPLASH_ENTRY_FUNCTION` (mặc định `updateUI()`, tùy chỉnh được trong `config.env`).
5. **MyApplication** — phải có dòng `coreConfig.taichi = TaichiConfig(true)`.

Section nào không tìm thấy file liên quan sẽ bị `skip` (⏭️) chứ không fail, trừ khi file bắt buộc phải có ở bước đó (vd. thiếu `STRINGS_FILE`/`MyApplication` khi đang check placeholder ở bản release thật thì tính là `fail`).

## 6. Đọc kết quả

```
✅ pass   — qua
❌ fail   — lỗi, cần sửa trước khi commit/merge
⏭️  skip  — không áp dụng được (thiếu file, versionName vẫn là default...)
```

Script exit code `1` nếu có ít nhất 1 `fail` (làm git hook/CI job fail theo).