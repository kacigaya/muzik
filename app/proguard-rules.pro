-keep class !org.mozilla.javascript.optimizer.**,!org.mozilla.javascript.commonjs.**,!org.mozilla.javascript.engine.**,org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn javax.script.**
-dontwarn java.beans.**
-dontwarn jdk.dynalink.**
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }
-keepnames class * extends java.lang.Throwable
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class app.muzik.data.remote.youtube.YouTube {
    public static ** INSTANCE;
    public *** searchAlbums(...);
    public *** tracks(...);
    public *** radio(...);
    public *** audio(app.muzik.data.model.Track,boolean);
}
-keep class app.muzik.data.model.Track
-keep class app.muzik.data.model.MusicCollection
-keep class app.muzik.data.remote.youtube.AudioSource {
    public *** getUrl();
    public int getItag();
}
-keep class kotlinx.coroutines.BuildersKt { public static *** runBlocking(...); }
-keep class kotlin.coroutines.EmptyCoroutineContext { public static ** INSTANCE; }
-keep interface kotlin.coroutines.CoroutineContext
-keep interface kotlin.coroutines.Continuation
-keep interface kotlinx.coroutines.CoroutineScope
-keep interface kotlin.jvm.functions.Function2 { public *** invoke(...); }
