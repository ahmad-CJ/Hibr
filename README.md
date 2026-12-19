# حِبر (Hibr) — المراحل 1 إلى 5

تطبيق تصميم للأندرويد (Kotlin + Jetpack Compose).

## البناء بدون Android Studio
1. ارفع محتوى هذا المجلد إلى مستودع GitHub جديد (فرع main).
2. Actions ← **Build Hibr APK** ← حمّل `hibr-debug-apk` وثبّته للتجربة.
   (نسخ debug تستخدم إعلانات اختبار Google. في الإعدادات مفتاح «فتح كل الجودات» للتجربة بدون دفع.)
3. للنشر: Actions ← **Build Hibr release (AAB)** بعد إضافة أسرار التوقيع (راجع `hibr-docs/PLAY_CHECKLIST.md`).

## المجلدات المرافقة
- `hibr-cloudflare`: الخطوط (ترفع على Cloudflare Pages).
- `hibr-site`: السياسة والشروط وapp-ads.txt (Cloudflare Pages).
- `hibr-store`: أيقونة 512 ورسم الميزات.
- `hibr-docs`: دليل النشر على Google Play.

## قبل أي بناء للنشر
غيّر `applicationId` و`namespace`، وعبّئ `Config.kt`، واستبدل العناصر النائبة في صفحات الموقع.
