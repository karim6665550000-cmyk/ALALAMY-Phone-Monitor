# العالمي — مراقب حالة الهاتف (ALALAMY Phone Monitor)

تطبيق Android بسيط بواجهة عربية، يعرض حالة هاتفك الحالية في شاشة واحدة.

## المميزات

| البطاقة | ما تعرضه |
|---|---|
| البطارية | نسبة الشحن، وحالة الشحن، وصحة البطارية |
| حرارة البطارية | قراءة حساس البطارية بالدرجة المئوية |
| الذاكرة العشوائية | المستخدم من الإجمالي، وتنبيه عند انخفاض المتاح |
| مساحة التخزين | المستخدم والمتاح والإجمالي ونسبة الاستخدام |
| الاتصال بالإنترنت | Wi-Fi أو بيانات الهاتف أو Ethernet |
| معلومات الجهاز | الشركة والطراز وإصدار Android |

تتحدث البيانات عند فتح التطبيق، وعند الرجوع إليه، أو بالضغط على **تحديث البيانات**.

## الخصوصية

- الصلاحية الوحيدة المطلوبة هي `ACCESS_NETWORK_STATE` لمعرفة نوع الاتصال.
- التطبيق لا يطلب صلاحية `INTERNET`، ولا يرسل أي بيانات خارج الهاتف.
- الكود لا يحفظ القراءات.

## المتطلبات

- للتشغيل: Android 6.0 (API 23) أو أحدث.
- للبناء: JDK 17، وGradle 8.9، وAndroid SDK 35.

## البناء

المشروع لا يحتوي على Gradle Wrapper، لذلك استخدم Gradle المثبت على جهازك:

```bash
git clone https://github.com/karim6665550000-cmyk/ALALAMY-Phone-Monitor.git
cd ALALAMY-Phone-Monitor
gradle assembleDebug
```

ستجد الملف في `app/build/outputs/apk/debug/app-debug.apk`.

يمكنك أيضًا فتح المجلد في Android Studio وتشغيله مباشرة.

## البناء عبر GitHub Actions

يعمل البناء تلقائيًا مع كل رفع على فرع `main`، ويمكن تشغيله يدويًا من تبويب **Actions**. بعد انتهائه، نزّل ملف APK من قسم **Artifacts**:

- `ALALAMY-Phone-Monitor-debug`: نسخة التجربة.
- `ALALAMY-Phone-Monitor-release-unsigned`: نسخة غير موقّعة، ولا يمكن تثبيتها قبل توقيعها.
- `ALALAMY-Phone-Monitor-release-signed`: نسخة موقّعة، وتظهر فقط عند ضبط أسرار التوقيع.

### أسرار التوقيع

أضفها من **Settings ← Secrets and variables ← Actions**:

| الاسم | القيمة |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | ملف المفتاح محوّلًا إلى Base64 |
| `SIGNING_STORE_PASSWORD` | كلمة مرور ملف المفتاح |
| `SIGNING_KEY_ALIAS` | اسم المفتاح |
| `SIGNING_KEY_PASSWORD` | كلمة مرور المفتاح |

> لا ترفع ملف المفتاح أو كلمات المرور إلى المستودع.

## هيكل المشروع

```
app/
├── build.gradle
└── src/main/
    ├── AndroidManifest.xml
    └── java/com/alalamy/phonemonitor/MainActivity.java
.github/workflows/android.yml
```

## الإصدار

1.1.0
