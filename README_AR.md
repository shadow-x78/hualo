<div align="center">

<a href="https://github.com/shadow-x78/hualo">
  <img src="https://raw.githubusercontent.com/shadow-x78/hualo/main/assets/logo/github-banner-1600x400.png" alt="شعار Hualo" width="100%" />
</a>

# Hualo

توافق GMS/FCM لهواتف هواوي بدون خدمات Google للهواتف المحمولة.

[![الإصدار](https://img.shields.io/badge/version-0.9.0-2563eb?style=for-the-badge&logo=semver)](CHANGELOG.md)
[![الرخصة](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=for-the-badge&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=for-the-badge&logo=kotlin)

</div>

---

## اللغة

<a href="README.md">🇬🇧 English</a> · <a href="README_AR.md">🇸🇦 العربية</a>

---

## فهرس المحتويات

- [نظرة عامة](#نظرة-عامة)
- [المقارنة](#المقارنة)
- [حالات الاستخدام](#حالات-الاستخدام)
- [المزايا](#المزايا)
- [التطبيقات المدعومة](#التطبيقات-المدعومة)
- [التثبيت](#التثبيت)
- [الاستخدام](#الاستخدام)
- [المعمارية](#المعمارية)
- [هيكل المشروع](#هيكل-المشروع)
- [الأسئلة الشائعة](#الأسئلة-الشائعة)
- [التوثيق](#التوثيق)
- [المساهمة](#المساهمة)
- [الرخصة](#الرخصة)

---

<a id="نظرة-عامة"></a>
## نظرة عامة

يستبدل Hualo نواة إشعارات Google Mobile Services على هاتف هواوي بتطبيق Android مستقل. يُثبت باسم <code dir="ltr">com.google.android.gms</code>، وينفذ check-in، ويحصل على توكن Firebase Installations، ويسجل توكن FCM عبر <code dir="ltr">register3</code>، ويحافظ على اتصال MCS، ويسلم كل رسالة إلى التطبيق صاحبها.

يعمل بدون root وبدون فتح bootloader وبدون Magisk وبدون انتحال توقيع وبدون تعديل قسم النظام. ذلك ممكن لأن اسم حزمة GMS متاح على جهاز هواوي لا يحتوي خدمات Google حقيقية.

<a id="المقارنة"></a>
## المقارنة

<div dir="rtl" align="right">

| الإمكانية | microG | GMS الأصلي | **Hualo** |
| :--- | :---: | :---: | :---: |
| بدون root أو تعديل نظام | ⚠️ غالباً يحتاج انتحال توقيع | ✅ نظام أصلي | ✅ تطبيق مستخدم |
| اسم حزمة GMS | ⚠️ منتحل | ✅ موقّع من Google | ✅ اسم الحزمة متاح |
| check-in وFIS و`register3` وMCS | ✅ | ✅ | ✅ من الصفر |
| فحص توقيع Google | ❌ | ✅ | ❌ حد تشفيري |
| Play Integrity | ❌ | ✅ | ❌ حد تشفيري |
| التثبيت على هواوي | ⚠️ | ❌ لا يوجد GMS | ✅ تثبيت APK واحد |
| الواجهة | بسيطة | Google | Material 3 Expressive |
| relay للتطبيقات الموقعة | ❌ | غير مطلوب | ✅ اختياري |

</div>

<a id="حالات-الاستخدام"></a>
## حالات الاستخدام

<ul dir="rtl" style="padding-right:1.2em">
<li>إعادة إشعارات FCM إلى هاتف هواوي بلا خدمات Google ولا root.</li>
<li>إبقاء تطبيق بنكي أو مؤسسي على جهاز GMS حقيقي وتمرير إشعاراته إلى هاتف هواوي.</li>
<li>استبدال إعداد microG الذي يحتاج انتحال توقيع بتطبيق مستخدم عادي.</li>
<li>تشخيص تسجيل FCM وتسليم MCS دون حساب Google على الجهاز.</li>
</ul>

<a id="المزايا"></a>
## المزايا

- check-in وتوكن Firebase Installations من الصفر
- عقد binder الخاص بـFirebase Messaging 26: register/delete وmessage handled وretained proxied
- نقل MCS عبر TLS مع `SelectiveAck` و`StreamAck` وإعادة persistent ids
- تسليم C2DM لتطبيقات force-stopped والمقيدة بـDoze
- خدمة core foreground مع منبه أمان كل ساعتين وإعادة محاولة كل 15 دقيقة عند الفشل
- واجهة Material 3 Expressive بثيم داكن وفاتح بهوية Hualo
- relay موقّع مع TLS pinning وHMAC-SHA256 وAES-GCM
- تمرير كل التطبيقات افتراضياً مع وضع «تطبيقات محددة» واستثناءات
- Notification Center يحفظ العنوان والنص والأيقونة واللون والقناة
- بدون root أو تعديل نظام أو ملف Google موقّع

<a id="التطبيقات-المدعومة"></a>
## التطبيقات المدعومة

| التطبيق | الحزمة | الدور |
| :--- | :--- | :--- |
| **Hualo** | `com.hualo.core` | الواجهة الرئيسية: حالة النواة والـrelay والتشخيص وNotification Center |
| **Hualo Core** | `com.google.android.gms` | محرك الإشعارات: check-in وFIS والتسجيل وMCS وتسليم C2DM |
| **Hualo Store** | `com.android.vending` | بديل خفيف للتطبيقات التي تفحص وجود Play Store |
| **Hualo Relay** | `com.hualo.relaysender` | مرسل اختياري من جهاز GMS حقيقي |
| **Hualo Manager** | `com.hualo.manager` | مثبّت ومدير دورة حياة موقّع |

يبقي `Hualo Core` و`Hualo Store` أسماء التوافق، بينما يستخدم `Hualo` و`Hualo Relay` معرّفات Hualo.

<a id="التثبيت"></a>
## التثبيت

المتطلبات: Android 10 أو أحدث، JDK 17، Android SDK platform 37، Gradle wrapper 9.5.0، Kotlin 2.4.21 وAGP 9.3.1.

```bash
./gradlew :cleanroom-core:assembleDebug \
  :store-stub:assembleDebug \
  :control-app:assembleDebug \
  :relay-sender:assembleDebug

adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb install -r store-stub/build/outputs/apk/debug/store-stub-debug.apk
adb install -r control-app/build/outputs/apk/debug/control-app-debug.apk
tools/tune-device.sh
```

ثم افتح **Hualo Core** وعطّل تحسين البطارية واسمح بالتشغيل التلقائي. تحديث Hualo Core يكون عبر <code dir="ltr">adb install -r</code>؛ إلغاء تثبيته يصفّر هوية check-in الصادرة من Google وتوكنات التطبيقات المخزنة.

اختبارات وlint وفحص الاعتماديات:

```bash
./gradlew :cleanroom-fcm:test :core-contracts:test \
  :relay-protocol:test :relay-tls:test
./gradlew :cleanroom-core:lintDebug :control-app:lintDebug \
  :relay-sender:lintDebug :store-stub:lintDebug
python3 tools/audit-dependencies.py
```

<a id="الاستخدام"></a>
## الاستخدام

- **FCM المحلي:** ثبّت التطبيق عادة. Hualo Core يسجل توكنه، وFCM يوقظ التطبيق عند وصول الرسالة حتى لو كان مغلقاً أو force-stopped.
- **relay:** فعّله في Hualo، وانسخ URL والتوكن وبصمة TLS، ثم اقرن Hualo Relay على جهاز GMS ثانٍ. تمرير كل التطبيقات هو الافتراضي، مع وضع «تطبيقات محددة» واستثناءات للإشعارات الحساسة.
- **Notification Center:** يعرض الإشعارات الممررة بالعنوان والنص والأيقونة واللون والقناة الأصلية.
- **تطبيقات فحص التوقيع:** patch لفحص التطبيق المحلي، أو تشغيله على جهاز GMS مع relay، أو GMS Gateway في المتصفح.
- **تطبيقات HMS:** تستقبل من Huawei Push Kit مباشرة، وHualo لا يمرر HMS.
- **Google Maps:** التطبيق الأصلي يحتاج Maps SDK الموقّع من Google وGServices؛ مع Hualo Core تظهر الخريطة فارغة. استخدم `maps.google.com` أو Petal Maps/HERE أو جهاز GMS حقيقي. راجع [التحليل](docs/google-maps-analysis.md).

<a id="المعمارية"></a>
## المعمارية

```text
Firebase
  -> Google MCS
  -> Hualo Core (com.google.android.gms)
  -> C2DM receive
  -> Firebase Messaging
  -> إشعار التطبيق
```

| المكوّن | المسؤولية |
| :--- | :--- |
| `cleanroom-core` | تطبيق GMS وخدمة MCS foreground وتسليم C2DM |
| `cleanroom-fcm` | check-in وFIS و`register3` وMCS وprotobuf وTLS |
| `core-contracts` | أنواع FCM والقدرات وJSON المشتركة |
| `control-app` | Hualo والـrelay وNotification Center والتشخيص |
| `relay-sender`, `relay-protocol`, `relay-tls` | relay الاختياري والغلاف والتشفير المثبت |
| `secure-prefs` | تفضيلات مشفرة بمفتاح Keystore |

<a id="هيكل-المشروع"></a>
## هيكل المشروع

```
hualo/
├── cleanroom-core/     # التطبيق المثبت باسم com.google.android.gms
├── cleanroom-fcm/      # check-in وFIS وregister3 وMCS وTLS
├── core-contracts/     # أنواع FCM والقدرات المشتركة
├── control-app/        # Hualo وNotification Center
├── hualo-manager/      # مثبّت ومدير دورة حياة موقّع
├── relay-sender/       # مرسل اختياري لجهاز GMS
├── relay-protocol/     # غلاف relay والسياسة
├── relay-tls/          # TLS المثبت والتشفير
├── secure-prefs/       # تفضيلات مشفرة بـKeystore
├── gmscore-fcm/        # حالة النواة وبوابة التسجيل
├── store-stub/         # بديل com.android.vending
├── hualo-ui/           # ثيم Material 3 Expressive
├── assets/logo/        # البانرات وعائلة التطبيقات
├── docs/               # الأدلة والأدلة المؤرخة
└── tools/              # سكربتات التثبيت والضبط والفحص
```

<a id="الأسئلة-الشائعة"></a>
## الأسئلة الشائعة

<details>
<summary><b>هل يحتاج Hualo إلى root؟</b></summary>
<br>
لا. يُثبت كتطبيق عادي لأن اسم حزمة GMS متاح على جهاز هواوي بلا GMS.
</details>

<details>
<summary><b>هل تصل إشعارات كل التطبيقات؟</b></summary>
<br>
التطبيقات التي تستخدم FCM ولا تتحقق من توقيع Google تعمل عبر Hualo Core. فحص التوقيع وPlay Integrity حدود تشفيرية؛ تلك التطبيقات تحتاج patch أو جهاز GMS مع relay أو GMS Gateway.
</details>

<details>
<summary><b>لماذا توقفت الإشعارات بعد إعادة تثبيت Hualo Core؟</b></summary>
<br>
هوية check-in تصدر من Google وتُفقد عند إلغاء التثبيت. التوكنات المخزنة تحتاج تجديداً واحداً من التطبيق؛ والتحديثات القادمة يجب أن تستخدم <code>adb install -r</code>.
</details>

<details>
<summary><b>ما هو Hualo Store؟</b></summary>
<br>
بديل وجود حزمة فقط للتطبيقات التي تفحص Play Store. لا يقدم تنزيلاً أو شراءً أو شهادة Google.
</details>

<details>
<summary><b>هل يجب إبقاء التطبيق مفتوحاً للإشعارات؟</b></summary>
<br>
لا. FCM يوقظ التطبيق force-stopped عبر بث C2DM بعد أن يصبح توكنه صالحاً.
</details>

<a id="التوثيق"></a>
## التوثيق

الأدلة محفوظة في [`docs/`](docs/) ومُصدَّرة مع الكود.

| المستند | الوصف |
|----------|-------------|
| [ARCHITECTURE.md](docs/architecture.md) | الطوبولوجيا والمكوّنات وأسطح الفشل |
| [CLEANROOM FCM](docs/cleanroom-fcm.md) | check-in وFIS وregister3 وMCS والتسليم |
| [CLOUD MESSAGING BINDER](docs/cloud-messaging-binder.md) | عقد Messenger والأدلة |
| [NOTIFICATION RELAY](docs/notification-relay.md) | الاقتران وأوضاع التمرير وغلاف TLS |
| [SIGNATURE APPS](docs/signature-apps.md) | سلوك توقيع التطبيقات والمسارات بدون root |
| [COMPATIBILITY MATRIX](docs/compatibility-matrix.md) | التطبيقات والأجهزة والحدود |
| [SECURITY MODEL](docs/security.md) | حدود الثقة والأسرار وقواعد السجل |
| [HUALO MANAGER](docs/hualo-manager.md) | التثبيت والتحديث والترحيل واختصارات relay |
| [UPDATE](docs/update.md) | فحص التحديث الموقّع وقواعد التثبيت |
| [NOTIFICATION RECOVERY](docs/notification-recovery.md) | تشخيص التوكنات القديمة بعد إعادة تثبيت Core |
| [DESIGN PARITY](docs/design-parity-v0.9.0.md) | رموز FigCraft v2 والشاشات والأيقونات وتغطية الحالات |
| [GOOGLE MAPS](docs/google-maps-analysis.md) | لماذا تظهر خريطة Google فارغة وما البديل |

<a id="المساهمة"></a>
## الخصوصية

راجع [PRIVACY.md](PRIVACY.md) لمعالجة البيانات.

## المساهمة

1. اعمل fork وأنشئ فرعاً (`feature/` أو `fix/` أو `docs/` أو `chore/`).
2. أبقِ اختبارات JVM و`assembleDebug` و`lintDebug` ناجحة.
3. أضف سطراً في `CHANGELOG.md` وحدّث الوثائق التي يبطلها التغيير.
4. اكتب الكوميت بصيغة `hualo | <type>: <description>` وافتح Pull Request إلى `main`.

اقرأ [دليل المساهمة](CONTRIBUTING.md) و[قواعد السلوك](CODE_OF_CONDUCT.md). أبلغ عن المشاكل عبر [GitHub Issues](https://github.com/shadow-x78/hualo/issues).

<a id="الرخصة"></a>
## الرخصة

موزع تحت [رخصة GPL-3.0](LICENSE).

---

<div align="center">

بُني بواسطة <a href="https://github.com/shadow-x78">shadow-x78</a> ·
[سجل التغييرات](CHANGELOG.md) ·
[الأمان](SECURITY.md)

<sub>&copy; 2026 Hualo</sub>

</div>
