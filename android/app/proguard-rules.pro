# R8 rules for Honeycomb War (release builds of both flavors).
# The app is a plain WebView around the web game in assets/www. AndroidX WebKit,
# Play services auth and Google Mobile Ads ship their own consumer rules, and
# org.json / HttpURLConnection are part of Android, so only our own code needs rules here.

# window.HWApp: the page calls these methods by name, so R8 must keep their names
# (the Bridge class itself may be renamed; WebView only looks at the annotated methods).
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Readable stack traces after deobfuscation (Play Console / retrace with mapping.txt)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
