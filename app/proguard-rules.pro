# FOOD RESCUE INDIA — R8 / ProGuard rules
# The app uses no reflection-based serialization (all JSON is manual),
# so default Android optimization rules suffice. Keep the few classes
# accessed by the Android framework safe.

-keep class com.foodrescueindia.app.model.** { *; }
-keep class com.foodrescueindia.app.data.** { *; }

# Material / AndroidX safety nets
-dontwarn com.google.android.material.**
-dontwarn androidx.**
