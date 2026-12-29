# ⚽ FootBook – تطبيق حجز ملاعب كرة القدم

تطبيق Android لحجز ملاعب كرة القدم. يبحث المستخدم عن ملعب ويرسل طلب حجز، ويقبله صاحب الملعب أو يرفضه، ويراقب المسؤول المنصة كلها.

*Application Android de réservation de terrains de football.*

## 🛠️ الوظائف

### 👤 المستخدم (User)
- إنشاء حساب، وتسجيل الدخول، واستعادة كلمة المرور.
- تصفح الملاعب والبحث بالاسم أو الموقع، والتصفية حسب عدد اللاعبين (5 أو 7 أو 11).
- عرض تفاصيل الملعب: الصورة والسعر والوصف وساعات العمل، وفتح موقعه في خرائط Google.
- إرسال طلب حجز من ساعة إلى 3 ساعات، خلال 30 يومًا القادمة.
- متابعة الحجوزات وإلغاؤها قبل بدايتها، ومعرفة سبب الرفض.
- تقييم الملعب بالنجوم مع تعليق بعد انتهاء الحجز.

### 🏟️ صاحب الملعب (Owner)
- إضافة ملاعبه وتعديلها وحذفها، وتحديد السعر وساعات العمل واختيار الموقع على الخريطة.
- قبول طلبات الحجز أو رفضها مع ذكر السبب. عند قبول طلب، تُرفض الطلبات المتداخلة معه تلقائيًا.
- إلغاء حجز مقبول قبل بدايته، مع ذكر السبب للزبون.
- إحصائيات: مداخيل الشهر والمداخيل الكلية والحجوزات القادمة.

### 🔐 المسؤول (Admin)
- قبول الملاعب الجديدة أو رفضها قبل ظهورها للمستخدمين.
- حظر المستخدمين وأصحاب الملاعب أو رفع الحظر عنهم.
- مراقبة كل الحجوزات، مع البحث والتصفية.
- حذف التقييمات المسيئة.

### 🔔 مشترك
- إشعارات داخل التطبيق حسب نوع الحساب.
- الاتصال الهاتفي بين الزبون وصاحب الملعب بعد قبول الحجز فقط.
- ملف شخصي: تعديل الاسم والهاتف، وتغيير كلمة المرور برابط عبر البريد.

## ⚙️ التقنيات

| الجزء | التقنية |
|---|---|
| اللغة | Kotlin |
| الواجهات | XML + Material |
| البنية | MVVM (ViewModel + LiveData + Repository) |
| الحسابات | Firebase Authentication |
| قاعدة البيانات | Cloud Firestore |
| الصور | Glide (روابط إنترنت) |
| الخريطة | osmdroid + OpenStreetMap |
| الاختبارات | JUnit |

## 📁 بنية الكود

```
app/src/main/java/dz/ubma/sportsbooking/
├── *Activity.kt, *Adapter.kt   الشاشات والقوائم
├── data/model/                 البيانات وقواعد الحجز
├── data/repository/            الاتصال بـ Firebase
└── ui/                         ViewModels
firestore.rules                 قواعد الأمان
```

## 🗄️ قاعدة البيانات (Firestore)

| المجموعة | الحقول |
|---|---|
| `users` | `uid`, `fullName`, `email`, `phone`, `role`, `status`, `createdAt` |
| `fields` | `name`, `location`, `price`, `description`, `imageUrl`, `capacity`, `openHour`, `closeHour`, `latitude`, `longitude`, `ownerId`, `status`, `ownerBlocked`, `statusChangedAt`, `ratingSum`, `ratingCount`, `lastReviewId` |
| `bookings` | `fieldId`, `fieldName`, `fieldLocation`, `fieldImageUrl`, `userId`, `ownerId`, `customerName`, `customerEmail`, `bookingDate`, `startTime`, `endTime`, `startHour`, `durationHours`, `totalPrice`, `status`, `rejectionReason`, `cancellationReason`, `reviewed`, `createdAt`, `updatedAt` |
| `bookings/{id}/contacts` | `phone` |
| `reviews` | `fieldId`, `fieldName`, `ownerId`, `customerName`, `rating`, `comment`, `createdAt` |
| `bookingSlots` | `bookingId`, `fieldId`, `bookingDate`, `hour` |

- `role`: ‏`user` أو `owner` أو `admin`
- حالة الحجز: `PENDING` ثم `CONFIRMED` أو `REJECTED` أو `CANCELLED`
- حالة الملعب: `pending` أو `active` أو `rejected`

### منع الحجز المزدوج

كل ساعة محجوزة هي وثيقة في `bookingSlots` معرّفها `{fieldId}_{date}_{hour}`. عند قبول طلب، يُغيَّر الحجز وتُنشأ وثائق ساعاته في عملية واحدة (Transaction). وبما أن القواعد تمنع تعديل وثيقة موجودة، لا يمكن حجز الساعة نفسها مرتين.

## 🔒 الأمان

الصلاحيات مطبقة في `firestore.rules` على الخادم، وليس في التطبيق فقط:
- لا يمكن لأحد أن يسجّل نفسه كمسؤول أو يغيّر نوع حسابه.
- يعدّل صاحب الملعب ملاعبه فقط، ولا يستطيع الموافقة عليها بنفسه.
- يقرأ الحجز صاحبه وصاحب الملعب والمسؤول فقط.
- السعر والساعات تُراجَع على الخادم عند إرسال الطلب.
- المستخدم المحظور لا يستطيع القراءة أو الكتابة، باستثناء ملفه الشخصي.

## 🚀 تشغيل المشروع

1. افتح المشروع في Android Studio وانتظر انتهاء Gradle Sync.
2. لاستعمال مشروع Firebase خاص بك: أنشئ تطبيق Android بالاسم `dz.ubma.sportsbooking`، وضع ملف `google-services.json` في مجلد `app/`، ثم فعّل Authentication (Email/Password) وCloud Firestore.
3. انشر محتوى `firestore.rules` في Firestore Database ثم Rules.
4. شغّل التطبيق على هاتف أو محاكي بنظام Android 8.0 أو أحدث.

**إنشاء مسؤول:** سجّل حسابًا عاديًا، ثم غيّر قيمة `role` إلى `admin` في وثيقته داخل مجموعة `users`.

### أوامر مفيدة (Windows)

```powershell
.\gradlew.bat assembleDebug        # بناء التطبيق
.\gradlew.bat testDebugUnitTest    # تشغيل الاختبارات
```

## 🌟 تطويرات مستقبلية

- إشعارات تصل إلى الهاتف والتطبيق مغلق.
- رفع الصور من الهاتف.
- الدفع الإلكتروني.
- عرض الملاعب على الخريطة.

## 📄 الرخصة

انظر ملف [LICENSE](LICENSE).
