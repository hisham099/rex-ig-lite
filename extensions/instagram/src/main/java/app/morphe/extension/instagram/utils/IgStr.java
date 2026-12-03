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