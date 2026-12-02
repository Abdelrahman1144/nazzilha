<div align="center">

<img src="docs/icon.png" width="120" alt="Nazzilha icon">

<img src="docs/banner.png" alt="Nazzilha banner">

# نزّلها · Nazzilha

**Free Android downloader for video, audio and photos. No ads. Arabic first.**
**محمّل مجاني للفيديو والصوت والصور على أندرويد. بدون إعلانات. عربي أولاً.**

![Platform](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)
![Ads](https://img.shields.io/badge/ads-none-7C3AED)
![Engine](https://img.shields.io/badge/engine-yt--dlp-A78BFA)
![License](https://img.shields.io/badge/license-GPL--3.0-7C3AED)
![Release](https://img.shields.io/github/v/release/Abdelrahman1144/nazzilha?color=7C3AED)

[**Download the APK · حمّل التطبيق**](https://github.com/Abdelrahman1144/nazzilha/releases/latest)

</div>

![Overview](docs/overview.png)

## What's new in 1.9 · الجديد في 1.9

- **All YouTube qualities are back.** YouTube now asks most apps for an extra proof before showing the full quality list, and without it returns only 360p — and even that file can refuse to download. The app now asks YouTube in the ways that answer fully without that proof, checks that the answer really carries all the qualities before using it, and keeps a thin answer only when nothing better answers. · **عادت كل جودات يوتيوب.** يطلب يوتيوب الآن من أغلب التطبيقات إثباتاً إضافياً قبل عرض قائمة الجودات الكاملة، وبدونه يعرض 360p فقط — وحتى هذا الملف قد يرفض التنزيل. التطبيق يسأل يوتيوب الآن بالطرق التي تجيب بالكامل دون ذلك الإثبات، ويتأكد أن الجواب يحمل كل الجودات قبل استخدامه، ولا يقبل جواباً ناقصاً إلا إذا لم يجب ما هو أفضل.
- **Downloads heal themselves.** If a download is refused with the saved analysis, the app analyzes the link fresh in another way and tries the download again on its own, once, before ever showing you an error. · **التنزيل يعالج نفسه.** إذا رُفض التنزيل بالتحليل المحفوظ، يحلّل التطبيق الرابط من جديد بطريقة أخرى ويعيد التنزيل من تلقاء نفسه، مرة واحدة، قبل أن يعرض لك أي خطأ.
- **Subtitles for YouTube.** The download sheet now has a Subtitles section when a video has captions: pick the format (SRT, VTT or TXT), pick the caption language from the ones the video offers, tap Download subtitles, and the file lands in Nazzilha/Subtitles at the storage root (or Download/Nazzilha/Subtitles if you skip the All files access grant). TXT is clean readable text with no timings. · **ترجمة يوتيوب.** صارت ورقة التنزيل تعرض قسم "الترجمة" عندما تتوفر ترجمة للفيديو: اختر الصيغة (SRT أو VTT أو TXT)، واختر لغة الترجمة مما يعرضه الفيديو، واضغط "تنزيل الترجمة"، فيصل الملف إلى Nazzilha/Subtitles في جذر الذاكرة (أو Download/Nazzilha/Subtitles إن تخطيت إذن الوصول إلى كل الملفات). وصيغة TXT نص نظيف مقروء بلا توقيتات.
- **A last safety net.** If every on-device way of reading a YouTube link fails, the app quietly asks a public download-helper page in the background (nothing appears on screen) and shows the ready file links it returns. This net depends on that outside page, so it can change or fail; it is only used when nothing else works. · **شبكة أمان أخيرة.** إذا فشلت كل طرق الجهاز في قراءة رابط يوتيوب، يسأل التطبيق بهدوء صفحة مساعدة عامة في الخلفية (لا يظهر شيء على الشاشة) ويعرض روابط الملفات الجاهزة التي ترجعها. هذه الشبكة تعتمد على صفحة خارجية فقد تتغير أو تفشل؛ وتُستخدم فقط عندما لا ينجح أي شيء آخر.
- **Shared links open like pasted ones.** Every YouTube link form now lands on the same page inside the app: youtu.be short links, youtube.com links without www, Shorts, and links shared from other apps all open the same download sheet, and opening a YouTube link from any app can offer Nazzilha. In YouTube Morphe, set Nazzilha as the downloader once: Morphe settings, Downloads, Download mode, External app, then set the External downloader package name to com.abdo.tanzeel. · **الروابط المشاركة تفتح كالمُلصقة.** كل أشكال روابط يوتيوب صارت تصل إلى نفس الصفحة داخل التطبيق: روابط youtu.be القصيرة، وروابط youtube.com بدون www، والمقاطع القصيرة، والروابط المشاركة من التطبيقات الأخرى تفتح نفس ورقة التنزيل، وفتح رابط يوتيوب من أي تطبيق يمكن أن يعرض نزّلها. وفي YouTube Morphe عيّن نزّلها كمحمّل مرة واحدة: إعدادات Morphe، ثم Downloads، ثم Download mode، ثم External app، واضبط اسم حزمة المحمّل الخارجي على com.abdo.tanzeel.
- Everything else is the same as 1.8. · كل شيء آخر كما هو في 1.8.

## What's new in 1.8 · الجديد في 1.8

- **Top tabs show their full names.** The tab row had been squeezing every tab to the width of its icon, which is why names were cut (Searc, YouTi, Facet). Each tab now gets a real width from its own label, the text is 15sp and the icons are larger. If all the tabs fit they share the width evenly; if not, the row scrolls sideways, and no name is ever cut. · **التبويبات العلوية تعرض أسماءها كاملة.** كان الصف يضغط كل تبويب إلى عرض أيقونته، ولهذا كانت الأسماء تُقطع (Searc وYouTi وFacet). الآن يأخذ كل تبويب عرضاً حقيقياً حسب اسمه، والخط 15sp والأيقونات أكبر. إذا اتسعت كل التبويبات تتقاسم العرض بالتساوي، وإلا يتحرك الصف جانبياً، ولا يُقطع أي اسم.
- Everything else is the same as 1.7. · كل شيء آخر كما هو في 1.7.

## What's new in 1.7 · الجديد في 1.7

- **Faster Analyzing for YouTube.** The app now asks YouTube two different ways at the same moment and uses whichever answers first, instead of waiting for one refusal before trying the next, and it remembers the way that worked last time. Before, a refused first try could add many seconds. The time still depends on your connection and on YouTube. · **تحليل أسرع ليوتيوب.** يسأل التطبيق يوتيوب الآن بطريقتين مختلفتين في اللحظة نفسها ويأخذ أسرع جواب، بدل انتظار رفض الأولى قبل تجربة الثانية، ويتذكر الطريقة التي نجحت آخر مرة. كان الرفض الأول يضيف ثواني كثيرة. ويبقى الزمن معتمداً على اتصالك وعلى يوتيوب.
- **No TikTok browse tab.** The TikTok tab is gone from the top row because its feed kept reloading inside the app. TikTok works from a pasted or shared link, and its "How to download" page is still there. · **لا تبويب تيك توك للتصفح.** اختفى تبويب تيك توك من الصف العلوي لأن صفحته كانت تعيد التحميل داخل التطبيق. يعمل تيك توك من رابط تلصقه أو تشاركه، وصفحة "كيف أنزّل" الخاصة به باقية.
- **Tidier "How to download" cards.** Each card now has the site's icon and name on the left and the "How to start" button on the right, so nothing overlaps. · **بطاقات "كيف أنزّل" أرتب.** لكل بطاقة أيقونة الموقع واسمه على اليسار وزر "كيف أبدأ" على اليمين، فلا شيء يتداخل.
- Everything else is the same as 1.6. · كل شيء آخر كما هو في 1.6.

## What's new in 1.6 · الجديد في 1.6

- **المزيد opens safely.** The More list is now a simple list of rows (How to download, Snapchat, X, Reddit, Pinterest, Vimeo, Dailymotion), and a problem opening it or one of its pages shows a short message instead of closing the app. · **المزيد يفتح بأمان.** قائمة المزيد صارت قائمة صفوف بسيطة (كيف أنزّل، سناب شات، X، Reddit، Pinterest، Vimeo، Dailymotion)، وأي مشكلة في فتحها أو فتح إحدى صفحاتها تظهر رسالة قصيرة بدل أن يُغلق التطبيق.
- **TikTok loading.** The in-app browser no longer sends the app's name with each request, which sites such as TikTok and Google treat as an embedded browser, and feeds can start their video without a tap. This is meant to stop the feed from staying on its loading spinner; it depends on TikTok, so if a feed still does not load, paste or share the video link and use the download sheet. · **تحميل تيك توك.** المتصفح داخل التطبيق ما عاد يرسل اسم التطبيق مع كل طلب، وهو ما تعدّه مواقع مثل تيك توك وجوجل متصفحاً مدمجاً، وصارت الصفحات تبدأ الفيديو دون ضغطة. الهدف أن لا تبقى الصفحة على دائرة التحميل؛ والأمر يعتمد على تيك توك، فإن لم تُحمَّل الصفحة الصق رابط الفيديو أو شاركه واستخدم ورقة التنزيل.
- Everything else is the same as 1.5. · كل شيء آخر كما هو في 1.5.

## What's new in 1.5 · الجديد في 1.5

- **Bigger, readable top tabs.** The tab labels are larger (14sp) with larger icons, and every tab shows its full name. If all seven fit on the screen they share the width evenly; on a narrow screen the row scrolls sideways instead of cutting a name. · **تبويبات علوية أكبر وأوضح.** صار خط التبويبات أكبر (14sp) والأيقونات أكبر، وكل تبويب يعرض اسمه كاملاً. إذا اتسعت السبعة على الشاشة تتقاسم العرض بالتساوي، وفي الشاشات الضيقة يتحرك الصف جانبياً بدل أن يُقطع اسم.
- **TikTok no longer reloads on its own.** The app no longer changes TikTok's feed while you watch; the floating Download button now picks the video that is on screen and opens the quality sheet for it. · **تيك توك ما عاد يعيد التحميل وحده.** التطبيق ما عاد يعدّل صفحة تيك توك أثناء المشاهدة، وزر التنزيل العائم يلتقط الفيديو الظاهر على الشاشة ويفتح له ورقة الجودة.
- **YouTube "confirm you are not a bot".** For YouTube links the app now tries up to five ways in order (the fast request, the full request, two different client sets, then the request without saved cookies) and stops at the first that works. If YouTube still refuses on your connection, the message tells you to sign in to your YouTube account in the YouTube tab (menu, Done, save login) and tap Retry. This depends on YouTube and your network, so it can still fail on some connections. · **رسالة "أكّد أنك لست روبوت" من يوتيوب.** مع روابط يوتيوب يجرّب التطبيق الآن حتى خمس طرق بالترتيب (الطلب السريع، ثم الكامل، ثم مجموعتين من العملاء، ثم الطلب بلا كوكيز محفوظة) ويتوقف عند أول طريقة تنجح. وإن رفض يوتيوب على اتصالك فالرسالة تطلب تسجيل الدخول إلى حساب يوتيوب من تبويب يوتيوب (القائمة، تم احفظ الدخول) ثم "إعادة المحاولة". هذا يعتمد على يوتيوب وشبكتك، فقد يفشل على بعض الاتصالات.
- Everything else is the same as 1.4. · كل شيء آخر كما هو في 1.4.

## What's new in 1.4 · الجديد في 1.4

- **TikTok opens in its phone layout.** The browser now uses a phone identity for every site, so TikTok shows the vertical feed you can swipe instead of the desktop layout, the "open app" bar is hidden, and each video carries one download arrow. · **تيك توك يفتح بتصميم الهاتف.** المتصفح صار يعرّف نفسه كهاتف مع كل المواقع، فيظهر تيك توك بالتمرير الرأسي بدل تصميم الكمبيوتر، ويُخفى شريط "افتح التطبيق"، ولكل فيديو سهم تنزيل واحد.
- **The picker opens filled.** The engine starts when the browser opens and the video's formats are read in the background the moment its page loads, so tapping an arrow usually shows the formats at once; the Analyzing line counts the seconds and offers Retry after 20. · **ورقة الجودة تفتح جاهزة.** المحرّك يبدأ عند فتح المتصفح وصيغ الفيديو تُقرأ في الخلفية لحظة تحميل صفحته، فالضغط على السهم يعرض الصيغ فوراً غالباً؛ وسطر "جاري التحليل" يعدّ الثواني ويعرض "إعادة المحاولة" بعد 20.
- **Downloads start sooner.** The download reuses the formats already read, fetches split streams in parallel with several connections per stream, and the engine no longer updates itself the moment you open the app. The running row shows the step (Downloading 1/2, 2/2, Merging), the live speed and the seconds. · **التنزيل يبدأ أسرع.** التنزيل يستخدم الصيغ المقروءة سابقاً، ويجلب المقاطع المتفرّقة بالتوازي مع عدة اتصالات لكل مقطع، وما عاد المحرّك يتحدّث لحظة فتح التطبيق. وسطر التشغيل يعرض الخطوة (تنزيل 1/2، 2/2، دمج) والسرعة الحالية والثواني.
- **Shared links work.** A link shared from another app opens the download sheet directly, and the name-lookup failure that produced "No address associated with hostname" is fixed by resolving the host through Android first and retrying once. Network trouble now shows a plain message with a Retry button. · **الروابط المشاركة تعمل.** الرابط المشارك من تطبيق آخر يفتح ورقة التنزيل مباشرة، وخطأ البحث عن العنوان الذي كان يظهر بـ "No address associated with hostname" أُصلح بحلّ اسم الموقع عبر أندرويد أولاً وإعادة المحاولة مرة واحدة. ومشاكل الشبكة تظهر برسالة واضحة مع زر "إعادة المحاولة".
- **The bottom bar is always there.** Download, Play and Settings stay at the bottom inside the browser too; Play and Settings switch tabs and leave the page open where it was, and the login actions moved into the three-dot menu on the browser's top bar. · **الشريط السفلي موجود دائماً.** تنزيل وتشغيل والإعدادات تبقى في الأسفل حتى داخل المتصفح؛ وتبويبا تشغيل والإعدادات ينقلانك ويتركان الصفحة كما هي، وأوامر الدخول انتقلت إلى قائمة الثلاث نقاط في شريط المتصفح الأعلى.
- **"How to download" pages.** Under المزيد there is now "كيف أنزّل": a card for each site (YouTube, WhatsApp status, TikTok, Pinterest, Snapchat, Instagram, X, Threads, SoundCloud), and each card opens three drawn steps with the app's own icon in the share step, plus a button that opens the site. · **صفحات "كيف أنزّل".** في المزيد صار هناك "كيف أنزّل": بطاقة لكل موقع (يوتيوب، حالة واتساب، تيك توك، بينترست، سناب شات، إنستجرام، X، ثريدز، ساوند كلاود)، وكل بطاقة تفتح ثلاث خطوات مرسومة بأيقونة التطبيق في خطوة المشاركة، مع زر يفتح الموقع.
- **You see the download start.** After Download the sheet closes, the page stays, and a violet "Downloading" bar appears with an Open action; the Play tab carries a badge with the number of active downloads. · **ترى التنزيل يبدأ.** بعد التنزيل تُغلق الورقة وتبقى الصفحة، ويظهر شريط بنفسجي "جاري التنزيل" مع زر "فتح"، وعلى تبويب تشغيل رقم بعدد التنزيلات الجارية.
- **The tab row fits.** The top tabs run edge to edge with even shares and shrink their text instead of ever cutting a name. · **صف التبويبات يتّسع.** التبويبات العلوية بعرض الشاشة وبحصص متساوية، ويصغر خطها بدل أن يُقطع اسم.
- Everything else is the same as 1.3. · كل شيء آخر كما هو في 1.3.

## What's new in 1.3 · الجديد في 1.3

- **The app links no longer break the browser.** TikTok, Instagram, Facebook and other sites used to push their own app link into the built-in browser, which ended on a blank "webpage not available" page. Now the browser turns those into the normal web page instead, so the video still opens. · روابط التطبيقات ما عادت تكسر المتصفح: تيك توك وإنستغرام وفيسبوك كانت تدفع رابط تطبيقها إلى المتصفح المدمج فينتهي بصفحة فارغة، والآن يحوّلها المتصفح إلى صفحة الويب العادية فيفتح الفيديو.
- **A download sheet over the page.** Tapping the arrow opens the quality sheet from the bottom without leaving the video: Music and Video groups, the file size on each row, a "More formats" row for the full list, and one violet Download button. · ورقة تنزيل فوق الصفحة: الضغط على السهم يفتح ورقة الجودة من الأسفل بدون مغادرة الفيديو، مع مجموعتَي صوت وفيديو وحجم كل خيار وسطر "مزيد من الصيغ" وزر تنزيل بنفسجي واحد.
- **It opens at once.** The sheet shows "Analyzing..." and fills the moment the formats are ready, and a link you opened before opens instantly. · تفتح فوراً: تظهر "جاري التحليل..." وتمتلئ لحظة وصول الصيغ، والرابط الذي فتحته سابقاً يفتح مباشرة.
- **Downloads stay on the page.** Downloading no longer sends you back to the home screen or fills the home bar. The home bar is only filled when you paste a link yourself. · التنزيل يبقى في الصفحة: ما عاد التنزيل يرجّعك للرئيسية أو يكتب الرابط في شريطها، والشريط يُملأ فقط عندما تلصق رابطاً بنفسك.
- **Downloads start faster.** The picker's result is reused, so tapping Download no longer runs the extractor a second time, and split streams are fetched in parallel. While it prepares you see the step (Downloading 1/2, Merging) instead of an empty bar, and rows that need a video+audio merge say so before you pick them. · التنزيل يبدأ أسرع: نتيجة ورقة الجودة تُستخدم مباشرة فما عاد المحرّك يعمل مرة ثانية، وتُجلب المقاطع المتفرّقة بالتوازي، وتظهر خطوة التجهيز (تنزيل 1/2، دمج) بدل شريط فارغ، والخيارات التي تحتاج دمج صوت وفيديو مكتوب عليها ذلك قبل الاختيار.
- **Clear the search bar.** A small X next to the paste arrow empties the bar, and only shows while there is something to clear. · مسح شريط البحث: علامة X صغيرة جانب سهم اللصق تمسح الشريط، وتظهر فقط عندما يكون فيه شيء.
- **Tab labels and المزيد icons.** The top tab names are no longer cut in English, and Snapchat, X, Reddit, Pinterest, Vimeo and Dailymotion each have their own mark. · أسماء التبويبات ما عادت تُقطع بالإنجليزية، ولكل من سناب شات وX وريديت وبينترست وفيميو وديلي موشن علامته الخاصة في "المزيد".
- Everything else is the same as 1.2. · كل شيء آخر كما هو في 1.2.

## What came in 1.2 · ما جاء في 1.2

- **Language follows the phone.** Arabic phones get Arabic and right-to-left, any other language gets English. You can still pick Arabic or English in Settings. · اللغة تتبع الهاتف: الهواتف العربية تحصل على العربية واتجاه اليمين لليسار، وأي لغة أخرى تحصل على الإنجليزية. ويمكنك اختيار العربية أو الإنجليزية من الإعدادات.
- **Theme follows the system.** Dark or light switches on its own, even while the app is open. You can still choose System, Light or Dark in Settings. · المظهر يتبع النظام: الغامق أو الفاتح يتبدّل تلقائياً حتى والتطبيق مفتوح. ويمكنك اختيار النظام أو فاتح أو غامق من الإعدادات.
- Everything else is the same as 1.1. · كل شيء آخر كما هو في 1.1.

## What came in 1.1 · ما جاء في 1.1

- **Browse and download from inside the app.** Top tabs with an icon and name: Search, YouTube, Music, TikTok, Facebook, Instagram, More. Each opens the site in the built-in browser with a download arrow on every video, plus a floating arrow on any page. · تصفّح ونزّل من داخل التطبيق: تبويبات علوية بأيقونة واسم، وسهم تنزيل على كل فيديو.
- **Pick format and quality** after tapping an arrow: video qualities or MP3. The app remembers your last choice. · اختر الصيغة والجودة بعد الضغط على السهم، ويتذكّر التطبيق اختيارك الأخير.
- **New home page:** a big centered bar. Type to search YouTube or paste a link. · صفحة رئيسية جديدة بشريط كبير بالمنتصف: اكتب للبحث في يوتيوب أو الصق رابطاً.
- **Violet look** in light and dark, new icon, themed dialogs and menus. · مظهر بنفسجي فاتح وغامق، أيقونة جديدة، ونوافذ وقوائم بنفس الألوان.
- **Arabic and English** interface. · واجهة بالعربية والإنجليزية.
- **One folder:** `Nazzilha` at the storage root with `Video`, `Audio`, `Images` and `Subtitles` inside, once you allow All files access; without that grant files stay in `Download/Nazzilha`. · مجلد واحد `Nazzilha` في جذر الذاكرة وبداخله `Video` و`Audio` و`Images` و`Subtitles` بعد السماح بالوصول إلى كل الملفات، وبدون الإذن تبقى الملفات في `Download/Nazzilha`.
- **In-progress downloads** show at the top of the Play tab. · التنزيلات الجارية تظهر أعلى تبويب تشغيل.

## Features · المميزات

| | English | العربية |
|---|---|---|
| 🔗 | Paste or share a link, see title and thumbnail | الصق أو شارك الرابط وشاهد العنوان والصورة المصغّرة |
| 🔎 | Type in the home bar to search YouTube | اكتب في الشريط الرئيسي للبحث في يوتيوب |
| 🌐 | Built-in browser with an arrow on each video and a floating arrow. Sign in once, then download what your account can open | متصفح مدمج بسهم على كل فيديو وسهم عائم. سجّل دخولك مرة واحدة ثم نزّل ما يمكن لحسابك فتحه |
| 🎞️ | A download sheet over the page: Music (Fast or Classic MP3) or Video, with file sizes, more formats, and your last choice preselected | ورقة تنزيل فوق الصفحة: صوت (سريع أو MP3 كلاسيك) أو فيديو، مع أحجام الملفات ومزيد من الصيغ واختيارك الأخير محفوظ |
| 🖼️ | Download photos. For multi-photo posts choose this one or all | تنزيل الصور. في المنشورات متعددة الصور اختر هذه الصورة أو الكل |
| ▶️ | Play tab with a built-in player, share and delete, and downloads in progress | تبويب تشغيل بمشغّل مدمج ومشاركة وحذف والتنزيلات الجارية |
| ⚙️ | Settings: language (follows the phone by default), theme (follows the system by default), parallel downloads, speed limit, mobile-data toggle, notifications | الإعدادات: اللغة (تتبع الهاتف افتراضياً)، المظهر (يتبع النظام افتراضياً)، التنزيلات المتزامنة، حد السرعة، بيانات الجوال، الإشعارات |
| 🌗 | Violet theme, light and dark | مظهر بنفسجي، فاتح وغامق |
| 🔋 | Light on battery: 1 to 3 downloads at a time, no wake lock | خفيف على البطارية: من 1 إلى 3 تنزيلات معاً بدون قفل تشغيل |
| 🔄 | The download engine updates itself in the background when it is out of date | يتحدّث محرّك التنزيل في الخلفية عندما يصبح قديماً |

Files are saved under `Nazzilha/Video`, `Nazzilha/Audio`, `Nazzilha/Images` and `Nazzilha/Subtitles` at the storage root once you grant All files access (the app asks once, with a clear explanation, and moves your existing files over). If you skip the grant, files stay under `Download/Nazzilha/...`. · تُحفظ الملفات في `Nazzilha/Video` و`Nazzilha/Audio` و`Nazzilha/Images` و`Nazzilha/Subtitles` في جذر الذاكرة بعد منح إذن الوصول إلى كل الملفات (يسأل التطبيق مرة واحدة بشرح واضح وينقل ملفاتك الحالية)، وإن تخطيت الإذن تبقى في `Download/Nazzilha/...`.

## Screenshots · لقطات

> These are **design previews** of the screens, not device screenshots.
> هذه **معاينات تصميم** للشاشات وليست لقطات من الجهاز.

| Home (dark) | Home (light) | YouTube tab |
|---|---|---|
| <img src="docs/screenshots/01-home-dark.png" width="250"> | <img src="docs/screenshots/02-home-light.png" width="250"> | <img src="docs/screenshots/03-youtube-tab.png" width="250"> |

| Play tab | Format and quality | Settings |
|---|---|---|
| <img src="docs/screenshots/04-play-tab.png" width="250"> | <img src="docs/screenshots/05-quality-picker.png" width="250"> | <img src="docs/screenshots/06-settings-dark.png" width="250"> |

| How to download · كيف أنزّل | Steps for one site |
|---|---|
| <img src="docs/screenshots/07-sites.png" width="250"> | <img src="docs/screenshots/08-howto.png" width="250"> |

## Install · التثبيت

> Versions 1.1 and later are signed with a new key. If you have 1.0 installed, **uninstall it first**, then install the latest version (currently 1.16). Any version from 1.1 on installs straight over it. · الإصدارات 1.1 وما بعده موقّعة بمفتاح جديد. إذا كان 1.0 مثبتاً **فأزله أولاً** ثم ثبّت أحدث إصدار (حالياً 1.16). وأي إصدار من 1.1 وما بعده يُثبَّت فوقه مباشرة.

1. Download `Nazzilha.apk` from the [latest release](https://github.com/Abdelrahman1144/nazzilha/releases/latest).
2. Open it on the phone and allow "install from this source" when asked.
3. Open the app, search or paste a link, choose quality, download.

1. حمّل ملف `Nazzilha.apk` من [أحدث إصدار](https://github.com/Abdelrahman1144/nazzilha/releases/latest).
2. افتحه على الهاتف واسمح بالتثبيت من هذا المصدر.
3. افتح التطبيق، ابحث أو الصق الرابط، اختر الجودة ثم نزّل.

## Honest limits · حدود صريحة

- Use it for **your own content or content you have permission to download**. · استخدمه لمحتواك أو لما لديك إذن بتنزيله.
- Sites change often and can block downloaders. The engine updates itself in the background when it is out of date, but a site can still break for a while. · المواقع تتغير وقد تحجب المحمّلات، والمحرك يتحدّث في الخلفية عندما يصبح قديماً، لكن قد يتعطل موقع لفترة.
- Google and YouTube sign-in inside the in-app browser is likely to be refused by Google. Public YouTube links work without sign-in. The per-video arrows are added by a script that reads each site's page layout, so on some pages or after a site redesign an arrow may be missing; the floating arrow always works. · قد ترفض جوجل تسجيل الدخول داخل المتصفح المدمج، وروابط يوتيوب العامة تعمل بدون دخول. أسهم الفيديوهات تُضاف بسكربت يقرأ تصميم الصفحة، فقد يغيب سهم في بعض الصفحات أو بعد تغيير الموقع، والسهم العائم يعمل دائماً.
- Facebook photos: only the main picture, at reduced size. · صور فيسبوك: الصورة الرئيسية فقط وبحجم مخفّض.
- Instagram photos and carousels need a sign-in and are best effort. · صور إنستجرام والألبومات تحتاج تسجيل دخول وتعمل بأفضل جهد.
- Snapchat: public Spotlight videos only. Private snaps and stories are not supported. · سناب شات: فيديوهات Spotlight العامة فقط.
- Login cookies stay on the phone and can be cleared from Settings. · ملفات الدخول تبقى على الهاتف ويمكن مسحها من الإعدادات.

## Build from source · البناء من المصدر

Needs JDK 17 and the Android SDK.

```bash
gradle :app:assembleRelease
```

Without your own `tanzeel.keystore` next to the project, the build is signed with the debug key. Releases 1.1 and later were signed with its own key, which is not in this repository. To sign with your own key, create `tanzeel.keystore` (alias `tanzeel`) and set the `KS_PASS` environment variable.

Package id: `com.abdo.tanzeel`.

## Credits and licenses · الشكر والتراخيص

- [yt-dlp](https://github.com/yt-dlp/yt-dlp) (Unlicense), the download engine.
- [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) (GPL-3.0), the Android wrapper and ffmpeg bundle, based on [yausername/youtubedl-android](https://github.com/yausername/youtubedl-android).
- Reem Kufi font (SIL OFL) for the name and icon.

Nazzilha is released under **GPL-3.0**, see [LICENSE](LICENSE).

---

<div align="center">Made by <a href="https://github.com/Abdelrahman1144">Abdelrahman</a></div>
