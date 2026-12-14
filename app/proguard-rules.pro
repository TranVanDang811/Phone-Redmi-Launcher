# Keep NotificationListenerService entry point
-keep class com.dang.launcher.service.notification.DangNotificationListenerService { *; }

# Keep domain models for reflection/serialization safety
-keep class com.dang.launcher.domain.model.** { *; }
