# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see:
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line numbers and source filenames for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# ---- Thirukanidha Jyotish JSON, Profile, Deep-Link & Open-Meteo Models ----
# Explicitly keep all serialized / JSON / location / chart input data classes & fields
-keep class com.example.data.SavedProfile { *; }
-keep class com.example.data.LocalDateTimeParts { *; }
-keep class com.example.data.CityLocation { *; }
-keep class com.example.data.ResolvedTimezoneOffset { *; }
-keep class com.example.data.ParsedDeepLinkChart { *; }
-keep class com.example.data.ThemePreference { *; }
-keep class com.example.data.ThemePalette { *; }
-keep class com.example.data.** { *; }

# Keep astronomical domain models, ChartInput/ChartCalculation DTOs, and enum entries
-keep class com.example.astro.ChartCalculation { *; }
-keep class com.example.astro.PlanetaryPosition { *; }
-keep class com.example.astro.RasiInfo { *; }
-keep class com.example.astro.NakshatraInfo { *; }
-keep class com.example.astro.DashaBalance { *; }
-keep class com.example.astro.DashaNode { *; }
-keep class com.example.astro.ActiveDashaPath { *; }
-keep class com.example.astro.VimshottariTree { *; }
-keep class com.example.astro.PeyarchiWindow { *; }
-keep class com.example.astro.TransitCardData { *; }
-keep class com.example.astro.GocharaSnapshot { *; }
-keep class com.example.astro.TimeMachineMatch { *; }
-keep class com.example.astro.TimeMachineSearchResult { *; }
-keep class com.example.astro.ElongationWarning { *; }
-keep class com.example.astro.LagnaSignature { *; }
-keep class com.example.astro.AspectClashEvaluation { *; }
-keep class com.example.astro.RatedMahadasha { *; }
-keep class com.example.astro.ParallelTimelineSegment { *; }
-keep class com.example.astro.FlaggedDashaWindow { *; }
-keep class com.example.astro.DashaSandhiOverlap { *; }
-keep class com.example.astro.ActiveDashaBrief { *; }
-keep class com.example.astro.PoruthamAnalysis { *; }
-keep class com.example.astro.TamilSolarDateInfo { *; }
-keep class com.example.astro.PanchangamLimbEntry { *; }
-keep class com.example.astro.VratamTag { *; }
-keep class com.example.astro.DailyTimingSlot { *; }
-keep class com.example.astro.HoraSlot { *; }
-keep class com.example.astro.ChandrashtamaInfo { *; }
-keep class com.example.astro.PanchangamSnapshot { *; }
-keep class com.example.astro.VargaAndDignityEngine$MutualFriendship { *; }
-keep enum com.example.astro.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Export payload & generated file descriptors
-keep class com.example.export.ExportFormat { *; }
-keep class com.example.export.ExportPayload { *; }
-keep class com.example.export.GeneratedExportFile { *; }

# Keep OkHttp / Kotlin coroutines optional platform references without R8 warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
