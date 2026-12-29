# HeadUp Notification - Migration Guide

Detailed guide to migrate HeadUp Notification feature from this project to another.

## 📋 Overview

HeadUp Notification displays custom notification banner when:
- User opens app for the first time (enters MainActivity) → **Foreground Notification**
- App goes to background → **Background Notification**

Feature bao gồm:
- ✅ Custom notification layout (collapsed + expanded)
- ✅ Dark mode support (auto-adjust text color)
- ✅ BuildConfig flag to enable/disable
- ✅ Lifecycle-aware (Activity + Process lifecycle)
- ✅ In-memory session tracking (resets when process is killed)

---

## 📦 Step 1: Copy Files

### 1.1. Copy Kotlin Class

Copy file: `utils/HeadUpNotification.kt` → `{your_package}/utils/HeadUpNotification.kt`

```
app/src/main/java/com/ag/sampleadsfirstflow/utils/HeadUpNotification.kt
```

**Need to change:**
- Change package name
- Change `R.layout.layout_expand_notification` → your layout
- Đổi `R.layout.layout_collapse_notification` → layout của bạn
- Đổi `SplashActivity::class.java` → Activity entry point của bạn
- Đổi strings: `R.string.header_noty_home`, `R.string.des_noty_home`, etc.

---

## 🎨 Step 2: Copy Resources

### 2.1. Copy Layout Files

Copy 2 layout files:

```
app/src/main/res/layout/layout_collapse_notification.xml
app/src/main/res/layout/layout_expand_notification.xml
```

**layout_collapse_notification.xml** - Collapsed notification view:
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="8dp">

    <TextView
        android:id="@+id/tvHeadLine"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/header_noty_home"
        android:textSize="14sp"
        android:textStyle="bold" />

    <TextView
        android:id="@+id/tvContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:text="@string/des_noty_home"
        android:textSize="12sp" />
</LinearLayout>
```

**layout_expand_notification.xml** - Expanded notification view (similar to collapsed):
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="12dp">

    <TextView
        android:id="@+id/tvHeadLine"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/header_noty_home"
        android:textSize="14sp"
        android:textStyle="bold" />

    <TextView
        android:id="@+id/tvContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:text="@string/des_noty_home"
        android:textSize="12sp" />
</LinearLayout>
```

### 2.2. Copy Strings

Thêm vào `res/values/strings.xml`:

```xml
<!-- HeadUp Notification - FAKE DATA, NEED TO CHANGE LATER -->
<string name="header_noty_home">Fake Data, need to change later</string>
<string name="des_noty_home">Fake Data, need to change later</string>
<string name="header_noty_out_app">Fake Data, need to change later</string>
<string name="des_noty_out_app">Fake Data, need to change later</string>
```

---

## ⚙️ Step 3: Setup BuildConfig Flag

Thêm BuildConfig flag vào `app/build.gradle.kts`:

```kotlin
android {
    // ...

    buildFeatures {
        buildConfig = true
    }

    flavorDimensions += "environment"
    productFlavors {
        create("product") {
            dimension = "environment"
            buildConfigField("boolean", "ENABLE_HEADUP_NOTIFICATION", "false")
            // ... other configs
        }
        create("dev") {
            dimension = "environment"
            buildConfigField("boolean", "ENABLE_HEADUP_NOTIFICATION", "false")
            // ... other configs
        }
    }
}
```

**Note:** Default `false`, enable when needed: `"true"`

---

## 🚀 Step 4: Setup in Application Class

Trong `MyApplication.kt` (hoặc Application class của bạn):

### 4.1. Setup

Tạo file `HeadUpNotificationManager.kt` — chứa toàn bộ lifecycle logic, tách biệt khỏi Application class:

```kotlin
object HeadUpNotificationManager {

    private const val TAG = "HeadUpNotificationManager"

    fun register(application: Application) {
        val headUpNotification = HeadUpNotification.getInstance()
        headUpNotification.createHeadUpNotificationChannel(application)
        registerActivityLifecycle(application, headUpNotification)
        registerProcessLifecycle(application, headUpNotification)
    }

    private fun registerActivityLifecycle(
        application: Application,
        headUpNotification: HeadUpNotification
    ) {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                if (activity !is MainActivity) return

                headUpNotification.clearNotification(activity, HeadUpNotification.BACKGROUND_NOTIFICATION_ID)

                try {
                    val notification = headUpNotification.getOnAppForegroundedNotification(activity)
                    val notificationManager = activity.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(HeadUpNotification.FOREGROUND_NOTIFICATION_ID, notification)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to show foreground notification", e)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    private fun registerProcessLifecycle(
        application: Application,
        headUpNotification: HeadUpNotification
    ) {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                headUpNotification.clearNotification(
                    application,
                    HeadUpNotification.BACKGROUND_NOTIFICATION_ID
                )
            }

            override fun onStop(owner: LifecycleOwner) {
                try {
                    val notification = headUpNotification.getOnAppBackgroundedNotification(application)
                    val notificationManager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(HeadUpNotification.BACKGROUND_NOTIFICATION_ID, notification)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to show background notification", e)
                }
            }
        })
    }
}
```

**Cần sửa:**
- `MainActivity` → Activity chính của bạn

### 4.2. Register trong Application

```kotlin
class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.ENABLE_HEADUP_NOTIFICATION) {
            HeadUpNotificationManager.register(this)
        }

        // ... rest of code
    }
}
```

---

## 📝 Step 5: AndroidManifest.xml (Optional)

No special permission needed for regular notifications. If you want to be sure:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
```

---

## ✅ Step 6: Testing

### 6.1. Enable Feature

Trong `build.gradle.kts`, set:
```kotlin
buildConfigField("boolean", "ENABLE_HEADUP_NOTIFICATION", "true")
```

### 6.2. Test Scenarios

**Test 1: Foreground Notification**
1. Open app (or force stop then reopen)
2. Enter MainActivity for first time in session
3. ✅ Expect: Notification appears (check your fake data string)
4. Force stop app, reopen → notification appears again (process restart resets state)

**Test 2: Background Notification**
1. Enter MainActivity
2. Press Home button (app background)
3. ✅ Expect: Background notification appears (check your fake data string)

**Test 3: Clear Notification**
1. App in background (with background notification showing)
2. Tap notification or reopen app
3. ✅ Expect: Background notification is cleared

**Test 4: Dark Mode**
1. Enable Dark Mode trên thiết bị
2. Trigger notification
3. ✅ Expect: Text color automatically changes to white

---

## 🎯 Customization

### Custom Notification Text

Edit in `strings.xml`:
```xml
<string name="header_noty_home">Your custom title</string>
<string name="des_noty_home">Your custom message</string>
```

### Custom Notification Icon

Trong `HeadUpNotification.kt`:
```kotlin
.setSmallIcon(R.mipmap.ic_launcher_round) // Đổi icon
.setColor(context.resources.getColor(R.color.your_color, context.theme))
```

### Custom Layout

Edit `layout_collapse_notification.xml` and `layout_expand_notification.xml` according to design.

**Important:** Keep the same `android:id`:
- `@+id/tvHeadLine`
- `@+id/tvContent`

Or edit in `HeadUpNotification.kt`:
```kotlin
setTextViewText(R.id.yourNewId, "...")
```

### Custom Channel

Trong `HeadUpNotification.kt`:
```kotlin
companion object {
    const val HEADER_CHANNEL_ID = "YOUR_CHANNEL_ID"
    const val HEADER_CHANNEL_NAME = "Your Channel Name"
    const val HEADER_CHANNEL_DESCRIPTION = "Your description"
}
```

---

## 🐛 Troubleshooting

### Issue 1: Notification không hiện

**Check:**
1. BuildConfig flag = `true`?
2. Called `createHeadUpNotificationChannel()` in Application?
3. User granted permission `POST_NOTIFICATIONS` (Android 13+)?
4. Check Logcat for exceptions?

### Issue 2: Text color incorrect

**Fix:** Check dark mode detection:
```kotlin
private fun getTextColorBasedOnTheme(context: Context): Int {
    val isDarkMode = when (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) {
        Configuration.UI_MODE_NIGHT_YES -> true
        else -> false
    }
    return if (isDarkMode)
        ContextCompat.getColor(context, R.color.white)
    else
        ContextCompat.getColor(context, R.color.black)
}
```

### Issue 3: Crash khi show notification

**Possible causes:**
- Layout resource không tồn tại
- String resource missing
- NotificationManager null
- Permission denied (Android 13+)

**Fix:** Wrap trong try-catch:
```kotlin
try {
    val notification = headUpNotification.getOnAppForegroundedNotification(activity)
    notificationManager.notify(id, notification)
} catch (e: Exception) {
    Log.e(TAG, "Failed to show notification", e)
}
```

---

## 📚 Additional Notes

### Dependencies Required

```kotlin
// In app/build.gradle.kts
dependencies {
    implementation("androidx.lifecycle:lifecycle-process:2.8.9")
    implementation("androidx.core:core-ktx:1.15.0")

}
```

### Notification Priority Levels

HeadUp Notification uses `PRIORITY_HIGH` to display heads-up banner:

```kotlin
.setPriority(NotificationCompat.PRIORITY_HIGH)
.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
```

**Other options:**
- `PRIORITY_DEFAULT` - Normal notification
- `PRIORITY_LOW` - Silent notification
- `PRIORITY_MIN` - Minimized notification

### Best Practices

1. **Always wrap notification calls in try-catch** - Avoid crashes
2. **Use BuildConfig flag** - Easy enable/disable
3. **Tách lifecycle logic vào `HeadUpNotificationManager`** - Application class gọn hơn
4. **Support Dark Mode** - Better UX
5. **Clear old notifications** - Prevent notification spam
6. **Test on Android 13+** - Notification permission required

---

## 📖 Related Documentation

- [README.md - HeadUp Notifications Section](README.md#-headup-notifications)
- [Android Notification Guide](https://developer.android.com/develop/ui/views/notifications)
- [RemoteViews Documentation](https://developer.android.com/reference/android/widget/RemoteViews)

---

## 🔗 Quick Links

| File | Purpose |
|------|---------|
| `HeadUpNotification.kt` | Core notification logic |
| `HeadUpNotificationManager.kt` | Lifecycle registration (Activity + Process) |
| `MyApplication.kt` | Calls `HeadUpNotificationManager.register(this)` |
| `layout_collapse_notification.xml` | Collapsed view |
| `layout_expand_notification.xml` | Expanded view |
| `strings.xml` | Notification text |
| `build.gradle.kts` | BuildConfig flag |

---

## ✅ Checklist

Copy this checklist when migrating:

- [ ] Copy `HeadUpNotification.kt` + change package/resources
- [ ] Copy 2 layout files (collapse + expand)
- [ ] Add strings to `strings.xml`
- [ ] Add BuildConfig flag to `build.gradle.kts`
- [ ] Copy `HeadUpNotificationManager.kt` + change MainActivity reference
- [ ] Call `HeadUpNotificationManager.register(this)` in Application class
- [ ] Test foreground notification
- [ ] Test background notification
- [ ] Test dark mode
- [ ] Test clear notification
- [ ] Add permission Android 13+ (optional)
- [ ] Custom text/icon/layout (optional)

---

**Migration completed!** 🎉

Nếu cần hỗ trợ thêm, check [Troubleshooting](#-troubleshooting) section hoặc xem code example trong project này.
