# SerenityPlayer

مشغّل Android مبني بـ Kotlin وJetpack Compose، بمعرّف الحزمة `com.serenity.player`.

## المتطلبات والتشغيل

- JDK 17
- Android SDK 34
- Gradle 8.4

افتح مجلد المشروع في Android Studio لمزامنة Gradle وتشغيل التطبيق على جهاز أو محاكي. لبناء Debug APK من الطرفية بعد إعداد Gradle Wrapper:

```bash
gradle wrapper --gradle-version 8.4
./gradlew :app:assembleDebug
```

## البناء على GitHub

يوجد workflow في `.github/workflows/build-android.yml`. ارفع محتويات المشروع إلى مستودع GitHub على فرع `main`، أو شغّله يدويًا من تبويب **Actions**. بعد نجاح التشغيل، نزّل `serenityplayer-debug-apk` من قسم **Artifacts** في صفحة التشغيل. لا يحتاج workflow إلى أسرار أو توقيع إصدار.

## المنفذ حاليًا

- فهرسة الصوت المحلي عبر MediaStore، بما فيه الوسائط المصنفة كبودكاست على Android 10+.
- مكتبة قابلة للبحث، المفضلة، ترتيب أساسي، وحفظ موضع التشغيل.
- تشغيل ExoPlayer بالخلفية عبر خدمة أمامية وجلسة وسائط وإشعار تحكم.
- تخطي الصمت عبر `SilenceSkippingAudioProcessor` المدمج في ExoPlayer.
- ثيم النظام/الفاتح/الداكن، ألوان تمييز، سرعة التشغيل، التكرار، الخلط، ومؤقت النوم.

التنفيذ الحالي هو أساس عملي للمواصفات، وليس كل تفاصيلها بعد: لا يتضمن Crossfade، المرئيات الصوتية المتعددة، قوائم تشغيل، شاشات مستقلة للفنانين والألبومات، أو إحصاءات مقاطع الصمت.
