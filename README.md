# PulsePitch (نبض الملعب) — Real Android Liquid Glass Live Scores App

تطبيق أندرويد حقيقي مبني بـ **Jetpack Compose + Material 3** مع مكتبات **Liquid Glass** الحقيقية (`io.github.kyant0:backdrop:2.0.1` + `dev.chrisbanes.haze:haze-glass:2.2.0`)، متصل مباشرة بنقاط **ESPN Public API** المجانية بدون أي API Key.

## المميزات
- **بث حقيقي مجاني 100%:** سحب مباشر للمباريات والتشكيلات والإحصائيات وجداول الترتيب للدوري المصري (`egy.1`)، أبطال أفريقيا (`caf.champions`)، روشن السعودي (`ksa.1`)، وأبطال أوروبا والدوريات الخمسة الكبرى.
- **عداد ثواني محلي متزامن + تنبيه أهداف لحظي:** تحديث تلقائي كل 10 ثواني مع عداد دائري يتحرك كل ثانية واهتزاز لمسي (`Haptic Feedback`).
- **شريط تنقل زجاجي عائم قابل للسحب (`FloatingLiquidGlassDock`):** يدعم اللمس والسحب الأفقي بعدسة Jelly Lens مرنة.
- **بناء APK تلقائي:** يحتوي المشروع على `.gitlab-ci.yml` و `.github/workflows/android-apk.yml` جاهزين لبناء ملف الـ APK فور الرفع.
