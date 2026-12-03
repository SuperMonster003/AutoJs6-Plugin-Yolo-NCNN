يوفر AutoJs6 YOLO NCNN كشف الكائنات دون اتصال لسكربتات AutoJs6: مرر صورة لتحصل على تسمية كل كائن فيها ودرجة الثقة وموضعه. يتم الكشف بواسطة NCNN في عملية منفصلة دون اتصال بالشبكة, ولا تتضمن الإضافة أي نموذج, لذلك يجب تجهيز نموذج كشف YOLO11.

### البدء

1. تأكد من تفعيل هذه الإضافة في مركز الإضافات في AutoJs6.
2. جهز مجلد نموذج يحتوي على الملفات الثلاثة `model.json` و`model.ncnn.param` و`model.ncnn.bin`, وطريقة تجهيزها في الأسئلة الشائعة أدناه.
3. في السكربت, افتح النموذج باستخدام `yolo.load` ثم اكشف الكائنات في صورة باستخدام `detect`, وانظر الأمثلة أدناه.

### الاستخدام في السكربتات

فتح النموذج وكشف الكائنات في صورة ثم إغلاق الكاشف بعد الانتهاء, وتكون قيمة `component` دائما اسم مكون هذه الإضافة:

```js
let detector = yolo.load("./models/yolo11n", {
    component: "io.github.supermonster003.autojs6.plugin.yolo.ncnn/.provider.YoloProviderService",
});
let image = images.read("./bus.jpg");
try {
    detector.detect(image, { confidence: 0.25 }).forEach((d) => {
        console.log(d.label, d.confidence, d.bounds);
    });
} finally {
    image.recycle();
    detector.close();
}
```

للكشف مرة واحدة يمكن أيضا استدعاء أداة الإضافة `yolo_detect` دون إدارة كاشف:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- تحتوي كل نتيجة كشف على `label` و`classId` و`confidence` و`bounds` (إحداثيات البكسل في صورة الإدخال).
- يعالج الكاشف الواحد طلب `detect` واحدا في كل مرة, واستدع `close()` لتحريره عند عدم الحاجة إليه, ويغلق تلقائيا أيضا عند انتهاء السكربت.
- لا يدعم إلا الاستدلال على CPU ونماذج كشف الكائنات YOLO11 (detect), ولا يدعم التجزئة وتقدير الوضعية والتصنيف وغيرها من المهام.

### المتطلبات

- Android 7.0 أو أحدث, وAutoJs6 6.8.0 أو أحدث.
- يجب أن تكون هذه الإضافة وAutoJs6 موقعتين بالتوقيع نفسه, وجميع الإصدارات الرسمية تستوفي ذلك.

### الأسئلة الشائعة

**طريقة تجهيز ملفات النموذج**

صدر نموذج كشف YOLO11 بصيغة NCNN باستخدام Ultralytics (`yolo export format=ncnn imgsz=640`), ثم أنشئ `model.json` من نتيجة التصدير بالأداة المتوفرة في صفحة المشروع, وانظر [دليل تحويل النماذج](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). يحتفظ النموذج بترخيص مصدره وشروط استخدامه.

**أسباب ظهور `YOLO_MODEL_REJECTED`**

لا يطابق `model.json` ملفات النموذج (مثل اختلاف طول الملف أو SHA-256 أو شكل المخرجات), أو أن النموذج ليس نموذج كشف YOLO11. صدر النموذج من جديد ثم أعد إنشاء `model.json` بالأداة.

**أسباب ظهور `YOLO_PROVIDER_UNAVAILABLE`**

هذه الإضافة غير مفعلة, أو قيمة `component` خاطئة, أو أن AutoJs6 وهذه الإضافة موقعان بتوقيعين مختلفين (مثل AutoJs6 مبني ذاتيا مع الإضافة الرسمية). فعل هذه الإضافة في مركز الإضافات واستخدم إصدارات بالتوقيع نفسه.

تجد جميع الخيارات ورموز الأخطاء في فصل [Object Detection (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) في وثائق AutoJs6, ومتطلبات النموذج في [صفحة المشروع](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN).
