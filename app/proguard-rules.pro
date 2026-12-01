# Glance creates ActionCallback classes by reflection through their no-arg constructor
# (actionRunCallback<T>()). R8 sees no direct call to it and strips it, so the widget's
# button throws NoSuchMethodException in release builds only.
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    <init>();
}
