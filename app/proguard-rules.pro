# Readable stack traces in crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# osmdroid has optional integrations that are not on the classpath
-dontwarn org.osmdroid.**

# WorkManager keeps its jobs in a Room database, and Room creates the generated
# WorkDatabase_Impl by reflection. Room 2.6's own rule keeps that class but not its
# constructor, which R8's full mode then removes (crash on start).
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# WorkManager starts this class by the name it was planned under, and phones still have a check
# planned by a version before 1.3.0. While free appointments are closed nothing in the app refers
# to it, so without this rule R8 removes it, and people are never told that the alerts have stopped.
-keep class io.github.passradar.work.CheckWorker { <init>(...); }
