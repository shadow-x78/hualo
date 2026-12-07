<div align="center">

<a href="https://github.com/shadow-x78/hualo">
  <img src="assets/logo/hualo-banner.png" alt="شعار Hualo" width="100%" />
</a>

# Hualo

توافق GMS/FCM لهواتف هواوي بدون خدمات Google للهواتف المحمولة.

[![النواة](https://img.shields.io/badge/core-0.3.18-2563eb?style=for-the-badge&logo=semver)](CHANGELOG.md)
[![الرخصة](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=for-the-badge&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=for-the-badge&logo=kotlin)
![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750a4?style=for-the-badge)
![بدون روت](https://img.shields.io/badge/root-not%20required-dc2626?style=for-the-badge)

</div>

---

## اللغة

<a href="README.md">🇬🇧 English</a> · <a href="README_AR.md">🇸🇦 العربية</a>


---

**الموقع:** [shadow-x78.github.io/hualo](https://shadow-x78.github.io/hualo/)

---

## فهرس المحتويات

- [نظرة عامة](#نظرة-عامة)
- [لماذا Hualo](#لماذا-hualo)
- [المزايا](#المزايا)
- [التطبيقات](#التطبيقات)
- [كيف يعمل](#كيف-يعمل)
- [المتطلبات](#المتطلبات)
- [البناء](#البناء)
- [التثبيت](#التثبيت)
- [الإشعارات والـrelay](#الإشعارات-والـrelay)
- [التوافق والحدود](#التوافق-والحدود)
- [التحقق](#التحقق)
- [هيكل المشروع](#هيكل-المشروع)
- [التوثيق](#التوثيق)
- [المساهمة](#المساهمة)
- [الأمان](#الأمان)
- [الترخيص](#الترخيص)

---

<a id="نظرة-عامة"></a>
## نظرة عامة

يستبدل Hualo نواة إشعارات Google Mobile Services بتطبيق Android مستقل. يعمل باسم <code dir="ltr">com.google.android.gms</code> على هاتف هواوي لا يوجد فيه GMS حقيقي، وينفذ check-in، ويحصل على توكن Firebase Installations، ويسجل توكن FCM عبر <code dir="ltr">register3</code>، ويحافظ على اتصال MCS، ثم يسلم الرسائل إلى التطبيق الذي طلبها.

لا يحتاج root ولا فتح bootloader ولا Magisk ولا انتحال توقيع ولا تعديل قسم النظام. Hualo تطبيق مستخدم عادي لأن اسم حزمة GMS متاح على أجهزة هواوي الخالية من GMS.

---

<a id="لماذا-hualo"></a>
## لماذا Hualo

| المشكلة | حل Hualo |
| :--- | :--- |
| هواتف هواوي بلا GMS، فلا تصل إشعارات تطبيقات FCM | check-in وFIS و<code dir="ltr">register3</code> وMCS وتسليم C2DM من الصفر |
| microG يحتاج انتحال توقيع أو تعديل نظام | Hualo يُثبت كتطبيق عادي تحت اسم GMS المتاح |
| الإشعارات تتوقف بعد reboot أو Doze | خدمة MCS foreground، ومستقبل boot، ومنبه أمان كل ساعتين وإعادة محاولة كل 15 دقيقة عند الفشل |
| إعادة الاتصال تكرر الرسائل | <code dir="ltr">SelectiveAck</code> و<code dir="ltr">StreamAck</code> وحفظ <code dir="ltr">received_persistent_id</code> |
| تطبيقات تتحقق من توقيع Google لا تعمل محلياً | patch للتطبيق، أو relay من جهاز GMS، أو GMS Gateway في المتصفح |
| واجهات Google الإنجليزية | تطبيقات Hualo تستخدم Material 3 Expressive بثيم داكن وفاتح بهوية Hualo |

---

<a id="المزايا"></a>
## المزايا

- تنفيذ check-in وتوكن Firebase Installations من الصفر
- عقد binder الخاص بـFirebase Messaging 26: register/delete وmessage handled وretained proxied
- نقل MCS عبر TLS مع acknowledgment وإعادة persistent ids
- تسليم C2DM لتطبيقات force-stopped والمقيدة بـDoze
- واجهة Material 3 Expressive لتطبيقات Hualo وNotification Center وRelay وCore
- relay إشعارات موقّع مع TLS pinning وHMAC-SHA256 وAES-GCM
- تمرير كل التطبيقات افتراضياً مع وضع «تطبيقات محددة» واستثناءات
- Notification Center يحفظ العنوان والنص والأيقونة واللون والقناة
- بدون root أو تعديل نظام أو ملف Google موقّع

---

<a id="التطبيقات"></a>
## التطبيقات

| التطبيق | الحزمة | الدور |
| :--- | :--- | :--- |
| **Hualo** | `com.hualo.core` | الواجهة الرئيسية: حالة النواة والـrelay والتشخيص وNotification Center |
| **Hualo Core** | `com.google.android.gms` | محرك الإشعارات: check-in وFIS وتسجيل MCS وتسليم C2DM |
| **Hualo Store** | `com.android.vending` | بديل خفيف للتطبيقات التي تفحص وجود Play Store |
| **Hualo Relay** | `com.hualo.relaysender` | مرسل اختياري من جهاز GMS حقيقي |

يبقي `Hualo Core` و`Hualo Store` أسماء التوافق. أما `Hualo` و`Hualo Relay` فتستخدمان معرّفات Hualo.

---

<a id="كيف-يعمل"></a>
## كيف يعمل

```text
Firebase
  -> Google MCS
  -> Hualo Core (com.google.android.gms)
  -> C2DM receive
  -> Firebase Messaging
  -> إشعار التطبيق
```

التطبيقات التي تتحقق من توقيع Google تُشغَّل على جهاز GMS وتُمرَّر إشعاراتها عبر Hualo Relay إلى Notification Center.

---

<a id="المتطلبات"></a>
## المتطلبات

- هاتف هواوي بدون GMS مع اسم الحزمة `com.google.android.gms` متاح
- Android 10 أو أحدث
- JDK 17
- Android SDK platform 37 لبناء Material 3 1.5 الحالي
- Gradle wrapper 9.5.0 وKotlin 2.4.21 وAGP 9.3.1

---

<a id="البناء"></a>
## البناء

```bash
./gradlew :cleanroom-core:assembleDebug \
  :store-stub:assembleDebug \
  :control-app:assembleDebug \
  :relay-sender:assembleDebug
```

الاختبارات وlint:

```bash
./gradlew :cleanroom-fcm:test :core-contracts:test \
  :relay-protocol:test :relay-tls:test
./gradlew :cleanroom-core:lintDebug :control-app:lintDebug \
  :relay-sender:lintDebug :store-stub:lintDebug
```

فحص الاعتماديات:

```bash
python3 tools/audit-dependencies.py
```

---

<a id="التثبيت"></a>
## التثبيت

```bash
adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb install -r store-stub/build/outputs/apk/debug/store-stub-debug.apk
adb install -r control-app/build/outputs/apk/debug/control-app-debug.apk
tools/tune-device.sh
```

ثم افتح **Hualo Core** وعطّل تحسين البطارية واسمح بالتشغيل التلقائي. تحديث Hualo Core يجب أن يكون عبر <code dir="ltr">adb install -r</code>؛ إلغاء تثبيته يصفّر هوية check-in الصادرة من Google وتوكنات التطبيقات المخزنة.

---

<a id="الإشعارات-والـrelay"></a>
## الإشعارات والـrelay

- التطبيقات التي تستخدم FCM وتعمل محلياً تستقبل عبر Hualo Core. لا تحتاج أن تبقى مفتوحة؛ FCM يوقظ التطبيقات force-stopped عبر بث C2DM.
- التطبيقات التي تتحقق من توقيع Google لا يمكنها تجاوز الفحص محلياً. الخيارات: patch للتطبيق، أو جهاز GMS حقيقي مع relay، أو GMS Gateway.
- الـrelay اختياري، ويبقى مغلقاً حتى تقترن معه نواة GMS ثانية باستخدام URL والتوكن وبصمة TLS الظاهرة في Hualo.
- تمرير كل التطبيقات هو الوضع الافتراضي، مع وضع «تطبيقات محددة» واستثناءات للإشعارات الحساسة.

اقرأ [Notification relay](docs/notification-relay.md) و[GMS Gateway](docs/gms-gateway.md) و[Signature apps](docs/signature-apps.md).

---

<a id="التوافق-والحدود"></a>
## التوافق والحدود

- فحص توقيع Google وPlay Integrity جدار تشفيري؛ لا نواة مستخدم تتجاوزه.
- تطبيقات HMS فقط تستقبل من Huawei Push Kit، وHualo لا يمرر HMS.
- التوكنات المخزنة من تثبيت Hualo Core سابق تحتاج تجديداً واحداً من التطبيق بعد إعادة تثبيت النواة كاملة.
- Hualo Store يقدم وجود الحزمة فقط، ولا يقدم شراءً أو تنزيلاً أو توقيع Google.

المصفوفة الكاملة: [`docs/compatibility-matrix.md`](docs/compatibility-matrix.md).

---

<a id="التحقق"></a>
## التحقق

- 57 اختبار JVM ناجح، 0 فشل، 5 اختبارات live مؤجلة
- كل مهام lint للتطبيقات ناجحة، بلا `UnusedResources` أو `ObsoleteSdkInt` في كودنا
- تم التحقق من تسجيل Firebase 26، والتسليم عبر HTTP v1، والتسليم في Doze، والثبات بعد reboot، وإيقاظ تطبيق force-stopped على هاتف هواوي PPA-LX2
- الأدلة: [`docs/evidence/`](docs/evidence/) و[`docs/device-revenge.md`](docs/device-revenge.md)

---

<a id="هيكل-المشروع"></a>
## هيكل المشروع

| المسار | الغرض |
| :--- | :--- |
| `cleanroom-core` | تطبيق GMS وخدمة MCS foreground |
| `cleanroom-fcm` | check-in وFIS والتسجيل وMCS وprotobuf وTLS |
| `core-contracts` | أنواع FCM والقدرات وJSON المشتركة |
| `control-app` | Hualo والـrelay وNotification Center والتشخيص |
| `relay-sender` | مرسل اختياري لجهاز GMS |
| `relay-protocol`, `relay-tls` | غلاف relay والتثبيت والتشفير |
| `secure-prefs` | تفضيلات مشفرة بمفتاح Keystore |
| `gmscore-fcm` | حالة النواة وبوابة التسجيل |
| `store-stub`, `hualo-ui` | بديل Play Store وثيم Material 3 Expressive |
| `docs/`, `tools/` | أدلة وأدلة جهاز وسكربتات صيانة |

---

<a id="التوثيق"></a>
## التوثيق

- [Clean-room FCM](docs/cleanroom-fcm.md)
- [Cloud Messaging binder](docs/cloud-messaging-binder.md)
- [Notification relay](docs/notification-relay.md)
- [Signature apps](docs/signature-apps.md)
- [Compatibility matrix](docs/compatibility-matrix.md)
- [Architecture](docs/architecture.md)
- [Security model](docs/security.md)

---

<a id="المساهمة"></a>
## المساهمة

اقرأ [CONTRIBUTING.md](CONTRIBUTING.md). فروع العمل تستخدم `feature/` أو `fix/` أو `docs/` أو `chore/`، والكوميتات بصيغة `hualo | <type>: <description>`.

---

<a id="الأمان"></a>
## الأمان

أبلغ عن الثغرات عبر GitHub Security Advisories الخاصة. راجع [SECURITY.md](SECURITY.md) لنموذج الثقة والإصدارات المدعومة وحد التوقيع.

---

<a id="الترخيص"></a>
## الرخصة

Hualo برنامج حر بموجب رخصة GNU General Public License v3.0 أو أحدث. راجع [LICENSE](LICENSE).

كود clean-room في `cleanroom-fcm` و`cleanroom-core` تنفيذ أصلي لـHualo. ثوابت توافق البروتوكول مبنية على تعريف MCS بترخيص BSD من Chromium ومخطط check-in من Android؛ لا يوجد كود microG. هوية TLS للـrelay تستخدم Bouncy Castle (MIT)، وإشعار البروتوكول محفوظ في [NOTICE-cleanroom.txt](NOTICE-cleanroom.txt).

---

<div align="center">

بُني بواسطة <a href="https://github.com/shadow-x78">shadow-x78</a> ·
[التوثيق](docs/) ·
[الأمان](SECURITY.md) ·
[المساهمة](CONTRIBUTING.md)

</div>
