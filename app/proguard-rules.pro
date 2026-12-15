# Glance creates each ActionCallback by reflection (actionRunCallback<T>()), through its no-argument
# constructor: without this rule an R8 pass over the app's own code removes it and a tick does nothing
# (NoSuchMethodException TickCallback.<init>, seen on the Z Fold, plan 06-08).
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
