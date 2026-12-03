/*
 * Copyright (C) 2026 xboyrex <https://github.com/xboyrex/rex-ig-lite>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.utils;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import app.morphe.extension.rex.sharedPreference.SharedPref;
import app.morphe.extension.shared.Utils;

public final class IgStr {

    public static final String KEY_APP_UI_LANGUAGE = "rex_app_ui_language";
    private static final ConcurrentHashMap<String, Integer> idCache = new ConcurrentHashMap<>();
    private static volatile Context baseContext;
    private static volatile Context localizedContext;
    private static volatile String cachedLangKey;

    private IgStr() {
    }

    public static String getAppUiLanguageName() {
        try {
            String pref = SharedPref.getStringPref(KEY_APP_UI_LANGUAGE, "English");
            if (pref != null && !pref.trim().isEmpty()) {
                return pref.trim();
            }
        } catch (Throwable ignored) {
        }
        return "English";
    }

    public static void setAppUiLanguageName(String languageName) {
        String safe = (languageName == null || languageName.trim().isEmpty()) ? "English" : languageName.trim();
        SharedPref.setStringPref(KEY_APP_UI_LANGUAGE, safe);
        refreshLocale();
    }

    public static Locale resolveSelectedLocale() {
        return localeForLanguageName(getAppUiLanguageName());
    }

    public static Locale localeForLanguageName(String languageName) {
        if (languageName == null) return Locale.ENGLISH;
        String lower = languageName.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("portuguese")) return new Locale("pt", "BR");
        if (lower.startsWith("hindi")) return new Locale("hi", "IN");
        if (lower.startsWith("arabic")) return new Locale("ar", "SA");
        if (lower.startsWith("turkish")) return new Locale("tr", "TR");
        if (lower.startsWith("indonesian")) return new Locale("id", "ID");
        if (lower.startsWith("russian")) return new Locale("ru", "RU");
        if (lower.startsWith("spanish")) return new Locale("es", "ES");
        if (lower.startsWith("french")) return new Locale("fr", "FR");
        if (lower.startsWith("german")) return new Locale("de", "DE");
        if (lower.startsWith("japanese")) return new Locale("ja", "JP");
        if (lower.startsWith("korean")) return new Locale("ko", "KR");
        return Locale.ENGLISH;
    }

    public static synchronized void refreshLocale() {
        localizedContext = null;
        cachedLangKey = null;
        try {
            Locale target = resolveSelectedLocale();
            Locale.setDefault(target);
            Context base = baseContext();
            if (base != null) {
                applyLocaleToContext(base);
            }
        } catch (Throwable ignored) {
        }
    }

    public static Context applyLocaleToContext(Context ctx) {
        if (ctx == null) return null;
        try {
            Locale target = resolveSelectedLocale();
            Locale.setDefault(target);
            Resources res = ctx.getResources();
            if (res != null) {
                Configuration cfg = new Configuration(res.getConfiguration());
                cfg.setLocale(target);
                cfg.setLocales(new LocaleList(target));
                // Keep LTR layout direction for Settings cards unless explicitly requested
                cfg.setLayoutDirection(Locale.ENGLISH);
                res.updateConfiguration(cfg, res.getDisplayMetrics());
                return ctx.createConfigurationContext(cfg);
            }
        } catch (Throwable ignored) {
        }
        return ctx;
    }


    /**
     * Localizes hard-coded InstaRex settings labels. The legacy settings screen builds
     * its cards from Java strings rather than Android string resources, so IgStr.str()
     * cannot resolve them. Keep the original text for every language except Arabic.
     */
    public static String translateUiText(String text) {
        if (text == null || text.isEmpty()) return text;
        String lang = getAppUiLanguageName();
        if (lang == null || !lang.toLowerCase(Locale.ROOT).startsWith("arabic")) return text;
        switch (text) {
            case "InstaRex Settings": return "إعدادات InstaRex";
            case "4-Tier InstaRex Translator Engine Active": return "محرك الترجمة InstaRex بأربع طبقات نشط";
            case "English": return "الإنجليزية";
            case "Arabic": return "العربية";
            case "Hindi": return "الهندية";
            case "Turkish": return "التركية";
            case "Portuguese (Brazil)": return "البرتغالية (البرازيل)";
            case "Indonesian": return "الإندونيسية";
            case "Russian": return "الروسية";
            case "Spanish": return "الإسبانية";
            case "French": return "الفرنسية";
            case "German": return "الألمانية";
            case "Japanese": return "اليابانية";
            case "Korean": return "الكورية";
            case "Ghost Mode": return "وضع التخفي";
            case "Hide seen, typing, story views, screenshots & live presence": return "إخفاء مشاهدة الرسائل وحالة الكتابة ومشاهدات القصص ولقطات الشاشة وحالة النشاط";
            case "Notification": return "الإشعارات";
            case "DND Mode, Push Notification Center & hidden chat mute": return "وضع عدم الإزعاج ومركز إشعارات الدفع وكتم المحادثات المخفية";
            case "Privacy": return "الخصوصية";
            case "Disable Ads, Hide Suggested Content, Link Sanitizer & App Lock": return "تعطيل الإعلانات وإخفاء المحتوى المقترح وتنظيف الروابط وقفل التطبيق";
            case "Gestures": return "الإيماءات";
            case "Double-tap like controls, swipe navigation, long-press options & zoom": return "التحكم بالإعجاب بالنقر المزدوج والتنقل بالسحب وخيارات الضغط المطوّل والتكبير";
            case "Feed and Stories": return "الخلاصة والقصص";
            case "Video & Story playback, 60fps high quality upload, Story Likes History & Mentions": return "تشغيل الفيديو والقصص ورفع بجودة عالية 60 إطارًا في الثانية وسجل إعجابات القصص والإشارات";
            case "UI Tweaks": return "تخصيص الواجهة";
            case "AMOLED Theme, Custom Fonts, Chat Background, Navigation & Action Bar": return "سمة AMOLED والخطوط المخصصة وخلفية المحادثات والتنقل وشريط الإجراءات";
            case "Focus Mode": return "وضع التركيز";
            case "Timed Focus Lock & Distraction-Free Controls (Stories, Reels, Explore, Comments)": return "قفل تركيز بوقت محدد والتحكم في إخفاء المشتتات (القصص والريلز والاستكشاف والتعليقات)";
            case "Miscellaneous": return "متفرقات";
            case "Deleted Messages Vault, Saved Profiles/Captions/Bios, Follow-Back Badge & Video Splitter": return "خزنة الرسائل المحذوفة والملفات الشخصية والتعليقات والنبذات المحفوظة وشارة متابعة بالمثل وتقسيم الفيديو";
            case "Downloads": return "التنزيلات";
            case "Zero-Prompt Direct Download, DASH 4K/1080p Muxer, Audio MP3 & Folder by Username": return "تنزيل مباشر دون مطالبات ودمج DASH بدقة 4K/1080p وصوت MP3 ومجلد حسب اسم المستخدم";
            case "Initial Features": return "الميزات التجريبية";
            case "72 verified Instagram experimental flags across 10 categories (Media, Reels, Stories, DM, Profiles, UI & Notes)": return "72 خيارًا تجريبيًا موثقًا في إنستغرام ضمن 10 فئات (الوسائط والريلز والقصص والرسائل والملفات الشخصية والواجهة والملاحظات)";
            case "App Cache Cleaner": return "منظف ذاكرة التطبيق";
            case "Developer Options": return "خيارات المطوّر";
            case "MetaConfig Overrides, Recommended Flags, Experiment Mappings & Signature Spoof": return "تجاوزات MetaConfig والخيارات الموصى بها وملفات مطابقة التجارب وانتحال التوقيع";
            case "View Blocked Profiles Secretly": return "عرض الملفات الشخصية المحظورة سرًا";
            case "Inspect profiles and bios of blocked or restricted accounts without unblocking": return "استعراض الملفات الشخصية والنبذات للحسابات المحظورة أو المقيّدة دون إلغاء الحظر";
            case "Info": return "معلومات";
            case "About InstaRex": return "حول InstaRex";
            case "by xboyrex • About, Updates (.mpp / OTA), Changelogs & Backup/Restore": return "بواسطة xboyrex • نبذة وتحديثات (.mpp / OTA) وسجل التغييرات والنسخ الاحتياطي والاستعادة";
            case "Cancel": return "إلغاء";
            case "Select Language": return "اختيار اللغة";
            case "Translators": return "المترجمون";
            case "Quick Access": return "الوصول السريع";
            case "SETTINGS": return "الإعدادات";
            case "FEATURES": return "الميزات";
            case "Restart App": return "إعادة تشغيل التطبيق";
            case "Enabled": return "مفعّل";
            case "Disabled": return "معطّل";
            case "InstaRex • Rex IG Lite Settings": return "إعدادات InstaRex • Rex IG Lite";
            case "Activity & Watch History": return "سجل النشاط والمشاهدة";
            case "Saved Copies (Bios, Captions & Profiles)": return "العناصر المحفوظة (النبذات والتعليقات والملفات الشخصية)";
            case "Deleted Messages": return "الرسائل المحذوفة";
            case "Long Video Splitter": return "تقسيم الفيديو الطويل";
            case "Color Mode": return "وضع الألوان";
            case "Apply InstaRex Pro Config V6": return "تطبيق إعدادات InstaRex Pro V6";
            case "Dark Mode": return "الوضع الداكن";
            case "Ghost Mode: (Enabled)": return "وضع التخفي: (مفعّل)";
            case "Ghost Mode: (Disabled)": return "وضع التخفي: (معطّل)";
            case "DND Mode: (Enabled)": return "عدم الإزعاج: (مفعّل)";
            case "DND Mode: (Disabled)": return "عدم الإزعاج: (معطّل)";
            case "Ghost Mode Controls": return "عناصر التحكم في وضع التخفي";
            case "Hide Typing in DM": return "إخفاء مؤشر الكتابة في الرسائل";
            case "Hide typing indicator while chatting": return "إخفاء مؤشر الكتابة أثناء المحادثة";
            case "Hide View Stories": return "إخفاء مشاهدة القصص";
            case "Hide your name from story viewers": return "إخفاء اسمك من قائمة مشاهدي القصص";
            case "Hide Live Viewing": return "إخفاء مشاهدة البث المباشر";
            case "Hide your name when watching live videos": return "إخفاء اسمك عند مشاهدة البث المباشر";
            case "Hide View Once Seen": return "مشاهدة الصور والفيديوهات لمرة واحدة دون إظهار المشاهدة";
            case "Open ephemeral photos and videos without marking them as viewed": return "فتح الصور والفيديوهات المؤقتة دون تسجيلها كمشاهدة";
            case "Hide Screenshot": return "إخفاء لقطات الشاشة";
            case "Prevent others from detecting screenshots": return "منع الآخرين من اكتشاف التقاط لقطات الشاشة";
            case "Unlimited Replays on View Once Media": return "إعادة تشغيل غير محدودة لوسائط العرض لمرة واحدة";
            case "Hide replay status when viewing one-time media again": return "إخفاء حالة إعادة المشاهدة عند فتح الوسائط لمرة أخرى";
            case "Hide Message Seen in DM": return "إخفاء علامة قراءة الرسائل";
            case "Hide read receipts in direct messages": return "إخفاء إشعار قراءة الرسائل المباشرة";
            case "Enable ghost mode to hide your activity from others": return "فعّل وضع التخفي لإخفاء نشاطك عن الآخرين";
            case "Silence push alerts and configure per-channel notification filters": return "كتم الإشعارات وضبط تصفية التنبيهات حسب النوع";
            case "Extra options to customize your Instagram experience": return "خيارات إضافية لتخصيص تجربتك في إنستغرام";
            case "Customize double-tap, swipe, long-press, and zoom gestures": return "تخصيص النقر المزدوج والسحب والضغط المطوّل وإيماءات التكبير";
            case "Configure feed playback, story behavior, and high-quality media uploads": return "ضبط تشغيل المنشورات وسلوك القصص ورفع الوسائط بجودة عالية";
            case "Customize your app appearance with fonts and emojis": return "تخصيص مظهر التطبيق باستخدام الخطوط والرموز التعبيرية";
            case "Block distracting content to focus on what matters": return "حظر المحتوى المشتت للتركيز على ما يهمك";
            case "Additional features and settings": return "ميزات وإعدادات إضافية";
            case "Save media in separate folders and customize download behavior": return "حفظ الوسائط في مجلدات منفصلة وتخصيص طريقة التنزيل";
            case "Manage MetaConfig overrides, experiment mappings, and backup files": return "إدارة تعديلات MetaConfig وخرائط التجارب وملفات النسخ الاحتياطي";
            case "72 verified Instagram experimental flags across 10 categories with safe presets": return "72 خيارًا تجريبيًا موثقًا في إنستغرام ضمن 10 فئات مع إعدادات مسبقة آمنة";
            case "Inspect cache usage, clean temporary media, and configure automatic cache limits": return "عرض استخدام الذاكرة المؤقتة وتنظيف الوسائط المؤقتة وضبط حدود التنظيف التلقائي";
            case "Configure Rex IG Lite preferences and runtime hooks": return "تهيئة إعدادات Rex IG Lite ووظائفه";
            case "Import Initial Features (.json)": return "استيراد الميزات الأولية (.json)";
            case "Restore Initial Features overrides from a JSON file": return "استعادة تجاوزات الميزات الأولية من ملف JSON";
            case "Restart InstaRex Now": return "إعادة تشغيل InstaRex الآن";
            case "Relaunch app cleanly to activate cold-boot MobileConfig & Initial Features": return "أعد تشغيل التطبيق لتفعيل إعدادات MobileConfig والميزات الأولية عند بدء التشغيل";
            case "REELS & PLAYBACK": return "الريلز والتشغيل";
            case "Post, Comment & DM Enhancements": return "تحسينات المنشورات والتعليقات والرسائل";
            case "Remove Bottom Space": return "إزالة المساحة السفلية";
            case "Reclaim empty bottom gesture bar padding under the navigation bar": return "استعادة المساحة الفارغة أسفل شريط التنقل";
            case "Disable Suggested Reels": return "تعطيل الريلز المقترحة";
            case "Remove suggested reels and account carousels from Feed": return "إزالة الريلز المقترحة وشرائح الحسابات من الخلاصة";
            case "Copy Caption Without Hashtags": return "نسخ الوصف دون وسوم";
            case "Automatically strip #hashtags when copying post or reel captions": return "إزالة الوسوم تلقائيًا عند نسخ وصف المنشور أو الريلز";
            case "Repost With Caption in WhatsApp": return "إعادة النشر مع الوصف في واتساب";
            case "Attach post caption automatically when reposting media to WhatsApp": return "إرفاق وصف المنشور تلقائيًا عند إعادة مشاركة الوسائط عبر واتساب";
            case "Disable Comments Options": return "تعطيل خيارات التعليقات";
            case "Hide comment action buttons under posts and reels": return "إخفاء أزرار إجراءات التعليقات أسفل المنشورات والريلز";
            case "Do Not Disturb (DND Mode)": return "عدم الإزعاج";
            case "Silence all incoming Instagram push notifications globally": return "كتم جميع إشعارات إنستغرام الواردة";
            case "Notification Center": return "مركز الإشعارات";
            case "Choose which notification types (DM, Story, Reels, Likes, Live) are allowed": return "اختر أنواع الإشعارات المسموح بها (الرسائل والقصص والريلز والإعجابات والبث المباشر)";
            case "Push Notification Controls": return "إعدادات الإشعارات";
            case "Hidden Chats & Inbox": return "المحادثات المخفية وصندوق الوارد";
            case "Mute Notifications for Hidden Chats": return "كتم إشعارات المحادثات المخفية";
            case "Suppress push notifications and unread badges for hidden DM threads": return "إيقاف الإشعارات وشارات الرسائل غير المقروءة للمحادثات المخفية";
            case "Protect Notifications with Inbox Lock": return "حماية الإشعارات بقفل صندوق الوارد";
            case "Require biometric / device authentication when opening locked DM notifications": return "طلب المصادقة البيومترية أو قفل الجهاز عند فتح إشعارات الرسائل المحمية";
            case "Ad Blocker & Sponsored Content": return "حظر الإعلانات والمحتوى المدعوم";
            case "Disable All Ads": return "تعطيل جميع الإعلانات";
            case "Block sponsored posts, story ads, and promotional injections across Instagram": return "حظر المنشورات المدعومة وإعلانات القصص والمحتوى الترويجي في إنستغرام";
            case "Hide Reels & Stories Ad Pods": return "إخفاء مجموعات إعلانات الريلز والقصص";
            case "Strip multi-ad pod chains and sponsored commercial reels": return "إزالة سلاسل الإعلانات المتتابعة والريلز التجارية المدعومة";
            case "Hide Suggested Content": return "إخفاء المحتوى المقترح";
            case "Remove 'Suggested for you' posts, reels, and account carousels from Feed": return "إزالة المنشورات والريلز والحسابات المقترحة من الخلاصة";
            case "Disable Analytics & Telemetry": return "تعطيل التحليلات وإرسال بيانات الاستخدام";
            case "Block background analytics logging and crash telemetry uploads": return "منع تسجيل التحليلات في الخلفية وإرسال بيانات الأعطال";
            case "Link Privacy & External Browser": return "خصوصية الروابط والمتصفح الخارجي";
            case "Remove Tracking from Shared Links": return "إزالة التتبع من روابط المشاركة";
            case "Strip igshid, utm, and tracking parameters when copying or sharing URLs": return "حذف معرّفات التتبع مثل igshid وutm عند نسخ الروابط أو مشاركتها";
            case "Open Links in External Browser": return "فتح الروابط في متصفح خارجي";
            case "Bypass Instagram's in-app browser and open URLs in your default browser": return "تجاوز متصفح إنستغرام الداخلي وفتح الروابط في متصفحك الافتراضي";
            case "Enable InstaRex Options on Posts": return "إظهار خيارات InstaRex في المنشورات";
            case "Add InstaRex Options to post menus and UFI bar beside Save": return "إضافة خيارات InstaRex إلى قوائم المنشورات والشريط بجانب زر الحفظ";
            case "Disable Feed 'Download' Icon": return "إخفاء أيقونة التنزيل في الخلاصة";
            case "Hide the direct Download icon on Home feed posts while keeping InstaRex Options active": return "إخفاء أيقونة التنزيل المباشر في منشورات الصفحة الرئيسية مع إبقاء خيارات InstaRex مفعّلة";
            case "Disable Feed 'InstaRex Options' Icon": return "إخفاء أيقونة خيارات InstaRex في الخلاصة";
            case "Hide the hexagon Options icon on Home feed posts while keeping the Download icon active": return "إخفاء أيقونة الخيارات السداسية في منشورات الصفحة الرئيسية مع إبقاء أيقونة التنزيل مفعّلة";
            case "Copy Comment Button": return "زر نسخ التعليق";
            case "Add a 1-tap Copy button under every comment in the comment sheet": return "إضافة زر نسخ بنقرة واحدة أسفل كل تعليق";
            case "Reels Hands-Free • #1 Mode": return "الريلز دون استخدام اليدين • الوضع الأول";
            case "Hands-free auto-advance and gesture playback controls in Reels viewer": return "الانتقال التلقائي والتحكم بالإيماءات في مشغّل الريلز";
            case "Import Initial Features (json)": return "استيراد الميزات الأولية (json)";
            case "Supported": return "مدعوم";
            case "Default (Rec: ENABLE)": return "الافتراضي (موصى به: التفعيل)";
            case "Default": return "الافتراضي";
            case "Search": return "بحث";
            case "Save": return "حفظ";
            case "Apply": return "تطبيق";
            case "Reset": return "إعادة ضبط";
            case "Close": return "إغلاق";
            case "Done": return "تم";
            case "Confirm": return "تأكيد";
            case "Back": return "رجوع";
            case "Next": return "التالي";
            case "Previous": return "السابق";
            case "On": return "تشغيل";
            case "Off": return "إيقاف";
            case "Yes": return "نعم";
            case "No": return "لا";
            case "Loading...": return "جارٍ التحميل...";
            case "Error": return "خطأ";
            case "Success": return "تم بنجاح";
            case "Warning": return "تحذير";
            case "Settings": return "الإعدادات";
            case "Features": return "الميزات";
            case "General": return "عام";
            case "Advanced": return "متقدم";
            case "Other": return "أخرى";
            case "Category": return "الفئة";
            case "Status": return "الحالة";
            case "Description": return "الوصف";
            case "Recommended": return "موصى به";
            case "Experimental Features": return "الميزات التجريبية";
            case "Reels & Playback": return "الريلز والتشغيل";
            case "Notifications": return "الإشعارات";
            case "Backup & Restore": return "النسخ الاحتياطي والاستعادة";
            case "Import": return "استيراد";
            case "Export": return "تصدير";
            case "Restart InstaRex Now": return "إعادة تشغيل InstaRex الآن";
            case "Conflicting": return "متعارض";
            case "Experimental": return "تجريبي";
            case "Unsupported": return "غير مدعوم";
            case "SELECT VARIANT / FORMAT": return "اختر النسخة / التنسيق";
            case "SUB-FLAGS & PARAMETERS": return "الخيارات الفرعية والمعلمات";
            case "Variant: ": return "النسخة: ";
            case "Search Initial Features (72 Flags)": return "البحث في الميزات الأولية (72 خيارًا)";
            case "Filter by flag name, category, parameter, or description (leave blank to show all):": return "التصفية حسب اسم الخيار أو الفئة أو المعلمة أو الوصف (اتركه فارغًا لعرض الكل):";
            case "Search keyword...": return "ابحث بكلمة...";
            case "Apply Filter": return "تطبيق التصفية";
            case "Filter Initial Features by Category": return "تصفية الميزات الأولية حسب الفئة";
            case "Filter Initial Features by Status": return "تصفية الميزات الأولية حسب الحالة";
            case "Apply Curated Initial Features Preset": return "تطبيق إعدادات الميزات الأولية المنتقاة";
            case "All Categories": return "جميع الفئات";
            case "Stories & Mentions": return "القصص والإشارات";
            case "Feed & Explore": return "الخلاصة والاستكشاف";
            case "Navigation & Interface": return "التنقل والواجهة";
            case "Messaging & Calling": return "الرسائل والمكالمات";
            case "Notes & Reactions": return "الملاحظات والتفاعلات";
            case "Profile & Social": return "الملف الشخصي والتواصل";
            case "Gallery & Upload Quality": return "المعرض وجودة الرفع";
            case "AI & Experimental": return "الذكاء الاصطناعي والميزات التجريبية";
            case "Developer & Diagnostics": return "المطور والتشخيص";
            case "All Flags (72)": return "جميع الخيارات (72)";
            case "Supported Only": return "المدعومة فقط";
            case "Enabled Only": return "المفعّلة فقط";
            case "Disabled Only": return "المعطّلة فقط";
            case "Modified (Non-Default)": return "المعدّلة (ليست افتراضية)";
            case "Experimental / Conflicting": return "تجريبية / متعارضة";
            case "Unsupported / Broken": return "غير مدعومة / معطّلة";
            case "Apply Recommended Safe Preset": return "تطبيق الإعدادات الآمنة الموصى بها";
            case "Apply High Quality Upload Preset": return "تطبيق إعدادات الرفع عالي الجودة";
            case "Apply Reels Preset": return "تطبيق إعدادات الريلز";
            case "Apply Stories Preset": return "تطبيق إعدادات القصص";
            case "Apply Navigation Preset": return "تطبيق إعدادات التنقل";
            case "Apply Notes Preset": return "تطبيق إعدادات الملاحظات";
            case "Enable All Supported Flags": return "تفعيل جميع الخيارات المدعومة";
            case "Reset All Initial Features to Default": return "إعادة جميع الميزات الأولية إلى الوضع الافتراضي";
            case "Restart Now": return "إعادة التشغيل الآن";
            case "Flag: ": return "الخيار: ";
            case "Proceed": return "متابعة";
            case "Reset All Settings to Default": return "إعادة جميع الإعدادات إلى الوضع الافتراضي";
            case "Story Quick Menu": return "القائمة السريعة للقصص";
            case "Reels Quick Settings": return "إعدادات الريلز السريعة";
            case "Feed & Carousel Quick Settings": return "إعدادات الخلاصة والمنشورات المتتابعة";
            case "STORY PRIVACY & PLAYBACK": return "خصوصية القصص وتشغيلها";
            case "STORY TOOLS": return "أدوات القصص";
            case "REELS PLAYBACK & CONTROLS": return "تشغيل الريلز وعناصر التحكم";
            case "FEED & CAROUSEL CONTROLS": return "عناصر التحكم في الخلاصة والمنشورات المتتابعة";
            case "Download Story": return "تنزيل القصة";
            case "Download Options": return "خيارات التنزيل";
            case "Story Likes History": return "سجل الإعجابات بالقصص";
            case "Translate Story Text / Caption": return "ترجمة نص القصة / الوصف";
            case "Story Caption": return "وصف القصة";
            case "No story text found to translate": return "لم يتم العثور على نص في القصة لترجمته";
            case "Disable Auto Play Next Story": return "تعطيل التشغيل التلقائي للقصة التالية";
            case "Enable Replay Story": return "تفعيل إعادة تشغيل القصة";
            case "Force to Play Sound in Stories": return "تشغيل صوت القصص دائمًا";
            case "Enhance Story Upload Quality": return "تحسين جودة رفع القصص";
            case "Disable Story Auto-Flipping": return "تعطيل الانتقال التلقائي بين القصص";
            case "Replay / Loop Current Story": return "إعادة تشغيل القصة الحالية / تكرارها";
            case "Play Story Sound Automatically": return "تشغيل صوت القصة تلقائيًا";
            case "Show Hidden Mentions (@) Button": return "إظهار زر الإشارات المخفية (@)";
            case "Upload Stories in Highest Quality": return "رفع القصص بأعلى جودة";
            case "60 FPS Story Video Encoding": return "ترميز فيديو القصص بمعدل 60 إطارًا في الثانية";
            case "Resume Reels After Scrolling": return "استئناف الريلز بعد التمرير";
            case "Disable Reels Auto-Looping": return "تعطيل تكرار الريلز تلقائيًا";
            case "Hold Video for 2x Fast-Forward": return "اضغط مطولًا لتسريع الفيديو إلى الضعف";
            case "Hide Reels Follow Button": return "إخفاء زر المتابعة في الريلز";
            case "Disable Double-Tap Like on Reels": return "تعطيل الإعجاب بالنقر المزدوج على الريلز";
            case "Show Reels Download Icon": return "إظهار أيقونة تنزيل الريلز";
            case "Show Reels Options Icon": return "إظهار أيقونة خيارات الريلز";
            case "Disable Feed Video Autoplay": return "تعطيل التشغيل التلقائي لفيديوهات الخلاصة";
            case "Start Feed Videos Muted": return "بدء فيديوهات الخلاصة دون صوت";
            case "Triple-Tap / Hold Photo to Zoom": return "انقر ثلاث مرات أو اضغط مطولًا لتكبير الصورة";
            case "Long-Press Post for Options": return "اضغط مطولًا على المنشور لعرض الخيارات";
            case "Restart InstaRex now to activate these MobileConfig and runtime overrides?": return "هل تريد إعادة تشغيل InstaRex الآن لتفعيل تعديلات MobileConfig والميزات؟";
            case "Initial Features Preset Applied": return "تم تطبيق إعدادات الميزات الأولية";
            case "Preset failed — rolled back safely": return "فشل تطبيق الإعدادات المسبقة وتم التراجع عنها بأمان";
            case "Reset All Initial Features to Default": return "إعادة جميع الميزات الأولية إلى الوضع الافتراضي";
            case "Enable All Recommended Flags": return "تفعيل جميع الخيارات الموصى بها";
            case "Recommended Flags Applied": return "تم تطبيق الخيارات الموصى بها";
            case "Flags Reset to Default": return "تمت إعادة الخيارات إلى الوضع الافتراضي";
            default: return text;
        }
    }

    public static String str(String name) {
        try {
            Context ctx = localizedContext();
            if (ctx == null) return name;
            Integer cached = idCache.get(name);
            int id = cached != null ? cached : ctx.getResources().getIdentifier(name, "string", ctx.getPackageName());
            if (id == 0) return name;
            if (cached == null) idCache.put(name, id);
            return ctx.getString(id);
        } catch (Exception e) {
            return name;
        }
    }

    public static String str(String name, Object... args) {
        String template = str(name);
        if (template.equals(name)) return name;
        try {
            return String.format(resolveSelectedLocale(), template, args);
        } catch (Exception e) {
            return template;
        }
    }

    private static Context localizedContext() {
        Context base = baseContext();
        if (base == null) return null;
        String currentLang = getAppUiLanguageName();
        Context loc = localizedContext;
        if (loc != null && currentLang.equals(cachedLangKey)) {
            return loc;
        }
        synchronized (IgStr.class) {
            Locale target = localeForLanguageName(currentLang);
            try {
                Configuration cfg = new Configuration(base.getResources().getConfiguration());
                cfg.setLocale(target);
                cfg.setLocales(new LocaleList(target));
                cfg.setLayoutDirection(Locale.ENGLISH);
                localizedContext = base.createConfigurationContext(cfg);
                cachedLangKey = currentLang;
                return localizedContext;
            } catch (Throwable ignored) {
                return base;
            }
        }
    }

    private static Context baseContext() {
        if (baseContext != null) return baseContext;
        Context ctx = Utils.getContext();
        while (ctx instanceof ContextWrapper) {
            Context base = ((ContextWrapper) ctx).getBaseContext();
            if (base == null || base == ctx) break;
            ctx = base;
        }
        baseContext = ctx;
        return baseContext;
    }
}