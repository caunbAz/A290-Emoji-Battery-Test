# Lockscreen Notification - Migration Guide

Detailed guide to migrate Lockscreen Notification feature from this project to another.

## 📋 Overview

Lockscreen Notification displays reminders on the lockscreen according to daily schedule:
- Uses **AlarmManager** to schedule notifications at fixed times
- Displays **full-screen intent** on lockscreen with random content
- Schedule from **Firebase Remote Config**
- Automatically reschedules after each display

Feature bao gồm:
- ✅ AlarmManager scheduling (exact alarm with fallback)
- ✅ Full-screen lockscreen activity (bottom sheet style)
- ✅ 5 reminder templates với images khác nhau
- ✅ Remote Config cho schedule times
- ✅ BuildConfig flag to enable/disable
- ✅ Auto-reschedule after each notification

---

## 📁 Files Overview

```
notification/
├── LockscreenNotificationHelper.kt    ← Entry point, setup schedules
├── NotifyLockScreenReceiver.kt        ← BroadcastReceiver triggered by AlarmManager
├── NotificationFactory.kt             ← Interface
├── NotificationFactoryImpl.kt         ← Build & show notification
├── NotificationType.kt                ← Notification type constants
├── lockscreen/
│   └── NotifyLockScreenActivity.kt    ← Full-screen activity on lockscreen
├── alarm/
│   ├── NotificationExecutor.kt        ← Interface for scheduling
│   ├── AlarmManagerNotifyExecutor.kt   ← AlarmManager implementation
│   └── Schedule.kt                    ← Schedule models (Day, Hour, Week, Month)
└── model/
    └── ReminderModel.kt               ← Reminder content (title, cta, image)
```

---

## 📦 Step 1: Copy Kotlin Files

Copy the entire `notification/` folder to project:

```
app/src/main/java/{your_package}/notification/
```

### Files cần copy (9 files):

1. `LockscreenNotificationHelper.kt`
2. `NotifyLockScreenReceiver.kt`
3. `NotificationFactory.kt`
4. `NotificationFactoryImpl.kt`
5. `NotificationType.kt`
6. `lockscreen/NotifyLockScreenActivity.kt`
7. `alarm/NotificationExecutor.kt`
8. `alarm/AlarmManagerNotifyExecutor.kt`
9. `alarm/Schedule.kt`
10. `model/ReminderModel.kt`

**Need to change in each file:**
- Package name
- Import references

### Key file: LockscreenNotificationHelper.kt

```kotlin
object LockscreenNotificationHelper {
    fun setupLockscreenNotifications(context: Context) {
        if (!BuildConfig.ENABLE_LOCKSCREEN_NOTIFICATION) {
            Log.d(TAG, "Lockscreen notification disabled by BuildConfig")
            return
        }
        // Fetch schedules from remote config
        val schedules = remoteAds.lockscreenNotificationSchedules
        // Setup AlarmManager for each schedule
        schedules.forEach { (hour, minute) ->
            executor.pushIntervalOfDay(context, Schedule.Day(hour, minute), ...)
        }
    }
}
```

### Key file: NotifyLockScreenActivity.kt

```kotlin
class NotifyLockScreenActivity : BaseActivity<...>() {
    // Shows random reminder on lockscreen
    // Has "Open App" and "Close" buttons
    // Uses showOnLockScreen + keyguardManager for Android O_MR1+
}
```

---

## 🎨 Step 2: Copy Resources

### 2.1. Layout Files (2 files)

```
res/layout/activity_notify_lock_screen.xml    ← Full-screen lockscreen UI
res/layout/layout_notification_reminder.xml   ← Notification RemoteViews
```

### 2.2. Drawable Resources (7 files)

```
res/drawable/bg_radius_16_top.xml             ← White bg, 16dp top corners
res/drawable/ic_notification_bell.xml         ← Bell icon cho notification
res/drawable/lock_new_1.webp                  ← Reminder image 1
res/drawable/lock_new_2.webp                  ← Reminder image 2
res/drawable/lock_new_3.webp                  ← Reminder image 3
res/drawable/lock_new_4.webp                  ← Reminder image 4
res/drawable/lock_new_5.webp                  ← Reminder image 5
```

**Note:** Thay 5 file `lock_new_*.webp` bằng hình phù hợp với app của bạn.

### 2.3. String Resources

Thêm vào `res/values/strings.xml`:

```xml
<!-- Lockscreen Reminders - FAKE DATA, NEED TO CHANGE LATER -->
<string name="lockscreen_reminder_1_title">Fake Data, need to change later</string>
<string name="lockscreen_reminder_cta_1">Fake Data, need to change later</string>

<string name="lockscreen_reminder_2_title">Fake Data, need to change later</string>
<string name="lockscreen_reminder_cta_2">Fake Data, need to change later</string>

<string name="lockscreen_reminder_3_title">Fake Data, need to change later</string>
<string name="lockscreen_reminder_cta_3">Fake Data, need to change later</string>

<string name="lockscreen_reminder_4_title">Fake Data, need to change later</string>
<parameter name="lockscreen_reminder_cta_4">Fake Data, need to change later</string>

<string name="lockscreen_reminder_5_title">Fake Data, need to change later</string>
<string name="lockscreen_reminder_cta_5">Fake Data, need to change later</string>
```

**Customize:** Change title and CTA text to match your app.

---

## ⚙️ Step 3: AndroidManifest.xml

### 3.1. Permissions

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
```

### 3.2. Activity & Receiver

```xml
<!-- Lockscreen Notification Activity -->
<activity
    android:name=".notification.lockscreen.NotifyLockScreenActivity"
    android:excludeFromRecents="true"
    android:exported="false"
    android:launchMode="singleInstance"
    android:screenOrientation="portrait"
    android:showOnLockScreen="true"
    tools:ignore="DiscouragedApi,LockedOrientationActivity" />

<!-- Lockscreen Notification Receiver -->
<receiver
    android:name=".notification.NotifyLockScreenReceiver"
    android:enabled="true"
    android:exported="false" />
```

---

## ⚙️ Step 4: BuildConfig Flag

Thêm vào `app/build.gradle.kts`:

```kotlin
productFlavors {
    create("product") {
        buildConfigField("boolean", "ENABLE_LOCKSCREEN_NOTIFICATION", "false")
    }
    create("dev") {
        buildConfigField("boolean", "ENABLE_LOCKSCREEN_NOTIFICATION", "false")
    }
}
```

---

## 🔧 Step 5: Remote Config

### 5.1. Firebase Remote Config Key

Thêm key vào `RemoteAdsConfiguration.kt`:

```kotlin
object LockscreenSchedulesConfig : RemoteConfigEntry<String>(
    key = "time_noti_reminder",
    default = "03:00,08:00,13:00,18:00,23:00"
)

val lockscreenNotificationSchedules: List<Pair<Int, Int>>
    get() = runCatching {
        LockscreenSchedulesConfig.get()
            .split(",")
            .mapNotNull { timeStr ->
                val parts = timeStr.trim().split(":")
                if (parts.size == 2) {
                    val hour = parts[0].toIntOrNull()
                    val minute = parts[1].toIntOrNull()
                    if (hour != null && minute != null) Pair(hour, minute) else null
                } else null
            }
    }.getOrElse { emptyList() }
```

### 5.2. Firebase Console

Tạo key trên Firebase Remote Config:
- **Key:** `time_noti_reminder`
- **Value:** `"03:00,08:00,13:00,18:00,23:00"`
- **Format:** `HH:mm` separated by commas

---

## 🚀 Step 6: Setup trong App

Call setup **after remote config has been fetched**:

```kotlin
// In callback after remote config fetch succeeds
LockscreenNotificationHelper.setupLockscreenNotifications(context)
```

**Example in SplashActivity or after RemoteConfig fetch:**

```kotlin
RemoteInitializer.init(this) {
    // Remote config fetched
    LockscreenNotificationHelper.setupLockscreenNotifications(this)
}
```

---

## 🔐 Step 7: Permission Handling (Android 13+ & 14+)

Lockscreen notification requires proper permission handling:

1. **Android 13+ (TIRAMISU)**: Requires `POST_NOTIFICATIONS` permission
2. **Android 14+ (UPSIDE_DOWN_CAKE)**: Requires Full Screen Intent permission

### 7.1. Helper Function

Copy helper function from `NotificationFactoryImpl.kt`:

```kotlin
fun Context.isUseFullScreenIntent(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        getNotificationManager().canUseFullScreenIntent()
    } else {
        true // Always allowed on Android 13 and below
    }
}

private fun Context.getNotificationManager(): NotificationManager {
    return getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
```

### 7.2. Permission Flow trong MainActivity

```kotlin
class MainActivity : BaseActivity<...>() {

    private val notificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            setupLockscreenNotification()
        }
    }

    private val launcherFullScreenIntent = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Check again after returning from Settings
        if (isUseFullScreenIntent()) {
            LockscreenNotificationHelper.setupLockscreenNotifications(this)
        }
    }

    private fun requestFullScreenIntent() {
        AppOpenManager.getInstance().disableAdResumeByClickAction()
        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        launcherFullScreenIntent.launch(intent)
    }

    private fun setupLockscreenNotification() {
        if (!BuildConfig.ENABLE_LOCKSCREEN_NOTIFICATION) return

        if (isUseFullScreenIntent()) {
            LockscreenNotificationHelper.setupLockscreenNotifications(this)
        } else {
            // Android 14+ requires full screen intent permission
            NotificationDialog()
                .setOnAcceptClick { requestFullScreenIntent() }
                .show(supportFragmentManager, "FullScreenIntentDialog")
        }
    }

    @android.annotation.SuppressLint("InlinedApi")
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!isNotificationGranted()) {
                // Show dialog first, then request permission
                NotificationDialog()
                    .setOnAcceptClick {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .show(supportFragmentManager, "NotificationDialog")
            } else {
                // Permission already granted
                setupLockscreenNotification()
            }
        } else {
            // Below Android 13, notification permission is granted by default
            setupLockscreenNotification()
        }
    }

    private fun isNotificationGranted(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request notification permission (handles lockscreen setup chain)
        if (BuildConfig.ENABLE_LOCKSCREEN_NOTIFICATION) {
            requestNotificationPermission()
        }
    }
}
```

### 7.3. Permission Flow Diagram

```
┌────────────────────────────────────────────────────────────────────┐
│ 1. requestNotificationPermission()                                  │
│    ├─ Android 12-: setupLockscreenNotification() trực tiếp        │
│    └─ Android 13+: Check POST_NOTIFICATIONS permission             │
│        ├─ Granted: setupLockscreenNotification()                   │
│        └─ Not granted: Show NotificationDialog → Request permission│
├────────────────────────────────────────────────────────────────────┤
│ 2. setupLockscreenNotification()                                    │
│    ├─ Android 13-: Setup directly                                  │
│    └─ Android 14+: Check canUseFullScreenIntent()                  │
│        ├─ Allowed: LockscreenNotificationHelper.setup()            │
│        └─ Not allowed: Show dialog → Open Settings                 │
├────────────────────────────────────────────────────────────────────┤
│ 3. After Settings (launcherFullScreenIntent callback)              │
│    └─ Check again → If allowed → Setup lockscreen notifications   │
└────────────────────────────────────────────────────────────────────┘
```

---

## 🔄 Notification Flow

```
┌─────────────────────────────────────────────────────────────────┐
│ 1. App Start                                                     │
│    └─ Remote Config fetch → LockscreenNotificationHelper.setup() │
│       └─ Parse schedules: "03:00,08:00,13:00,18:00,23:00"       │
│       └─ For each time → AlarmManager.setExactAndAllowWhileIdle()│
├─────────────────────────────────────────────────────────────────┤
│ 2. Alarm Triggered (e.g. 08:00)                                  │
│    └─ NotifyLockScreenReceiver.onReceive()                       │
│       └─ NotificationFactory.pushNotificationByType(Reminder)    │
│       └─ Reschedule next day at same time                        │
├─────────────────────────────────────────────────────────────────┤
│ 3. Notification Shown                                            │
│    └─ Full-screen intent → NotifyLockScreenActivity              │
│       └─ Random reminder from listReminder (5 templates)         │
│       └─ User taps "Open" → SplashActivity                      │
│       └─ User taps "Close" → Activity finishes                   │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🎯 Customization

### Custom Schedule Times

Sửa default schedule trong `LockscreenNotificationHelper.kt`:
```kotlin
private val DEFAULT_SCHEDULES = listOf(
    Pair(8, 0),   // 08:00
    Pair(12, 0),  // 12:00
    Pair(20, 0),  // 20:00
)
```

Or edit via Firebase Remote Config (no need to release new app).

### Custom Reminder Content

Edit in `ReminderModel.kt`:
```kotlin
val listReminder = listOf(
    ReminderModel(
        title = R.string.your_title,
        cta = R.string.your_cta,
        image = R.drawable.your_image
    ),
    // ... add/remove reminders
)
```

### Custom Lockscreen Layout

Edit `activity_notify_lock_screen.xml`:
- App icon, title
- Image thumbnail (currently 55% width, 1:1 ratio)
- CTA button style
- Close button

### Custom Notification Layout

Edit `layout_notification_reminder.xml`:
- Title style (14sp bold)
- Description style (12sp)

---

## 🐛 Troubleshooting

### Issue 1: Notification not showing at correct time

**Check:**
1. `SCHEDULE_EXACT_ALARM` permission added?
2. Device disabled exact alarm for app? (Settings → Apps → Alarms & Reminders)
3. Battery optimization disabled for app?
4. Doze mode blocking alarm?

**Note:** On some OEMs (Xiaomi, Huawei, Samsung), exact alarm may be delayed by battery optimization.

### Issue 2: Activity không show trên lockscreen

**Check:**
1. `android:showOnLockScreen="true"` trong manifest?
2. `android:launchMode="singleInstance"`?
3. Code `setShowWhenLocked(true)` / `setTurnScreenOn(true)` cho Android O_MR1+?
4. WAKE_LOCK permission?

### Issue 3: Notification only shows once

**Fix:** Check reschedule logic in `NotifyLockScreenReceiver`:
```kotlin
// After showing notification, must reschedule for tomorrow
executor.pushIntervalOfDay(context, schedule, ...)
```

### Issue 4: Remote Config schedule not working

**Check:**
1. Key `time_noti_reminder` has correct format? (`"HH:mm,HH:mm"`)
2. Remote config fetched successfully before calling setup?
3. Parse logic handles edge cases? (empty string, wrong format)

---

## 📚 AlarmManager Notes

### Exact vs Inexact Alarms

```kotlin
// Exact alarm (preferred, requires SCHEDULE_EXACT_ALARM permission)
alarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, triggerTime, pendingIntent)

// Fallback if exact alarm not available
alarmManager.setAndAllowWhileIdle(RTC_WAKEUP, triggerTime, pendingIntent)
```

### Schedule.Day Logic

```kotlin
// If schedule time has passed today → schedule for tomorrow
val calendar = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, hour)
    set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0)
    if (timeInMillis <= System.currentTimeMillis()) {
        add(Calendar.DAY_OF_YEAR, 1) // Tomorrow
    }
}
```

---

## 🔗 Quick Links

| File | Purpose |
|------|---------|
| `LockscreenNotificationHelper.kt` | Entry point, setup schedules |
| `NotifyLockScreenActivity.kt` | Full-screen lockscreen UI |
| `NotifyLockScreenReceiver.kt` | BroadcastReceiver (AlarmManager trigger) |
| `NotificationFactoryImpl.kt` | Build notification with RemoteViews |
| `AlarmManagerNotifyExecutor.kt` | AlarmManager scheduling logic |
| `Schedule.kt` | Schedule models (Day, Hour, Week, Month) |
| `ReminderModel.kt` | Reminder content (5 templates) |
| `RemoteAdsConfiguration.kt` | Remote Config cho schedules |
| `activity_notify_lock_screen.xml` | Lockscreen activity layout |
| `layout_notification_reminder.xml` | Notification RemoteViews layout |
| `build.gradle.kts` | BuildConfig flag |

---

## ✅ Checklist

Copy this checklist when migrating:

- [ ] Copy folder `notification/` (10 Kotlin files) + change package
- [ ] Copy `activity_notify_lock_screen.xml`
- [ ] Copy `layout_notification_reminder.xml`
- [ ] Copy drawables: `bg_radius_16_top.xml`, `ic_notification_bell.xml`, `lock_new_1-5.webp`
- [ ] Add strings (5 reminder titles + 5 CTAs)
- [ ] Add permissions: `WAKE_LOCK`, `SCHEDULE_EXACT_ALARM`, `POST_NOTIFICATIONS` and `USE_FULL_SCREEN_INTENT`
- [ ] Add Activity + Receiver in AndroidManifest
- [ ] Add BuildConfig flag `ENABLE_LOCKSCREEN_NOTIFICATION`
- [ ] Add Remote Config key `time_noti_reminder`
- [ ] Add `lockscreenNotificationSchedules` property in RemoteAdsConfiguration
- [ ] Call `setupLockscreenNotifications()` after remote config fetch
- [ ] Change `SplashActivity` reference in `NotifyLockScreenActivity`
- [ ] Customize reminder content (images, titles, CTAs)
- [ ] Test schedule notification
- [ ] Test lockscreen display
- [ ] Test reschedule after trigger
- [ ] Test BuildConfig flag disable

---

**Migration completed!**

Xem thêm: [MIGRATION_HEADUP_NOTIFICATION.md](MIGRATION_HEADUP_NOTIFICATION.md) cho HeadUp Notification feature.
