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
import app.morphe.extension.suite.shared.L10n;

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
            // Keep the shared extension strings on the language chosen in InstaRex,
            // even when Instagram's Application context keeps a different locale.
            L10n.setLocaleOverride(target);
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
            // Re-apply the persisted InstaRex language whenever a settings context is built.
            L10n.setLocaleOverride(target);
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
        if (lang == null || !lang.toLowerCase(Locale.ROOT).startsWith("arabic")) return L10n.t(text);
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
            case "Language & Translator set to %s": return "تم ضبط اللغة والمترجم على %s";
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
            case "Enable All Recommended Flags": return "تفعيل جميع الخيارات الموصى بها";
            case "Recommended Flags Applied": return "تم تطبيق الخيارات الموصى بها";
            case "Flags Reset to Default": return "تمت إعادة الخيارات إلى الوضع الافتراضي";
            case "Inspect cache size (%s) & configure auto-clean limits": return "عرض حجم الذاكرة المؤقتة (%s) وضبط حدود التنظيف التلقائي";
            case "Mark As Read After Reply": return "وضع علامة مقروء بعد الرد";
            case "Automatically send seen after you reply while Hide Message Seen is enabled": return "إرسال إشعار القراءة تلقائيًا بعد الرد عند تفعيل إخفاء مشاهدة الرسائل";
            case "Mark As Seen (On Reaction)": return "وضع علامة مقروء عند التفاعل";
            case "Send read receipt when you react to a message while Ghost DM is enabled": return "إرسال إشعار القراءة عند التفاعل مع رسالة أثناء تفعيل وضع التخفي للرسائل";
            case "Ghost Instants (Quicksnap)": return "التخفي في اللقطات السريعة";
            case "View Quicksnap / Instants media without marking them as opened": return "مشاهدة وسائط Quicksnap وInstants دون تسجيل فتحها";
            case "Hide Voice Message Listen Status": return "إخفاء حالة الاستماع للرسائل الصوتية";
            case "Listen to voice notes in Direct Messages without sending a played receipt": return "استمع إلى الرسائل الصوتية دون إرسال إشعار بأنها شُغّلت";
            case "Turn On All Ghost Modes": return "تفعيل جميع أوضاع التخفي";
            case "Master stealth override for all Ghost Mode hooks": return "تحكم شامل لإخفاء جميع أنشطة وضع التخفي";
            case "Last Active Timestamp Format": return "تنسيق وقت آخر ظهور";
            case "Bulk Actions": return "إجراءات جماعية";
            case "Enable All Ghost Features": return "تفعيل جميع ميزات التخفي";
            case "Turn on all ghost mode features at once": return "تفعيل جميع ميزات وضع التخفي دفعة واحدة";
            case "Disable All Ghost Features": return "تعطيل جميع ميزات التخفي";
            case "Turn off all ghost mode features at once": return "تعطيل جميع ميزات وضع التخفي دفعة واحدة";
            case "Inbox Lock & Hidden Chats": return "قفل صندوق الوارد والمحادثات المخفية";
            case "Enable Inbox Lock": return "تفعيل قفل صندوق الوارد";
            case "Require device lock / biometrics before opening Direct Messages": return "طلب قفل الجهاز أو المصادقة البيومترية قبل فتح الرسائل المباشرة";
            case "Enable Hidden Chats Vault": return "تفعيل خزنة المحادثات المخفية";
            case "Long-press any chat to hide it; multi-tap the DM icon to reveal hidden threads": return "اضغط مطولًا على أي محادثة لإخفائها، وانقر عدة مرات على أيقونة الرسائل لإظهار المحادثات المخفية";
            case "Taps to Open Hidden Chats": return "عدد النقرات لفتح المحادثات المخفية";
            case "Number of quick taps on the DM tab icon to toggle Hidden Chats mode": return "عدد النقرات السريعة على تبويب الرسائل لتبديل وضع المحادثات المخفية";
            case "Set Passcode Lock to Hide Chat": return "تعيين رمز مرور لإخفاء المحادثات";
            case "Configure 4-digit PIN passcode for Hidden Chats and Inbox Lock": return "تعيين رمز PIN من أربعة أرقام للمحادثات المخفية وقفل صندوق الوارد";
            case "Show All Hidden Chats": return "عرض جميع المحادثات المخفية";
            case "View and unhide conversations currently stored in your Hidden Chats Vault": return "عرض المحادثات المحفوظة في الخزنة وإلغاء إخفائها";
            case "Private Screen Dimmer Mode": return "وضع تعتيم الشاشة للخصوصية";
            case "Apply a privacy screen dimmer overlay to prevent shoulder-surfing": return "إضافة طبقة تعتيم لحماية الشاشة من أعين المتطفلين";
            case "Private Screen Opacity": return "درجة تعتيم شاشة الخصوصية";
            case "Adjust privacy screen dimmer opacity (%s)": return "ضبط مستوى تعتيم شاشة الخصوصية (%s)";
            case "Restore APK Trust & Signature Spoof": return "استعادة موثوقية APK ومحاكاة التوقيع";
            case "Spoof official Instagram signature to fix Facebook login & integrity checks": return "محاكاة توقيع إنستغرام الرسمي لإصلاح تسجيل الدخول عبر فيسبوك وفحوصات سلامة التطبيق";
            case "Double-Tap Like Controls": return "عناصر التحكم بالإعجاب بالنقر المزدوج";
            case "Disable Double-Tap Like on Posts": return "تعطيل الإعجاب بالنقر المزدوج على المنشورات";
            case "Prevent accidental likes when double-tapping feed photos or carousels": return "منع الإعجاب غير المقصود عند النقر المزدوج على صور الخلاصة أو المنشورات المتتابعة";
            case "Prevent accidental likes when double-tapping Reels videos": return "منع الإعجاب غير المقصود عند النقر المزدوج على فيديوهات ريلز";
            case "Disable Double-Tap Like on Comments": return "تعطيل الإعجاب بالنقر المزدوج على التعليقات";
            case "Prevent accidental likes when double-tapping comments": return "منع الإعجاب غير المقصود عند النقر المزدوج على التعليقات";
            case "Disable Double-Tap Like on Messages": return "تعطيل الإعجاب بالنقر المزدوج على الرسائل";
            case "Prevent accidental heart reactions when double-tapping DM messages": return "منع إرسال تفاعل القلب بالخطأ عند النقر المزدوج على الرسائل";
            case "Swipe & Hold Gestures": return "إيماءات السحب والضغط المطوّل";
            case "Disable Swipe Left/Right on Feed": return "تعطيل السحب يمينًا ويسارًا في الخلاصة";
            case "Disable horizontal swipe to camera / Direct Messages from the Home feed": return "تعطيل السحب الأفقي للانتقال إلى الكاميرا أو الرسائل من الصفحة الرئيسية";
            case "Disable Disappearing Mode Swipe in DM": return "تعطيل إيماءة وضع الاختفاء في الرسائل";
            case "Prevent swiping up in Direct Messages from activating Vanish Mode": return "منع تفعيل وضع الاختفاء عند السحب للأعلى في الرسائل المباشرة";
            case "Long-Press Post for xboyrex Options": return "اضغط مطولًا على المنشور لخيارات xboyrex";
            case "Hold anywhere on a feed post or header to open the capability-aware InstaRex Options sheet": return "اضغط مطولًا في أي مكان على المنشور أو ترويسة المنشور لفتح قائمة خيارات InstaRex";
            case "Long-Press Search Tab to Open Profile": return "اضغط مطولًا على تبويب البحث لفتح الملف الشخصي";
            case "Copy any @username or profile URL and hold the Search tab to open that profile directly": return "انسخ اسم مستخدم يبدأ بـ @ أو رابط الملف الشخصي، ثم اضغط مطولًا على تبويب البحث لفتحه مباشرة";
            case "Triple-Tap or Hold Photo to Zoom": return "انقر ثلاث مرات أو اضغط مطولًا على الصورة للتكبير";
            case "Enable full pinch and tap-hold zoom on images and profile pictures": return "تفعيل التكبير بالضم أو بالضغط المطوّل على الصور والصور الشخصية";
            case "Long-press on video edges to speed up playback to 2x": return "اضغط مطولًا على حواف الفيديو لتسريع التشغيل إلى الضعف";
            case "Filter Story Types": return "تصفية أنواع القصص";
            case "Hide specific story categories from your story tray": return "إخفاء فئات محددة من القصص من شريط القصص";
            case "Change Like Animation Style": return "تغيير نمط حركة الإعجاب";
            case "Customize the floating heart animation when liking posts": return "تخصيص حركة القلب التي تظهر عند الإعجاب بالمنشورات";
            case "Disable 'InstaRex Options' Icon": return "تعطيل أيقونة خيارات InstaRex";
            case "Hide the hexagon InstaRex Options icon on Home feed posts": return "إخفاء أيقونة خيارات InstaRex السداسية في منشورات الصفحة الرئيسية";
            case "Disable 'Download' Icon": return "تعطيل أيقونة التنزيل";
            case "Hide the direct Download icon on Home feed posts": return "إخفاء أيقونة التنزيل المباشر في منشورات الصفحة الرئيسية";
            case "Long Press for InstaRex Options": return "اضغط مطولًا لعرض خيارات InstaRex";
            case "Hold anywhere on a feed post to open the capability-aware InstaRex Options sheet": return "اضغط مطولًا في أي مكان على المنشور لفتح قائمة خيارات InstaRex";
            case "Filter Feed by Following": return "تصفية الخلاصة حسب الحسابات التي تتابعها";
            case "Show posts only from accounts you follow in the Home feed": return "عرض منشورات الحسابات التي تتابعها فقط في الصفحة الرئيسية";
            case "Disable Auto Play Video": return "تعطيل التشغيل التلقائي للفيديو";
            case "Require manual tap before playing videos in the Home feed": return "اشتراط النقر يدويًا قبل تشغيل فيديوهات الصفحة الرئيسية";
            case "Start Videos Perfectly Muted": return "بدء تشغيل الفيديوهات دون صوت";
            case "Always start feed videos muted until you tap the audio toggle": return "بدء فيديوهات الخلاصة مكتومة دائمًا حتى تضغط على زر الصوت";
            case "Remember playback position when scrolling back to a Reel": return "تذكر موضع التشغيل عند العودة إلى مقطع ريلز";
            case "Disable Automatic Reels Looping": return "تعطيل التكرار التلقائي لمقاطع ريلز";
            case "Pause Reel at the end instead of replaying infinitely": return "إيقاف مقطع ريلز عند نهايته بدلًا من إعادة تشغيله باستمرار";
            case "Show Reels Settings Button on Action Bar": return "إظهار زر إعدادات ريلز في شريط الإجراءات";
            case "Display the InstaRex Reels Options & Quick Settings button in the Reels vertical action bar": return "إظهار زر خيارات وإعدادات InstaRex السريعة في شريط إجراءات ريلز الجانبي";
            case "Enhance Photo Quality": return "تحسين جودة الصور";
            case "Force full-resolution image rendering and pinch-to-zoom across feed & profile photos": return "فرض عرض الصور بالدقة الكاملة وإتاحة التكبير بالضم في صور الخلاصة والملفات الشخصية";
            case "Hide 'Mark as Seen' Icon": return "إخفاء أيقونة وضع علامة تمت المشاهدة";
            case "View stories anonymously without sending seen receipts": return "مشاهدة القصص دون الكشف عن هويتك أو إرسال إشعار بالمشاهدة";
            case "Show Story Settings Button on Toolbar": return "إظهار زر إعدادات القصص في شريط الأدوات";
            case "Display the InstaRex Story Options & Quick Settings button on the Story bottom toolbar": return "إظهار زر خيارات القصص وإعداداتها السريعة في شريط أدوات القصة السفلي";
            case "Set Story Ring Size": return "تحديد حجم إطار القصة";
            case "Customize the size of the story tray rings on the Home feed": return "تخصيص حجم إطارات القصص في شريط الصفحة الرئيسية";
            case "Set Story Upload Time Format": return "تحديد تنسيق وقت رفع القصة";
            case "Show exact upload time or full date on stories instead of '3h'": return "عرض وقت الرفع الدقيق أو التاريخ الكامل بدلًا من «منذ 3 ساعات»";
            case "Change Mention Indicator Style": return "تغيير نمط مؤشر الإشارات";
            case "Customize @ mention pill position, color, and tap behavior": return "تخصيص موضع ولون وطريقة عمل شارة الإشارة @";
            case "Show Story Mention Indicator Pill": return "إظهار شارة الإشارات في القصص";
            case "Display an @ badge on stories that contain hidden or visible user mentions": return "إظهار شارة @ على القصص التي تحتوي على إشارات مستخدمين مخفية أو ظاهرة";
            case "View Hidden Story Mentions (@ Button)": return "عرض الإشارات المخفية في القصص (زر @)";
            case "Show the @ Hidden Mentions button on the Story bottom toolbar and inspect mentioned accounts": return "إظهار زر الإشارات المخفية @ في شريط القصة السفلي واستعراض الحسابات المشار إليها";
            case "Disable Follow Indicator in Mentions": return "تعطيل مؤشر المتابعة في الإشارات";
            case "Remove the inline Follow button from story headers and mentions": return "إزالة زر المتابعة من ترويسات القصص والإشارات";
            case "Prevent stories from advancing to the next user automatically": return "منع الانتقال التلقائي إلى قصة المستخدم التالي";
            case "Keep looping the active story slide until you tap next": return "تكرار شريحة القصة الحالية حتى تنتقل يدويًا إلى التالية";
            case "Start stories with sound enabled even before pressing volume keys": return "بدء القصص مع تفعيل الصوت حتى قبل الضغط على أزرار الصوت";
            case "Story Likes History Vault": return "خزنة سجل الإعجابات بالقصص";
            case "Browse all stories you have liked with user avatars and timestamps": return "استعراض جميع القصص التي أعجبتك مع صور المستخدمين والطوابع الزمنية";
            case "Media Upload Quality (Max 60FPS)": return "جودة رفع الوسائط (حتى 60 إطارًا في الثانية)";
            case "Force maximum bitrate and resolution for Photos, Stories, Reels & Voice Notes": return "فرض أعلى معدل بت ودقة للصور والقصص ومقاطع ريلز والرسائل الصوتية";
            case "60 FPS Video & Story Recording": return "تسجيل الفيديو والقصص بمعدل 60 إطارًا في الثانية";
            case "Unlock 60fps high-framerate encoding for camera and gallery video uploads": return "إتاحة ترميز بمعدل 60 إطارًا في الثانية لفيديوهات الكاميرا والمعرض";
            case "Extend Story Duration to 3 Minutes (180s)": return "تمديد مدة القصة إلى 3 دقائق (180 ثانية)";
            case "Allow uploading up to 180s (3-minute) story segments instead of 60s clipping": return "السماح برفع مقاطع قصص تصل إلى 180 ثانية بدلًا من الاقتصاص عند 60 ثانية";
            case "Pure AMOLED Black Theme": return "سمة AMOLED سوداء خالصة";
            case "Use #000000 pitch-black surfaces across Dark Mode": return "استخدام خلفيات سوداء تمامًا (#000000) في الوضع الداكن";
            case "Material You Dynamic Accent": return "ألوان Material You الديناميكية";
            case "Adapt accents to your Android 12+ wallpaper palette": return "تكييف ألوان الواجهة مع لوحة ألوان خلفية Android 12 أو أحدث";
            case "Color Mode & Accent Palette": return "وضع الألوان ولوحة التمييز";
            case "App Language & Translator": return "لغة التطبيق والمترجم";
            case "Change Instagram UI language and in-app translation target language": return "تغيير لغة واجهة إنستغرام واللغة المستهدفة للترجمة داخل التطبيق";
            case "Custom Typography & Fonts": return "الخطوط والطباعة المخصصة";
            case "Use system font or import a custom .ttf / .otf font file": return "استخدام خط النظام أو استيراد خط مخصص بصيغة TTF أو OTF";
            case "Custom Double-Tap Like Animation": return "حركة إعجاب مخصصة للنقر المزدوج";
            case "Direct Message Chat Background": return "خلفية محادثات الرسائل المباشرة";
            case "Enable Custom Chat Background": return "تفعيل خلفية مخصصة للمحادثات";
            case "Apply a custom AMOLED tint or solid color wallpaper inside DM threads": return "تطبيق لون AMOLED مخصص أو خلفية بلون ثابت داخل المحادثات";
            case "Choose Background Image": return "اختيار صورة الخلفية";
            case "You can choose background image to set Chat Background": return "يمكنك اختيار صورة لتعيينها خلفية للمحادثة";
            case "Typography & Emojis (3-System Engine)": return "الخطوط والرموز التعبيرية (محرك بثلاثة أنظمة)";
            case "Typography & Emojis Manager": return "مدير الخطوط والرموز التعبيرية";
            case "Configure App Font, Story Fonts (XBOYREX Story Font Pack), and Emoji Replacement": return "تهيئة خط التطبيق وخطوط القصص (حزمة XBOYREX) واستبدال الرموز التعبيرية";
            case "Choose Default, System Default, iOS San Francisco, or Custom .ttf/.otf": return "اختر الافتراضي أو خط النظام أو iOS San Francisco أو خطًا مخصصًا TTF/OTF";
            case "Browse XBOYREX Story Font Pack or import custom Story Fonts": return "استعراض حزمة خطوط القصص XBOYREX أو استيراد خطوط مخصصة";
            case "Install Official, AnshulDixit, Askxtylishh, Affan, Valentines, or local Story Fonts": return "تثبيت خطوط Official أو AnshulDixit أو Askxtylishh أو Affan أو Valentines أو خطوط قصص محلية";
            case "Apply iOS 17.4 / 18.4 / 26.4, JoyPixels, Twemoji, Samsung, or custom Emoji font": return "تطبيق رموز iOS 17.4 أو 18.4 أو 26.4 أو JoyPixels أو Twemoji أو Samsung أو خط رموز مخصص";
            case "Import a local AppleColorEmoji / NotoColorEmoji .ttf file with glyph validation": return "استيراد ملف AppleColorEmoji أو NotoColorEmoji بصيغة TTF مع التحقق من الرموز";
            case "Customize Navigation UI": return "تخصيص واجهة التنقل";
            case "Bottom Navigation Tabs & Startup Tab": return "تبويبات التنقل السفلية وتبويب بدء التشغيل";
            case "Choose which tab should open automatically when you start the app and customize navigation tabs according to your needs.": return "اختر التبويب الذي يُفتح تلقائيًا عند بدء التطبيق وخصص تبويبات التنقل حسب احتياجك.";
            case "Frosted Glass Bottom Navigation": return "شريط تنقل سفلي بتأثير الزجاج المصنفر";
            case "Adds a Frosted Glass look to the bottom navigation bar.": return "إضافة مظهر الزجاج المصنفر إلى شريط التنقل السفلي.";
            case "Custom InstaRex Home Wordmark": return "شعار InstaRex مخصص للصفحة الرئيسية";
            case "Display calligraphic two-tone InstaRex script logo in the Home top action bar (tap for Quick Access)": return "عرض شعار InstaRex بخط زخرفي ولونين في شريط الإجراءات العلوي (انقر للوصول السريع)";
            case "Quick Access Sheet": return "لوحة الوصول السريع";
            case "Open the Rex IG Lite Quick Access sheet (also accessible by holding the Home button)": return "فتح لوحة الوصول السريع في Rex IG Lite (يمكن فتحها أيضًا بالضغط المطوّل على زر الرئيسية)";
            case "Top Action Bar Icons": return "أيقونات شريط الإجراءات العلوي";
            case "Configure which xboyrex icons appear on Home, Profile, Inbox & Chat": return "تحديد أيقونات xboyrex التي تظهر في الرئيسية والملف الشخصي والوارد والمحادثات";
            case "Reels Floating Top-Right Toolbar": return "شريط أدوات عائم أعلى يمين ريلز";
            case "Show quick xboyrex Options and Download buttons at top-right of Reels": return "إظهار زري خيارات xboyrex والتنزيل السريعين أعلى يمين شاشة ريلز";
            case "Remove Empty Bottom Gesture Bar Space": return "إزالة المساحة الفارغة أسفل شريط الإيماءات";
            case "Reclaim bottom padding under the navigation bar on gesture nav devices": return "استعادة المساحة السفلية أسفل شريط التنقل في الأجهزة التي تستخدم الإيماءات";
            case "Story Filters (Hide by Type / Count)": return "فلاتر القصص (الإخفاء حسب النوع أو العدد)";
            case "Filter out specific story types or accounts with too many story slides": return "تصفية أنواع محددة من القصص أو الحسابات التي تحتوي على عدد كبير من الشرائح";
            case "Configure Story Filters": return "تهيئة فلاتر القصص";
            case "Set story type filters and min/max story count rules": return "تعيين فلاتر أنواع القصص وقواعد الحد الأدنى والأقصى لعددها";
            case "Timed Focus Lock": return "قفل التركيز بوقت محدد";
            case "Surface & Feed Filters": return "فلاتر الواجهة والخلاصة";
            case "Block All Distractions": return "حظر جميع مصادر التشتيت";
            case "Block all distracting content at once": return "حظر جميع المحتويات المشتتة دفعة واحدة";
            case "Unblock All Content": return "إظهار جميع المحتويات";
            case "Show all content again": return "إظهار المحتوى بالكامل مجددًا";
            case "Profile & Follow Indicators": return "مؤشرات الملف الشخصي والمتابعة";
            case "Follow-Back Indicator on Profiles": return "مؤشر المتابعة بالمثل في الملفات الشخصية";
            case "Show 'Follows You' / 'Doesn't Follow You' badge on user profiles": return "إظهار شارة «يتابعك» أو «لا يتابعك» في الملفات الشخصية";
            case "Non-Follower Badge in Following List": return "شارة غير المتابع في قائمة المتابَعين";
            case "Highlight users in your Following list who do not follow you back": return "تمييز المستخدمين في قائمة المتابَعين الذين لا يتابعونك";
            case "Colored Follow-Back Indicator": return "مؤشر متابعة بالمثل ملوّن";
            case "Use green/red status pill colors for follow indicators": return "استخدام شارات خضراء وحمراء لمؤشرات المتابعة";
            case "Enable Mark Chat as Read in Inbox": return "تفعيل وضع علامة مقروء على المحادثة في الوارد";
            case "Allow marking DM threads as read from the long-press menu": return "السماح بوضع علامة مقروء على محادثات الرسائل من قائمة الضغط المطوّل";
            case "Save Deleted Direct Messages": return "حفظ الرسائل المباشرة المحذوفة";
            case "Keep revoked/unsent DM messages in your local Deleted Messages Vault": return "الاحتفاظ بالرسائل الملغاة أو غير المرسلة في خزنة الرسائل المحذوفة المحلية";
            case "Save Ephemeral Media Captions": return "حفظ أوصاف الوسائط المؤقتة";
            case "Preserve captions on View-Once media in Direct Messages": return "الاحتفاظ بأوصاف وسائط العرض لمرة واحدة في الرسائل المباشرة";
            case "xboyrex Vaults & Built-in Utilities": return "خزائن xboyrex والأدوات المدمجة";
            case "Deleted Messages Vault": return "خزنة الرسائل المحذوفة";
            case "View unsent and deleted DM messages with copy & clear options": return "عرض الرسائل غير المرسلة والمحذوفة مع خيارات النسخ والمسح";
            case "Saved Captions Vault": return "خزنة الأوصاف المحفوظة";
            case "View, copy, or delete post captions you saved via xboyrex Options": return "عرض أو نسخ أو حذف أوصاف المنشورات المحفوظة عبر خيارات xboyrex";
            case "Saved Bios Vault": return "خزنة النبذات المحفوظة";
            case "View, copy, or delete profile bios you saved via Profile Options": return "عرض أو نسخ أو حذف نبذات الملفات الشخصية المحفوظة عبر خيارات الملف الشخصي";
            case "Saved Profiles Bookmark List": return "قائمة الملفات الشخصية المحفوظة";
            case "Quickly open or manage bookmarked Instagram profiles": return "فتح الملفات الشخصية المحفوظة أو إدارتها بسرعة";
            case "Watch History Vault": return "خزنة سجل المشاهدة";
            case "Browse recently viewed posts, reels, and profiles": return "استعراض المنشورات ومقاطع ريلز والملفات الشخصية التي شاهدتها مؤخرًا";
            case "Copy Captions Without Hashtags": return "نسخ الأوصاف دون وسوم";
            case "Include Caption When Reposting to WhatsApp": return "إرفاق الوصف عند إعادة النشر إلى واتساب";
            case "Attach post caption text automatically when sharing media to WhatsApp": return "إرفاق نص وصف المنشور تلقائيًا عند مشاركة الوسائط عبر واتساب";
            case "Choose WhatsApp Target App": return "اختيار تطبيق واتساب المستهدف";
            case "Disable Local Watch History Recording": return "تعطيل تسجيل سجل المشاهدة المحلي";
            case "Pause recording viewed posts and reels in the local Watch History Vault": return "إيقاف تسجيل المنشورات ومقاطع ريلز التي تشاهدها في خزنة سجل المشاهدة المحلية";
            case "Long Video Splitter (Stories & Reels)": return "تقسيم الفيديوهات الطويلة (القصص وريلز)";
            case "Clear Temporary Media & Cache Now": return "مسح الوسائط المؤقتة والذاكرة المؤقتة الآن";
            case "Delete cached repost/download temp files and free storage space immediately": return "حذف ملفات إعادة النشر والتنزيل المؤقتة المخزنة وتحرير مساحة التخزين فورًا";
            case "Open saved Quicksnap / Instants media vault": return "فتح خزنة وسائط Quicksnap وInstants المحفوظة";
            case "Enable built-in media downloader for Posts, Reels, Stories & Audio": return "تفعيل أداة تنزيل الوسائط المدمجة للمنشورات وريلز والقصص والصوت";
            case "Save media immediately on first tap (Zero-Prompt MediaStore Download/xboyrex on Redmi/HyperOS)": return "حفظ الوسائط فور النقر الأول دون مطالبة (تنزيل MediaStore المباشر / xboyrex على Redmi وHyperOS)";
            case "Reset Download Path to Default": return "إعادة مسار التنزيل إلى الافتراضي";
            case "Restore default folder (/storage/emulated/0/Download/xboyrex)": return "استعادة المجلد الافتراضي (/storage/emulated/0/Download/xboyrex)";
            case "Auto-Apply InstaRex Pro Config V6": return "تطبيق إعدادات InstaRex Pro V6 تلقائيًا";
            case "Automatically enforce core 60fps, high-bitrate, and 180s story MobileConfig flags": return "فرض خيارات MobileConfig الأساسية تلقائيًا: 60 إطارًا في الثانية ومعدل بت مرتفع وقصص لمدة 180 ثانية";
            case "Apply InstaRex Pro Config V6 (Built-In Preset)": return "تطبيق إعدادات InstaRex Pro V6 (الإعداد المدمج)";
            case "Install all 3,796 sanitized MobileConfig overrides into mc_overrides.json in 1 tap": return "تثبيت جميع تعديلات MobileConfig المنقحة وعددها 3,796 في ملف mc_overrides.json بنقرة واحدة";
            case "Export InstaRex Pro Config V6 (.json)": return "تصدير إعدادات InstaRex Pro V6 (.json)";
            case "Save the clean 3,796-flag INSTAREX_PRO_CONFIG_V6.json preset to Download/xboyrex": return "حفظ الإعداد المنقح INSTAREX_PRO_CONFIG_V6.json الذي يتضمن 3,796 خيارًا في Download/xboyrex";
            case "Import MetaConfig Overrides (.json / .zip)": return "استيراد تعديلات MetaConfig (.json / .zip)";
            case "Import overrides or backup packages from .json or .zip files": return "استيراد التعديلات أو حزم النسخ الاحتياطي من ملفات .json أو .zip";
            case "Import ID Mapping (.json / .zip)": return "استيراد تعيين المعرّفات (.json / .zip)";
            case "Import mobileconfig ID_Mapping from .json or .zip files": return "استيراد ملف ID_Mapping الخاص بـ MobileConfig من ملفات .json أو .zip";
            case "Download matching mobileconfig ID_Mapping.json for this Instagram build": return "تنزيل ملف ID_Mapping.json المطابق لإصدار إنستغرام هذا";
            case "Export decoded experiment list": return "تصدير قائمة التجارب المفككة";
            case "Export full experiment parameter mappings": return "تصدير تعيينات معلمات التجارب بالكامل";
            case "Enable Custom App Font": return "تفعيل خط مخصص للتطبيق";
            case "Apply selected App Font across Instagram UI without breaking icon glyphs": return "تطبيق خط التطبيق المحدد على واجهة إنستغرام دون التأثير في رموز الأيقونات";
            case "App Font Source": return "مصدر خط التطبيق";
            case "Active: ": return "النشط: ";
            case "Import Custom App Font (.ttf / .otf)": return "استيراد خط تطبيق مخصص (.ttf / .otf)";
            case "Reset / Delete Custom App Font": return "إعادة ضبط / حذف خط التطبيق المخصص";
            case "Remove imported custom_font.ttf and revert to default typography": return "إزالة ملف custom_font.ttf المستورد والعودة إلى الخط الافتراضي";
            case "Enable Custom Story Fonts": return "تفعيل خطوط قصص مخصصة";
            case "Register custom fonts into Instagram Story & Reel text editor": return "إضافة الخطوط المخصصة إلى محرر نصوص قصص إنستغرام وريلز";
            case "Story Font Source": return "مصدر خط القصص";
            case "Active Source: ": return "المصدر النشط: ";
            case "Install Curated Story Font Packs / Import .ttf/.otf/.zip": return "تثبيت حزم خطوط قصص منتقاة / استيراد .ttf/.otf/.zip";
            case "Enable Custom Emoji Pack": return "تفعيل حزمة رموز تعبيرية مخصصة";
            case "Render selected Emoji font across Feed, Reels, Stories, Comments & DMs": return "عرض خط الرموز التعبيرية المحدد في الخلاصة وريلز والقصص والتعليقات والرسائل";
            case "Choose Emoji Pack": return "اختيار حزمة الرموز التعبيرية";
            case "Import Custom Emoji Font (.ttf / .otf)": return "استيراد خط رموز تعبيرية مخصص (.ttf / .otf)";
            case "Turn on all curated Boolean experiment flags in one tap": return "تفعيل جميع خيارات التجارب المنطقية المنتقاة بنقرة واحدة";
            case "Reset All Flags to Default": return "إعادة جميع الخيارات إلى الوضع الافتراضي";
            case "Clear all Boolean and Numeric flag overrides back to Default": return "إعادة جميع تعديلات الخيارات المنطقية والرقمية إلى الوضع الافتراضي";
            case "Apply all pending Recommended Flag changes immediately": return "تطبيق جميع تغييرات الخيارات الموصى بها والمعلقة فورًا";
            case "Search Initial Features": return "البحث في الميزات الأولية";
            case "Search by flag name, category, parameter, or description": return "البحث حسب اسم الخيار أو الفئة أو المعلمة أو الوصف";
            case "Filter by Category": return "التصفية حسب الفئة";
            case "Active Category: ": return "الفئة النشطة: ";
            case "Filter by Status / Risk": return "التصفية حسب الحالة / مستوى الخطورة";
            case "Active Status: ": return "الحالة النشطة: ";
            case "Apply Curated Preset": return "تطبيق إعداد منتقى";
            case "10 Safe & Category Presets (Recommended Safe, Media Quality, Reels, Stories, DM, Notes, UI)": return "10 إعدادات آمنة ومصنفة (آمن موصى به، جودة الوسائط، ريلز، القصص، الرسائل، الملاحظات، الواجهة)";
            case "Enable All Recommended Safe Flags": return "تفعيل جميع الخيارات الآمنة الموصى بها";
            case "Enable all LOW-risk verified Initial Features and resolve mutually exclusive conflicts": return "تفعيل جميع الميزات الأولية الموثقة منخفضة المخاطر وحل التعارضات المتبادلة";
            case "Clear all Initial Feature overrides back to clean defaults": return "إعادة جميع تعديلات الميزات الأولية إلى الإعدادات الافتراضية";
            case "Export Initial Features (.json)": return "تصدير الميزات الأولية (.json)";
            case "Save active Initial Features configuration to Download/xboyrex": return "حفظ إعدادات الميزات الأولية النشطة في Download/xboyrex";
            case "CACHE STATUS & MANUAL CLEANUP": return "حالة الذاكرة المؤقتة والتنظيف اليدوي";
            case "Current Cache Status": return "حالة الذاكرة المؤقتة الحالية";
            case "Clean Cache Now": return "تنظيف الذاكرة المؤقتة الآن";
            case "Safely purge image/video/reel/temp cache while preserving login session, downloads & preferences": return "حذف ذاكرة الصور والفيديو وريلز والملفات المؤقتة بأمان مع الحفاظ على جلسة الدخول والتنزيلات والتفضيلات";
            case "AUTOMATIC CACHE LIMIT": return "حد الذاكرة المؤقتة التلقائي";
            case "Enable Automatic Cache Cleaning": return "تفعيل التنظيف التلقائي للذاكرة المؤقتة";
            case "Automatically clean temporary media cache on app startup when cache exceeds the configured limit": return "تنظيف ذاكرة الوسائط المؤقتة تلقائيًا عند بدء التطبيق إذا تجاوزت الحد المحدد";
            case "Cache Size Limit Preset": return "الإعداد المسبق لحد حجم الذاكرة المؤقتة";
            case "Current Limit: ": return "الحد الحالي: ";
            case "Set Custom Cache Limit (50 MB – 20 GB)": return "تعيين حد مخصص للذاكرة المؤقتة (50 ميجابايت – 20 جيجابايت)";
            case "Enter an exact MB or GB cache ceiling": return "أدخل حدًا دقيقًا للذاكرة المؤقتة بالميجابايت أو الجيجابايت";
            case "Export active MetaConfig overrides to JSON": return "تصدير تعديلات MetaConfig النشطة إلى JSON";
            case "Search by flag name, category, parameter, or description (leave blank to show all):": return "ابحث حسب اسم الخيار أو الفئة أو المعلمة أو الوصف (اتركه فارغًا لعرض الكل):";
            case "Active Theme: ": return "السمة النشطة: ";
            case "System 1 — App Font (": return "النظام 1 — خط التطبيق (";
            case "System 2 — Story Fonts (": return "النظام 2 — خطوط القصص (";
            case "System 3 — Emoji Pack (": return "النظام 3 — حزمة الرموز التعبيرية (";
            case "Filter: \\\"": return "تصفية: \\\"";
            case " (6 Curated AMOLED & Glass Modes)": return " (6 أوضاع AMOLED وزجاجية منتقاة)";
            case " (Default, System Default, iOS San Francisco, Custom .ttf/.otf)": return " (الافتراضي، خط النظام، iOS San Francisco، مخصص .ttf/.otf)";
            case " (250 MB, 500 MB, 1 GB, 2 GB, 3 GB, 5 GB, Custom)": return " (250 ميجابايت، 500 ميجابايت، 1 جيجابايت، 2 جيجابايت، 3 جيجابايت، 5 جيجابايت، مخصص)";
            case "Custom Share Domain": return "نطاق المشاركة المخصص";
            case "Feed": return "الخلاصة";
            case "Story": return "القصة";
            case "Theme & Visual Appearance": return "السمة والمظهر المرئي";
            case "Creative Fonts for DMs": return "خطوط إبداعية للرسائل المباشرة";
            case "Send stylish Unicode font styles inside Direct Messages": return "إرسال نصوص مزخرفة باستخدام أنماط Unicode داخل الرسائل المباشرة";
            case "App Cache Cleaner & Auto-Limit": return "منظف ذاكرة التطبيق والحد التلقائي";
            case "Initial Features (72 Experimental Flags)": return "الميزات الأولية (72 خيارًا تجريبيًا)";
            case "Browse all 72 verified Instagram experimental flags across 10 categories with safe presets": return "استعراض جميع خيارات إنستغرام التجريبية الـ72 الموثقة ضمن 10 فئات مع إعدادات آمنة مسبقة";
            case "SYSTEM 1 — APP FONT (UI TYPOGRAPHY)": return "النظام 1 — خط التطبيق (خطوط الواجهة)";
            case "SYSTEM 2 — STORY FONTS (STORY & REEL TEXT)": return "النظام 2 — خطوط القصص (نصوص القصص وريلز)";
            case "Browse XBOYREX Story Font Pack": return "استعراض حزمة خطوط القصص XBOYREX";
            case "Preview individual Story Fonts, toggle specific fonts, or Select All / Deselect All": return "معاينة خطوط القصص، وتفعيل خطوط محددة، أو تحديد الكل / إلغاء تحديد الكل";
            case "SYSTEM 3 — EMOJI REPLACEMENT": return "النظام 3 — استبدال الرموز التعبيرية";
            case "FLAG CONTROLS & PRESETS": return "عناصر التحكم في الخيارات والإعدادات المسبقة";
            case "BOOLEAN EXPERIMENT FLAGS": return "خيارات التجارب المنطقية";
            case "NUMERIC & QUALITY OVERRIDES": return "تعديلات القيم الرقمية والجودة";
            case "SEARCH, FILTER & PRESETS (72 FLAGS)": return "البحث والتصفية والإعدادات المسبقة (72 خيارًا)";
            case " (System, iOS 17.4/18.4/26.4, JoyPixels, Twemoji, Custom)": return " (النظام، iOS 17.4/18.4/26.4، JoyPixels، Twemoji، مخصص)";
            default: return L10n.t(text);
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