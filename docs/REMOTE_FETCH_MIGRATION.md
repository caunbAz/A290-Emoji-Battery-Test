# Remote Config Early-Fetch — Migration Guide

Hướng dẫn port 3 commit của nhánh `fetch_remote_config` sang codebase khác.

| Commit | Nội dung |
| --- | --- |
| `9fa165b` | `setupRemoteConfig` thành `suspend`, Splash bọc `withTimeoutOrNull(5s)` |
| `593e22f` | Bỏ remote key `splash_timeout` và cơ chế gate ad splash theo timeout |
| `87e57a8` | Fetch sớm từ `Application.onCreate()`, thêm `isReady` / `refetchIfNeeded` |

Hai nhóm thay đổi **độc lập nhau**: Phần A (`9fa165b` + `87e57a8`) là early-fetch, Phần B
(`593e22f`) là dọn `splash_timeout`. Port riêng được, không cần làm cả hai.

---

# Phần A — Early-fetch

## Vì sao

**Trước:** Splash tự gọi `fetchAndActivate()` rồi chờ. Fetch chỉ bắt đầu khi activity đầu tiên đã
lên — muộn, và không màn nào khác dựa được vào việc config đã sẵn sàng.

**Sau:**

1. Fetch chạy ngay trong `Application.onCreate()`, song song với phần còn lại của startup.
2. Trạng thái fetch là một `StateFlow<Boolean>` (`isReady`). Màn nào cũng `awaitReady()` được.
3. Splash chờ flow đó (có timeout) thay vì tự fetch. Nếu fetch xong rồi, `awaitReady()` trả về ngay.
4. Có refetch trong cùng process: vào lại Splash mà process chưa bị kill thì debug luôn refetch,
   release chỉ refetch nếu lần fetch cuối đã quá 1h.

## Yêu cầu

- Firebase Remote Config đã wire (`google-services.json`, dependency `firebase-config`).
- `kotlinx-coroutines-play-services` cho `await()` — kiểm tra bằng cách xem `import
  kotlinx.coroutines.tasks.await` có compile không. Nhiều project đã có sẵn transitively qua
  firebase/play-services nên **không cần khai báo thêm**. Chỉ khi thiếu mới add:

  ```kotlin
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:<version>")
  ```

- Các class config của bạn có `init(application)` và `sync(remoteConfig)`.

## Bước 1 — `RemoteInitializer`

```kotlin
import android.app.Application
import android.os.SystemClock
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object RemoteInitializer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** true once the FIRST fetch has completed (whether it succeeded or failed). */
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var isFetchStarted = false

    /** Uptime of the last fetch in THIS process; -1 if never fetched. */
    private var lastFetchAt = -1L

    private const val FETCH_INTERVAL_MS = 60L * 60L * 1000L // 1h

    /** Đăng ký các class config với Application context. */
    fun init(application: Application) {
        // Sửa theo project của bạn:
        // listOf(
        //     RemoteAdsConfiguration.getInstance(),
        //     RemoteUiConfiguration.getInstance(),
        //     RemoteLogicConfiguration.getInstance(),
        // ).forEach { it.init(application) }
    }

    private fun sync(remoteConfig: FirebaseRemoteConfig) {
        // Sửa theo project của bạn:
        // listOf(...).forEach { it.sync(remoteConfig) }
    }

    /**
     * Start fetching remote config right in Application.onCreate (instead of waiting for Splash).
     * Calling it multiple times fetches only once; the result is published via [isReady].
     */
    fun startFetch(isDebug: Boolean) {
        if (isFetchStarted) return
        isFetchStarted = true
        scope.launch {
            setupRemoteConfig(isDebug)
            _isReady.value = true
        }
    }

    /** Suspend until [isReady] first emits true. */
    suspend fun awaitReady() {
        isReady.first { it }
    }

    /**
     * Same process: debug always refetches; release refetches only if the last fetch is older
     * than [FETCH_INTERVAL_MS] (1h). Returns immediately if no refetch is needed.
     */
    suspend fun refetchIfNeeded(isDebug: Boolean) {
        if (!shouldRefetch(isDebug)) return
        setupRemoteConfig(isDebug)
    }

    private fun shouldRefetch(isDebug: Boolean): Boolean {
        if (isDebug) return true
        if (lastFetchAt < 0L) return true
        return SystemClock.elapsedRealtime() - lastFetchAt > FETCH_INTERVAL_MS
    }

    private suspend fun setupRemoteConfig(isDebug: Boolean) {
        val firebaseRemoteConfig = FirebaseRemoteConfig.getInstance()
        val configSettings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(if (isDebug) 0L else 3600L)
            .build()
        firebaseRemoteConfig.setConfigSettingsAsync(configSettings).await()
        val isSuccess = kotlin.runCatching {
            firebaseRemoteConfig.fetchAndActivate().await()
        }.onFailure { e ->
            if (e is CancellationException) throw e
        }.getOrElse { false }
        lastFetchAt = SystemClock.elapsedRealtime()
        if (isSuccess) {
            sync(firebaseRemoteConfig)
        }
    }
}
```

### Các điểm cần lưu ý

- **`scope` phải là scope dài hạn**, không phải `lifecycleScope`. Đây là điểm mấu chốt: khi Splash
  hết timeout, chỉ coroutine *đang chờ* bị hủy — fetch vẫn chạy tiếp. Response về ở giây thứ 12 thì
  `sync()` vẫn chạy, và các màn sau vẫn hưởng config mới. Nếu để `lifecycleScope`, timeout sẽ giết
  luôn fetch và mất hết lợi ích của việc fetch sớm.
- **`isReady` flip `true` cả khi fail**, nên `awaitReady()` không bao giờ treo vĩnh viễn — mất mạng
  thì Splash vẫn timeout và đi tiếp với cached/default values.
- **`isFetchStarted`** làm `startFetch()` idempotent, gọi nhiều nơi vẫn chỉ fetch một lần.
- **`lastFetchAt` dùng `SystemClock.elapsedRealtime()`**, không phải `System.currentTimeMillis()`.
  Elapsed realtime là monotonic nên khoảng 1h không bị lệch khi user chỉnh giờ máy. Nó reset khi
  process bị kill — đúng ý đồ: chỉ tính "tươi" trong cùng một process.
- **`lastFetchAt` được cập nhật cả khi fetch fail**, để lần fail vẫn tính vào interval, tránh
  hammer Firebase trong retry loop.
- **Rethrow `CancellationException`.** `runCatching` bắt cả `CancellationException`; nuốt nó sẽ phá
  cơ chế cancel của coroutine. Dòng `onFailure { if (e is CancellationException) throw e }` là bắt buộc.
- **`setConfigSettingsAsync(...).await()`** — có `.await()` để settings chắc chắn được áp trước khi
  `fetchAndActivate()` chạy.
- **Không set `setFetchTimeoutInSeconds`.** Xem phần "Về fetch timeout" bên dưới.

## Bước 2 — Fetch sớm trong `Application.onCreate()`

```kotlin
override fun onCreate() {
    super.onCreate()
    // ... Koin / DI setup ...
    FirebaseApp.initializeApp(this)
    RemoteInitializer.init(this)
    RemoteInitializer.startFetch(BuildConfig.build_debug) // <-- early fetch
    initAds()
    // ...
}
```

Thứ tự quan trọng: `startFetch` phải sau `FirebaseApp.initializeApp` và `RemoteInitializer.init`,
nhưng **trước** `initAds()` để fetch chạy song song với phần startup còn lại.

`build_debug` là flag phân biệt dev/production của project này. Codebase khác có thể dùng
`BuildConfig.DEBUG` hoặc flag flavor riêng — dùng đúng flag của bạn.

## Bước 3 — Chờ trên Splash

```kotlin
lifecycleScope.launch {
    awaitAll(
        async { requestUmp() },
        async {
            // Fetch already started in Application.onCreate; wait for it to be ready,
            // then refetch if debug or the last fetch is older than 1h (same process).
            withTimeoutOrNull(5000) {
                RemoteInitializer.awaitReady()
                RemoteInitializer.refetchIfNeeded(BuildConfig.build_debug)
            }
        }
    )
    initAds()
    // ... phần còn lại của splash flow ...
}
```

- **Timeout 5s bọc cả hai lệnh.** Nếu fetch đầu chậm, `awaitReady()` ăn gần hết budget và
  `refetchIfNeeded()` chỉ còn phần dư. Mạng khỏe thì `awaitReady()` trả về gần như tức thì.
- Muốn refetch có budget riêng thì bọc nó trong một `withTimeoutOrNull(...)` thứ hai thay vì chain
  trong cùng một block.
- `refetchIfNeeded` là no-op ở lần mở app đầu tiên (process vừa fetch xong qua `startFetch`, nên
  `lastFetchAt` còn mới và `shouldRefetch` trả false ở release).

### Về fetch timeout

`setFetchTimeoutInSeconds` **không** thay thế `withTimeoutOrNull` — chúng cắt ở hai tầng khác nhau:

| | `setFetchTimeoutInSeconds` | `withTimeoutOrNull` ở Splash |
| --- | --- | --- |
| Cắt cái gì | Chỉ HTTP request tới Firebase | Toàn bộ `awaitReady()` + `refetchIfNeeded()` |
| Ai bị dừng | Fetch abort thật, task trả về failed | Chỉ coroutine đang chờ; fetch vẫn chạy tiếp |
| Kết quả fetch trễ | Mất luôn | Vẫn về, vẫn `sync()`, dùng được cho màn sau |

Trong pattern này chỉ nên có **một** tầng timeout điều khiển hành vi: 5s ở Splash. Set fetch timeout
thấp (ví dụ 5s cho "khớp" với splash) là **có hại** — mạng chậm 8s lẽ ra vẫn kịp sync cho màn sau,
lại bị abort thẳng, tức tự vứt đi đúng cái lợi mà early-fetch mang lại.

Nhánh này bỏ hẳn `setFetchTimeoutInSeconds` và dùng default của SDK. Chỉ cân nhắc set (~30s) nếu
bạn muốn fail nhanh hơn để lần vào Splash sau được refetch sớm hơn.

## Bảng hành vi

| Tình huống | Kết quả |
| --- | --- |
| Cold start (process mới) | `Application` fetch; Splash `awaitReady()` chờ |
| Fetch xong trước khi Splash chạy | `awaitReady()` trả về ngay |
| Fetch fail / không mạng | `isReady` vẫn flip true; Splash timeout ở 5s |
| Vào lại Splash, cùng process, **debug** | Luôn refetch |
| Vào lại Splash, cùng process, release, lần cuối < 1h | Không refetch — dùng config hiện tại |
| Vào lại Splash, cùng process, release, lần cuối > 1h | Refetch |
| Process bị kill rồi mở lại | `lastFetchAt` reset → coi như cold start |

---

# Phần B — Bỏ `splash_timeout` (commit `593e22f`)

Độc lập với Phần A. Bỏ qua nếu codebase của bạn không có remote key `splash_timeout`.

Trước đây `splash_timeout` là một remote key chứa JSON `{delay_ms, waiting_ms}`, dùng để gate thời
điểm show ad splash. Cơ chế này bị bỏ vì hai `Job` chạy đua nhau (`jobAdSplash` / `jobNativeSplash`)
làm luồng show ad khó suy luận, trong khi giá trị remote hầu như không đổi so với default.

Cần xóa:

1. **Model** `remoteconfig/model/splash/SplashTimeout.kt` — xóa cả file.
2. **Trong `RemoteLogicConfiguration`** — xóa `data object SplashTimeOutConfig`, dòng
   `remoteConfig.saveToLocal(SplashTimeOutConfig)` trong `sync()`, và getter `val splashTimeout`.
3. **Trong `SplashActivity`** — xóa field `isFinishAdNative`, `jobAdSplash`, `jobNativeSplash`; xóa
   hai hàm `handleWaitingAdSplash()` và `handleDelayAdNative()`.
4. **`onAdComplete`** rút gọn còn gọi thẳng `showCurrentAd()`:

   ```kotlin
   override fun onAdComplete(adName: String) {
       when (adName) {
           AdSplashManager.TAG -> {
               isFinishAdSplash = true
               AdSplashManager.instance.showCurrentAd()
           }
       }
   }
   ```

5. **`onResume`** bỏ điều kiện `isFinishAdNative`:

   ```kotlin
   if (remoteAds.adSplashConfig.enable && isEnableAds() && isFinishAdSplash) {
       AdSplashManager.instance.onCheckShowAdsWhenFail()
   }
   ```

Sau khi xóa, nhớ dọn import thừa (`kotlinx.coroutines.Job`, import của `SplashTimeout`). Key
`splash_timeout` trên Firebase console có thể để lại — app không đọc nữa.

---

## Checklist

Phần A:

- [ ] Xác nhận `kotlinx.coroutines.tasks.await` compile được; thiếu thì add dependency.
- [ ] Tạo/sửa `RemoteInitializer`, điền `init()` / `sync()` cho các class config của bạn.
- [ ] `scope` là `CoroutineScope(SupervisorJob() + Dispatchers.IO)` — **không** dùng `lifecycleScope`.
- [ ] Giữ rethrow `CancellationException` trong `runCatching`.
- [ ] Gọi `RemoteInitializer.startFetch(isDebug)` trong `Application.onCreate()` sau Firebase init.
- [ ] Splash: thay lệnh fetch cũ bằng `awaitReady()` + `refetchIfNeeded()` trong `withTimeoutOrNull`.
- [ ] Xóa mọi lời gọi `setupRemoteConfig` / `fetchAndActivate` thủ công còn sót trên Splash.

Phần B (nếu áp dụng):

- [ ] Xóa `SplashTimeout.kt`, config key và getter trong `RemoteLogicConfiguration`.
- [ ] Dọn `jobAdSplash` / `jobNativeSplash` / `isFinishAdNative` trong `SplashActivity`.

Verify:

- [ ] Build compile (`./gradlew :app:compileDevDebugKotlin` hoặc variant tương ứng).
- [ ] Dev build luôn kéo config mới; release tái dùng config trong vòng 1h cùng một process.
- [ ] Bật airplane mode: Splash vẫn đi tiếp sau 5s, không treo.
