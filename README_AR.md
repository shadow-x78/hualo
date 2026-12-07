<div align="center">

<a href="https://github.com/shadow-x78/hualo">
  <img src="https://raw.githubusercontent.com/shadow-x78/hualo/main/assets/logo/hualo-banner.png" alt="شعار Hualo" width="100%" />
</a>

# Hualo

توافق GMS/FCM لهواتف هواوي بدون خدمات Google للهواتف المحمولة.

[![النواة](https://img.shields.io/badge/core-0.3.18-2563eb?style=for-the-badge&logo=semver)](CHANGELOG.md)
[![الرخصة](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=for-the-badge&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=for-the-badge&logo=kotlin)
![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750a4?style=for-the-badge)

</div>

---

## اللغة

<a href="README.md">🇬🇧 English</a> · <a href="README_AR.md">🇸🇦 العربية</a>

**الموقع:** [shadow-x78.github.io/hualo](https://shadow-x78.github.io/hualo/) · **الإصدارات:** [github.com/shadow-x78/hualo/releases](https://github.com/shadow-x78/hualo/releases)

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

| المسار | الغرض |
| :--- | :--- |
| `cleanroom-core/` | التطبيق المثبت باسم `com.google.android.gms` |
| `cleanroom-fcm/` | البروتوكول والنقل مع الاختبارات |
| `core-contracts/` | أنواع Kotlin المشتركة |
| `control-app/` | Hualo والـrelay وNotification Center |
| `relay-sender/` | مرسل relay لجهاز GMS |
| `relay-protocol/`, `relay-tls/` | غلاف relay وTLS المثبت |
| `secure-prefs/` | تفضيلات مشفرة |
| `gmscore-fcm/` | حالة النواة وبوابة التسجيل |
| `store-stub/`, `hualo-ui/` | بديل Play Store وثيم Material 3 |
| `docs/`, `tools/` | أدلة وأدلة جهاز وسكربتات صيانة |

<a id="الأسئلة-الشائعة"></a>
## الأسئلة الشائعة

**هل يحتاج Hualo إلى root؟** لا. يُثبت كتطبيق عادي لأن اسم حزمة GMS متاح على جهاز هواوي بلا GMS.

**هل تصل إشعارات كل التطبيقات؟** التطبيقات التي تستخدم FCM ولا تتحقق من توقيع Google تعمل عبر Hualo Core. فحص التوقيع وPlay Integrity حدود تشفيرية؛ تلك التطبيقات تحتاج patch أو جهاز GMS مع relay أو GMS Gateway.

**لماذا توقفت الإشعارات بعد إعادة تثبيت Hualo Core؟** هوية check-in تصدر من Google وتُفقد عند إلغاء التثبيت. التوكنات المخزنة تحتاج تجديداً واحداً من التطبيق؛ والتحديثات القادمة يجب أن تستخدم <code dir="ltr">adb install -r</code>.

**ما هو Hualo Store؟** بديل وجود حزمة فقط للتطبيقات التي تفحص Play Store. لا يقدم تنزيلاً أو شراءً أو شهادة Google.

**هل يجب إبقاء التطبيق مفتوحاً للإشعارات؟** لا. FCM يوقظ التطبيق force-stopped عبر بث C2DM بعد أن يصبح توكنه صالحاً.

<a id="التوثيق"></a>
## التوثيق

- [Clean-room FCM](docs/cleanroom-fcm.md)
- [Cloud Messaging binder](docs/cloud-messaging-binder.md)
- [Notification relay](docs/notification-relay.md)
- [Signature apps](docs/signature-apps.md)
- [Compatibility matrix](docs/compatibility-matrix.md)
- [Architecture](docs/architecture.md)
- [Security model](docs/security.md)

<a id="المساهمة"></a>
## المساهمة

اقرأ [CONTRIBUTING.md](CONTRIBUTING.md). فروع العمل تستخدم `feature/` أو `fix/` أو `docs/` أو `chore/`، والكوميتات بصيغة `hualo | <type>: <description>`.

<a id="الرخصة"></a>
## الرخصة

Hualo برنامج حر بموجب رخصة GNU General Public License v3.0 أو أحدث. راجع [LICENSE](LICENSE).

كود clean-room في `cleanroom-fcm` و`cleanroom-core` تنفيذ أصلي لـHualo. ثوابت توافق البروتوكول مبنية على تعريف MCS بترخيص BSD من Chromium ومخطط check-in من Android؛ لا يوجد كود microG. هوية TLS للـrelay تستخدم Bouncy Castle (MIT)، وإشعار البروتوكول محفوظ في [NOTICE-cleanroom.txt](NOTICE-cleanroom.txt).

---

<div align="center">

بُني بواسطة <a href="https://github.com/shadow-x78">shadow-x78</a> ·
[التوثيق](docs/) ·
[الإصدارات](https://github.com/shadow-x78/hualo/releases) ·
[المساهمة](CONTRIBUTING.md)

<sub>&copy; 2026 Hualo (shadow-x78)</sub>

</div>
