/*
 * Forked from:
 * https://github.com/xboyrex/rex-ig-lite/blob/1f1f81a29ffbe8468a41067b22c05a50283ef9c4/extensions/tiktok/src/main/java/app/morphe/extension/tiktok/settings/L10n.java
 * Copyright 2026 Hushfeed contributors (GPL-3.0).
 *
 * Modified for xboyrex (Facebook), 2026, and for xboyrex (Instagram), 2026: moved into the shared library so the settings
 * code there reads the same tables, the pseudo-locales en-XA and ar-XB, list joining and
 * capitalization in the text's own language, and numbers formatted the phone's way.
 */
package app.morphe.extension.suite.shared;

import android.content.Context;
import android.content.res.Resources;
import android.os.LocaleList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * xboyrex's own text in the language Instagram shows: the one picked in Instagram's own
 * settings, or the phone's when none was picked. It's read from the application's configuration,
 * so every string on a screen comes out in one language whichever context builds it.
 *
 * <p>The English string in the code is the lookup key. The translations are generated into
 * {@link L10nTranslations} from extensions/shared/library/src/main/l10n by scripts/gen-l10n.py,
 * so they travel in the extension's own code. xboyrex adds no resources to Instagram, and a
 * string resource would have to be merged into Instagram's resource table to be read.
 *
 * <p>A language with no table, or a string nobody translated yet, falls back to the English
 * text, so nothing here can leave a label empty. Nothing here changes Instagram's own language
 * either: the phone's languages are read, never set.
 *
 * <p>Android's two pseudo-locales work here as they do for resources. en-XA draws every string
 * accented, bracketed and about a third longer, and ar-XB draws it mirrored, right to left, so
 * a screen can be checked for clipped and truncated text without a translation. Both are
 * offered only with Developer options on.
 */
public final class L10n {
    /** A set of language tags and the answer they came to, so neither can go stale alone. */
    private static final class Table {
        final String key;
        final Map<String, String> translations;
        final String tag;

        Table(String key, Map<String, String> translations, String tag) {
            this.key = key;
            this.translations = translations;
            this.tag = tag;
        }
    }

    private static volatile Table cached;

    /** Explicit UI-language selection made by the extension settings, independent of Instagram's app locale. */
    private static volatile Locale localeOverride;

    /** Set the extension's selected text locale; null restores the host application's locale. */
    public static void setLocaleOverride(Locale locale) {
        localeOverride = locale;
        cached = null;
    }

    /** The tag of the accented pseudo-locale, en-XA, the way {@link #tags} writes it. */
    static final String ACCENTED = "en-rxa";

    /** The tag of the mirrored pseudo-locale, ar-XB. */
    static final String MIRRORED = "ar-rxb";

    /** A format placeholder, numbered or not, and a literal percent sign. Pseudo-locales leave both alone. */
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]");

    // Built from code points so no invisible character sits in this file.
    private static final String FIRST_STRONG_ISOLATE = String.valueOf((char) 0x2068);
    private static final String POP_DIRECTIONAL_ISOLATE = String.valueOf((char) 0x2069);
    private static final String RIGHT_TO_LEFT_MARK = String.valueOf((char) 0x200F);
    private static final String RIGHT_TO_LEFT_OVERRIDE = String.valueOf((char) 0x202E);
    private static final String POP_DIRECTIONAL_FORMATTING = String.valueOf((char) 0x202C);

    /** The accented letters en-XA draws for a to z and A to Z, the ones aapt2 uses. */
    private static final int[] ACCENTS = {
            0x00e5, 0x0253, 0x00e7, 0x00f0, 0x00e9, 0x0192, 0x011d, 0x0125, 0x00ee, 0x0135, 0x0137,
            0x013c, 0x1e3f, 0x00f1, 0x00f6, 0x00fe, 0x0051, 0x0155, 0x0161, 0x0163, 0x00fb, 0x0056,
            0x0175, 0x0445, 0x00fd, 0x017e,
            0x00c5, 0x03b2, 0x00c7, 0x00d0, 0x00c9, 0x0046, 0x011c, 0x0124, 0x00ce, 0x0134, 0x0136,
            0x013b, 0x1e3e, 0x00d1, 0x00d6, 0x00de, 0x0071, 0x0154, 0x0160, 0x0162, 0x00db, 0x03bd,
            0x0174, 0x00d7, 0x00dd, 0x017d,
    };

    /** The words en-XA pads a string with, so a label has to have room for a longer language. */
    private static final String[] PADDING = {
            "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven",
            "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen",
            "nineteen", "twenty",
    };

    private L10n() {
    }

    /** {@code english} in the phone's language, read from the context the extension was given. */
    public static String t(String english) {
        return t(context(), english);
    }

    /** Text that may be anything: only plain strings are looked up, styled text passes through. */
    public static CharSequence t(Context context, CharSequence text) {
        return text instanceof String ? t(context, (String) text) : text;
    }

    public static String t(Context context, String english) {
        if (english == null || english.isEmpty()) {
            return english;
        }
        return lookUp(tags(context), english);
    }

    /** {@link String#format} over the translated form of {@code english}. */
    public static String f(String english, Object... args) {
        return f(context(), english, args);
    }

    public static String f(Context context, String english, Object... args) {
        return format(context, t(context, english), english, args);
    }

    /**
     * A count and its noun, in the phone's language, chosen by that language's plural rule.
     *
     * <p>{@code one} is the English for exactly one ("1 result") and {@code other} the English
     * for the rest ("%1$d results"); both are keys. Which one a count takes is the language's
     * decision, not {@code count == 1}: Indonesian has no "one" form and takes the other row for
     * 1, and a language with more forms than English (Polish, Russian, Arabic) keeps its extra
     * forms as rows keyed {@code other + "|" + category}, where the category is the CLDR name
     * ("few", "many", "zero", "two"). A table with no such row falls back to its other form.
     */
    public static String quantity(Context context, long count, String one, String other) {
        return quantity(context, count, one, other, new Object[]{count});
    }

    /** {@link #quantity(Context, long, String, String, Object...)} with the extension's context. */
    public static String quantity(long count, String one, String other, Object... args) {
        return quantity(context(), count, one, other, args);
    }

    /**
     * As above, with the values both forms are formatted from. Both keys number their
     * placeholders the same way, so the one form simply leaves the count unused.
     */
    public static String quantity(Context context, long count, String one, String other, Object... args) {
        List<String> tags = tags(context);
        String category = pluralCategory(context, count);
        String english = "one".equals(category) ? one : other;
        String row = pseudo(tags.get(0)) ? pseudolocalize(tags.get(0), english)
                : pluralRow(category, one, other, tableFor(tags).translations);
        return format(context, row, english, args);
    }

    /**
     * The row a category takes: the one form's translation for "one", a {@code |category} row
     * for a form English does not have, and the other form's translation for everything else.
     * English itself when the table has no row. Kept apart from the phone so a table with more
     * forms than any shipped language can be checked without one.
     */
    static String pluralRow(String category, String one, String other, Map<String, String> table) {
        if ("one".equals(category)) {
            return rowOrKey(table, one);
        }
        if (!"other".equals(category) && table != null) {
            String variant = table.get(other + "|" + category);
            if (variant != null && !variant.isEmpty()) return variant;
        }
        return rowOrKey(table, other);
    }

    private static String rowOrKey(Map<String, String> table, String key) {
        String translated = table == null ? null : table.get(key);
        return translated == null || translated.isEmpty() ? key : translated;
    }

    /**
     * The plural category {@code count} takes in the language the text comes out in. Read from
     * the phone's first language instead, a French phone reading English called 0 "one", as
     * French does, and got the English singular for no items.
     */
    static String pluralCategory(Context context, long count) {
        Locale locale = textLocale(context);
        try {
            return android.icu.text.PluralRules.forLocale(locale).select(count);
        } catch (Throwable ignored) {
            // ICU with no rules for the language: the two English forms.
            return count == 1 ? "one" : "other";
        }
    }

    /**
     * Numbers the way the phone writes them, in whichever language the text came out in: a
     * phone set to French reads "4,2 MB" inside an English sentence, as it would in any app
     * with no French. A translation that fails to format falls back to the English.
     */
    private static String format(Context context, String translated, String english, Object... args) {
        try {
            return String.format(locale(context), translated, args);
        } catch (Throwable ignored) {
            return String.format(Locale.ROOT, english, args);
        }
    }

    /**
     * Text from outside our tables (a version, a folder, a file name) set inside a sentence.
     *
     * <p>Wrapped in Unicode's first-strong isolate so that a right-to-left sentence keeps a
     * version number or a path in the order it was written, and so that such a value doesn't
     * bend the words around it. A screen reader doesn't voice the marks.
     *
     * <p>The isolate is also what diagnostics leave out of a report, so a private name (a chat's,
     * a creator's) goes through here too. The text's own isolate marks are taken out and each
     * line break becomes a space: a mark of its own could close the isolate early, and a break
     * would end the line, and either way the rest of the name fell outside what the report leaves
     * out (audit 2026-10-12).
     */
    public static String isolate(CharSequence text) {
        if (text == null || text.length() == 0) return "";
        return FIRST_STRONG_ISOLATE + contained(text) + POP_DIRECTIONAL_ISOLATE;
    }

    /** [text] with no isolate mark of its own and its line breaks as spaces. */
    private static String contained(CharSequence text) {
        StringBuilder out = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean mark = c >= 0x2066 && c <= 0x2069;
            boolean lineBreak = c == '\n' || c == '\r' || c == 0x85 || c == 0x2028 || c == 0x2029;
            if (!mark && !lineBreak) {
                if (out != null) out.append(c);
                continue;
            }
            if (out == null) out = new StringBuilder(text.length()).append(text, 0, i);
            if (lineBreak) out.append(' ');
        }
        return out == null ? text.toString() : out.toString();
    }

    /** {@link #join(Context, List)} with the extension's context. */
    public static String join(List<? extends CharSequence> items) {
        return join(context(), items);
    }

    /**
     * "a", "a and b", "a, b, and c", in the language the text came out in. Joined with the
     * phone's language instead, a French phone with no French table would read "a, b et c"
     * inside an English sentence.
     */
    public static String join(Context context, List<? extends CharSequence> items) {
        if (items.isEmpty()) return "";
        if (items.size() == 1) return items.get(0).toString();
        String first = tags(context).get(0);
        if (pseudo(first)) {
            // A pseudo-locale draws the "and" as it draws every other word, so a screen check
            // can tell English left outside the catalog from the words that went through it.
            return joinWith(items, ACCENTED.equals(first) ? accent("and") : mirror("and"));
        }
        try {
            return android.icu.text.ListFormatter.getInstance(textLocale(context)).format(items);
        } catch (Throwable ignored) {
            return joinWith(items, "and");
        }
    }

    /** "a, b and c" with [and] between the last two. */
    private static String joinWith(List<? extends CharSequence> items, String and) {
        StringBuilder joined = new StringBuilder();
        for (int index = 0; index < items.size(); index++) {
            if (index > 0) joined.append(index == items.size() - 1 ? " " + and + " " : ", ");
            joined.append(items.get(index));
        }
        return joined.toString();
    }

    /** {@link #capitalize(Context, String)} with the extension's context. */
    public static String capitalize(String text) {
        return capitalize(context(), text);
    }

    /** {@code text} with its first letter raised the way the text's language does it. */
    public static String capitalize(Context context, String text) {
        if (text == null || text.isEmpty()) return text;
        // The first letter, past a quotation mark, a bracket or an isolate mark in front of it.
        int at = 0;
        while (at < text.length() && !Character.isLetter(text.codePointAt(at))) {
            at += Character.charCount(text.codePointAt(at));
        }
        if (at >= text.length()) return text;
        int end = at + Character.charCount(text.codePointAt(at));
        // Turkish raises i to a dotted capital, which Character.toUpperCase can't know.
        return text.substring(0, at) + text.substring(at, end).toUpperCase(textLocale(context)) + text.substring(end);
    }

    /** {@link #locale(Context)} with the extension's context. */
    public static Locale locale() {
        return locale(context());
    }

    /** The first language Instagram runs in, or the default when there is no context to ask. */
    public static Locale locale(Context context) {
        return locales(context).get(0);
    }

    /**
     * The language the text comes out in: the one whose table answers, or English when none
     * does. Pseudo-locales are English underneath.
     */
    public static Locale textLocale(Context context) {
        List<String> tags = tags(context);
        if (pseudo(tags.get(0))) return Locale.ENGLISH;
        String tag = tableFor(tags).tag;
        if (tag == null) return Locale.ENGLISH;
        int region = tag.indexOf("-r");
        return region < 0 ? new Locale(tag) : new Locale(tag.substring(0, region), tag.substring(region + 2));
    }

    /**
     * Every tag worth trying, in the order the phone asks for them, each one most specific
     * first, so a table for "pt-rbr" wins over one for "pt". Android resolves a string
     * resource against the whole language list rather than the first entry alone, and reading
     * the table by hand has to do the same or a second choice language never shows.
     */
    static List<String> tags(Context context) {
        List<String> tags = new ArrayList<>(4);
        for (Locale locale : locales(context)) {
            String language = locale.getLanguage().toLowerCase(Locale.ROOT);
            if (language.isEmpty()) {
                continue;
            }
            // A second region of a language already listed still counts: with Portugal's
            // Portuguese first and Brazil's second, the Brazilian table is the one that answers.
            String country = locale.getCountry();
            if (language.equals("zh")) {
                String script = locale.getScript();
                boolean traditionalRegion = country.equalsIgnoreCase("TW") || country.equalsIgnoreCase("HK")
                        || country.equalsIgnoreCase("MO");
                // An explicit script wins over the region: zh-Hant-CN is Traditional, while
                // zh-Hans-TW must not pick Taiwan's table. Bare zh, CN and SG fall to the "zh"
                // table below, which is Simplified.
                if (script.equalsIgnoreCase("Hant") || (script.isEmpty() && traditionalRegion)) {
                    if (!tags.contains("zh-rtw")) tags.add("zh-rtw");
                } else if (script.equalsIgnoreCase("Hans")) {
                    if (!tags.contains(language)) tags.add(language);
                    continue;
                }
            }
            if (country != null && !country.isEmpty()) {
                String regional = language + "-r" + country.toLowerCase(Locale.ROOT);
                if (!tags.contains(regional)) tags.add(regional);
            }
            if (!tags.contains(language)) tags.add(language);
        }
        if (tags.isEmpty()) {
            tags.add(Locale.getDefault().getLanguage().toLowerCase(Locale.ROOT));
        }
        return tags;
    }

    /**
     * The context the extension was given, read without {@link Utils#getContext()}, which logs an
     * error while there is none. A toast or a label may be built that early.
     */
    private static Context context() {
        return Utils.context;
    }

    /**
     * The languages Instagram runs in, from the application's configuration whichever context
     * asks, or the default when there is no context to ask. Instagram sets its own language on
     * the application once it has started, and an activity's or a dialog's context can carry
     * another one. Read from each caller's own context, a Back label built from the activity
     * and a title built from the application came out in two languages on one screen.
     */
    private static List<Locale> locales(Context context) {
        Locale override = localeOverride;
        if (override != null) {
            return Collections.singletonList(override);
        }
        try {
            Context application = context == null ? null : context.getApplicationContext();
            Context source = application != null ? application : context;
            Resources resources = source == null ? null : source.getResources();
            if (resources != null) {
                LocaleList list = resources.getConfiguration().getLocales();
                List<Locale> found = new ArrayList<>(list.size());
                for (int index = 0; index < list.size(); index++) {
                    found.add(list.get(index));
                }
                if (!found.isEmpty()) {
                    return found;
                }
            }
        } catch (Throwable ignored) {
            // No context yet, or none with resources: the default locale still answers.
        }
        return Collections.singletonList(Locale.getDefault());
    }

    /** The phone's first choice decides: a pseudo-locale second in the list is never reached. */

    /** Arabic strings for InstaRex's own settings UI. */
    private static String arabic(String english) {
        switch (english) {
            case "Version %1$s for Instagram %2$s": return "الإصدار %1$s لإنستغرام %2$s";
            case "Privacy": return "الخصوصية";
            case "Content": return "المحتوى";
            case "Media and storage": return "الوسائط والتخزين";
            case "Look": return "المظهر";
            case "App": return "التطبيق";
            case "Ghost mode": return "وضع التخفي";
            case "Ghost Mode": return "وضع التخفي";
            case "Notification": return "الإشعارات";
            case "Gestures": return "الإيماءات";
            case "Feed and Stories": return "الخلاصة والقصص";
            case "Ads and privacy": return "الإعلانات والخصوصية";
            case "Hide ads": return "إخفاء الإعلانات";
            case "Hide Instagram Plus prompts": return "إخفاء عروض إنستغرام بلس";
            case "Sanitize sharing links": return "تنظيف روابط المشاركة";
            case "Open links in external browser": return "فتح الروابط في متصفح خارجي";
            case "Spoof location": return "تغيير الموقع الظاهري";
            case "App-only proxy": return "وكيل للتطبيق فقط";
            case "Skip the contacts and location popups": return "تخطي نوافذ جهات الاتصال والموقع";
            case "Skip the ad data reminder": return "تخطي تذكير بيانات الإعلانات";
            case "Keep photo locations from Instagram": return "منع إنستغرام من معرفة مواقع الصور";
            case "Hide ads and share less with Instagram.": return "إخفاء الإعلانات وتقليل مشاركة بياناتك مع إنستغرام.";
            case "Hide seen, typing, story views, screenshots & live presence": return "إخفاء مشاهدة الرسائل والكتابة والقصص ولقطات الشاشة وحالة النشاط";
            case "DND Mode, Push Notification Center & hidden chat mute": return "وضع عدم الإزعاج ومركز إشعارات الدفع وكتم المحادثات المخفية";
            case "Double-tap like controls, swipe navigation, long-press options & zoom": return "التحكم بالإعجاب بالنقر المزدوج والتنقل بالسحب وخيارات الضغط المطوّل والتكبير";
            case "Video & Story playback, 60fps high quality": return "تشغيل الفيديو والقصص بجودة عالية ومعدل 60 إطارًا في الثانية";
            case "Ghost mode partly changed. Check xboyrex settings.": return "تم تغيير بعض خيارات وضع التخفي. تحقق من إعدادات xboyrex.";
            case "Ghost mode is on, and so is each of its switches.": return "وضع التخفي مفعّل وجميع مفاتيحه مفعّلة.";
            case "Ghost mode is off, and so is each of its switches.": return "وضع التخفي متوقف وجميع مفاتيحه متوقفة.";
            case "Takes Instagram's offers to try Plus out of chats, stories and menus. Nothing that comes with Plus is turned on.": return "يزيل عروض تجربة بلس من المحادثات والقصص والقوائم. ولا يفعّل أي ميزة من ميزات بلس.";
            case "Hides sponsored posts, reels, stories and the ad in comments. No empty gap is left where an ad would have been.": return "يخفي المنشورات والمقاطع والقصص الدعائية والإعلانات في التعليقات، دون ترك فراغ مكان الإعلان.";
            case "Removes tracking tags from links you copy or share, and opens bio links without Instagram's click tracker. The link still opens the same post, reel or profile.": return "يزيل رموز التتبع من الروابط التي تنسخها أو تشاركها، ويفتح روابط النبذة دون متعقب نقرات إنستغرام. ويظل الرابط يفتح المنشور أو المقطع أو الملف الشخصي نفسه.";
            case "Web links you tap open in your usual browser, without Instagram's click tracker. Ads and Meta's own sites (Instagram, Facebook, Messenger, Threads) still open in the app.": return "تُفتح روابط الويب في متصفحك المعتاد دون متعقب نقرات إنستغرام. وتظل الإعلانات ومواقع Meta (إنستغرام وفيسبوك وماسنجر وثريدز) تفتح داخل التطبيق.";
            case "Tells Instagram your phone is at the place set below, for the location sticker, nearby places and maps. Photos keep their own places.": return "يُظهر لإنستغرام أن هاتفك موجود في الموقع المحدد أدناه، لاستخدامه في ملصق الموقع والأماكن القريبة والخرائط. وتحتفظ الصور بمواقعها الأصلية.";
            case "Sends Instagram through the HTTP proxy set below. Other apps and your phone's own settings aren't changed.": return "يمرر اتصال إنستغرام عبر وكيل HTTP المحدد أدناه، دون تغيير إعدادات الهاتف أو التطبيقات الأخرى.";
            case "The screens asking you to sync your contacts and turn on location services stop opening each time Instagram starts. Nothing else is skipped.": return "يمنع ظهور الشاشات التي تطلب مزامنة جهات الاتصال وتفعيل خدمات الموقع عند كل تشغيل لإنستغرام. ولا يتم تخطي أي شيء آخر.";
            case "Instagram's reminder to review whether it can process your data for ads stops opening by itself. Your ad choice doesn't change, and nothing is answered for you.": return "يمنع ظهور تذكير إنستغرام بمراجعة استخدام بياناتك للإعلانات تلقائيًا. ولا يغيّر اختيارك الإعلاني أو يجيب نيابةً عنك.";
            case "Instagram can't read where the photos and videos in your gallery were taken.": return "يمنع إنستغرام من معرفة المواقع التي التُقطت فيها الصور ومقاطع الفيديو في معرضك.";
            case "Quick Access": return "الوصول السريع";
            case "Settings": return "الإعدادات";
            case "Features": return "الميزات";
            case "Developer Options": return "خيارات المطوّر";
            case "Restart App": return "إعادة تشغيل التطبيق";
            case "Activity & Watch History": return "سجل النشاط والمشاهدة";
            case "Saved Copies (Bios, Captions & Profiles)": return "النسخ المحفوظة (النُبذ والتعليقات والملفات الشخصية)";
            case "Deleted Messages": return "الرسائل المحذوفة";
            case "Long Video Splitter": return "تقسيم مقاطع الفيديو الطويلة";
            case "Color Mode (Rex Cyan AMOLED)": return "وضع الألوان (Rex Cyan AMOLED)";
            case "Apply InstaRex Pro Config V6": return "تطبيق إعداد InstaRex Pro V6";
            case "Ghost Mode: (Disabled)": return "وضع التخفي: (معطّل)";
            case "DND Mode: (Disabled)": return "وضع عدم الإزعاج: (معطّل)";
            case "Select Language": return "اختيار اللغة";
            case "Cancel": return "إلغاء";
            case "Translators": return "المترجمون";
            case "Hide Suggested Content": return "إخفاء المحتوى المقترح";
            case "Link Sanitizer": return "تنظيف الروابط";
            case "App Lock": return "قفل التطبيق";
            case "Disabled": return "معطّل";
            case "Enabled": return "مفعّل";
            case "On": return "تشغيل";
            case "Off": return "إيقاف";
            case "Save": return "حفظ";
            case "Reset": return "إعادة ضبط";
            case "Search": return "بحث";
            case "Done": return "تم";
            case "Back": return "رجوع";
            case "About": return "حول";
            case "Downloads": return "التنزيلات";
            case "Messages": return "الرسائل";
            case "Comments": return "التعليقات";
            case "Stories": return "القصص";
            case "Reels": return "ريلز";
            case "Playback": return "التشغيل";
            case "Profiles": return "الملفات الشخصية";
            case "Sharing": return "المشاركة";
            case "Storage": return "التخزين";
            case "Updates": return "التحديثات";
            case "Backup": return "النسخ الاحتياطي";
            case "Battery": return "البطارية";
            case "Explore": return "استكشاف";
            case "Feed": return "الخلاصة";
            case "Layout": return "التخطيط";
            case "Notifications": return "الإشعارات";
            case "Pause": return "إيقاف مؤقت";
            case "Viewing history": return "سجل المشاهدة";
            case "Tab bar": return "شريط علامات التبويب";
            case "Hide Typing in DM": return "إخفاء مؤشر الكتابة في الرسائل";
            case "Hide typing indicator while chatting": return "إخفاء مؤشر الكتابة أثناء المحادثة";
            case "Hide View Stories": return "إخفاء مشاهدة القصص";
            case "Hide your name from story viewers": return "إخفاء اسمك من قائمة مشاهدي القصص";
            case "Hide Live Viewing": return "إخفاء مشاهدة البث المباشر";
            case "Hide your name when watching live videos": return "إخفاء اسمك عند مشاهدة البث المباشر";
            case "Hide View Once Seen": return "مشاهدة الصور ومقاطع الفيديو لمرة واحدة دون إظهار أنك شاهدتها";
            case "Open ephemeral photos and videos without marking them as viewed": return "فتح الصور ومقاطع الفيديو المؤقتة دون تسجيلها كمشاهدة";
            case "Hide Screenshot": return "إخفاء التقاط الشاشة";
            case "Prevent others from detecting screenshots": return "منع الآخرين من اكتشاف لقطات الشاشة";
            case "Unlimited Replays on View Once": return "إعادة مشاهدة الوسائط لمرة واحدة بلا حدود";
            case "Ghost Mode Controls": return "عناصر التحكم في وضع التخفي";
            case "Enable ghost mode to hide your activity from others": return "فعّل وضع التخفي لإخفاء نشاطك عن الآخرين";
            case "Push Notification Controls": return "إعدادات إشعارات الدفع";
            case "Do Not Disturb (DND Mode)": return "وضع عدم الإزعاج";
            case "Silence all incoming Instagram push notifications globally": return "كتم جميع إشعارات إنستغرام الواردة";
            case "Notification Center": return "مركز الإشعارات";
            case "Choose which notification types (DM, Story, Reels, Likes, Live) are allowed": return "اختر أنواع الإشعارات المسموح بها (الرسائل والقصص وريلز والإعجابات والبث المباشر)";
            case "Hidden Chats & Inbox": return "المحادثات المخفية وصندوق الوارد";
            case "Mute Notifications for Hidden Chats": return "كتم إشعارات المحادثات المخفية";
            case "Suppress push notifications and unread badges for hidden DM threads": return "إيقاف إشعارات الدفع وشارات الرسائل غير المقروءة للمحادثات المخفية";
            case "Protect Notifications with Inbox Lock": return "حماية الإشعارات بقفل صندوق الوارد";
            case "Require biometric / device authentication when opening locked DM notifications": return "طلب التحقق بالبصمة أو قفل الجهاز عند فتح إشعارات الرسائل المقفلة";
            case "Ad Blocker & Sponsored Content": return "حظر الإعلانات والمحتوى المدفوع";
            case "Disable All Ads": return "تعطيل جميع الإعلانات";
            case "Block sponsored posts, story ads, and promotional injections across Instagram": return "حظر المنشورات الدعائية وإعلانات القصص والمحتوى الترويجي في إنستغرام";
            case "Hide Reels & Stories Ad Pods": return "إخفاء مجموعات إعلانات ريلز والقصص";
            case "Strip multi-ad pod chains and sponsored commercial reels": return "إزالة سلاسل الإعلانات المتتابعة ومقاطع ريلز التجارية المدفوعة";
            case "Remove 'Suggested for you' posts, reels, and account carousels from Feed": return "إزالة منشورات ومقاطع وحسابات «مقترح لك» من الخلاصة";
            case "Disable Analytics & Telemetry": return "تعطيل التحليلات وبيانات الاستخدام";
            case "Block background analytics logging and crash telemetry uploads": return "منع تسجيل التحليلات في الخلفية وإرسال بيانات تقارير الأعطال";
            case "Link Privacy & External Browser": return "خصوصية الروابط والمتصفح الخارجي";
            case "Post, Comment & DM Enhancements": return "تحسينات المنشورات والتعليقات والرسائل";
            case "Enable InstaRex Options on Posts": return "إظهار خيارات InstaRex على المنشورات";
            case "Add InstaRex Options to post menus and UFI bar beside Save": return "إضافة خيارات InstaRex إلى قوائم المنشورات والشريط بجانب زر الحفظ";
            case "Disable Feed 'Download' Icon": return "إخفاء أيقونة التنزيل في الخلاصة";
            case "Hide the direct Download icon on Home feed posts while keeping InstaRex Options active": return "إخفاء أيقونة التنزيل المباشر في منشورات الخلاصة مع إبقاء خيارات InstaRex مفعّلة";
            case "Disable Feed 'InstaRex Options' Icon": return "إخفاء أيقونة خيارات InstaRex في الخلاصة";
            case "Hide the hexagon Options icon on Home feed posts while keeping the Download icon active": return "إخفاء أيقونة الخيارات السداسية في منشورات الخلاصة مع إبقاء أيقونة التنزيل مفعّلة";
            case "Copy Comment Button": return "زر نسخ التعليق";
            case "Add a 1-tap Copy button under every comment in the comment sheet": return "إضافة زر نسخ بنقرة واحدة أسفل كل تعليق في نافذة التعليقات";
            case "Remove Bottom Space": return "إزالة المساحة السفلية";
            case "Repost With Caption in WhatsApp": return "إعادة النشر مع التعليق في واتساب";
            case "Attach post caption automatically when reposting media to WhatsApp": return "إرفاق تعليق المنشور تلقائياً عند إعادة مشاركة الوسائط إلى واتساب";
            case "Disable Comments Options": return "تعطيل خيارات التعليقات";
            case "Hide comment action buttons under posts and reels": return "إخفاء أزرار إجراءات التعليقات أسفل المنشورات ومقاطع ريلز";
            case "Import Initial Features (.json)": return "استيراد الميزات الأولية (.json)";
            case "Restore Initial Features overrides from a JSON file": return "استعادة تخصيصات الميزات الأولية من ملف JSON";
            case "Restart InstaRex Now": return "إعادة تشغيل InstaRex الآن";
            case "Relaunch app cleanly to activate cold-boot MobileConfig & Initial Features": return "إعادة تشغيل التطبيق بشكل كامل لتفعيل إعدادات MobileConfig والميزات الأولية عند بدء التشغيل";
            case "Reels & Playback": return "ريلز والتشغيل";
            case "Reels Hands-Free • #1 Mode": return "التشغيل دون استخدام اليدين في ريلز • الوضع الأول";
            case "Flag: reels android hands free mode": return "المعرّف: وضع التشغيل دون استخدام اليدين في ريلز على أندرويد";
            case "Hands-free auto-advance and gesture playback controls in Reels viewer": return "الانتقال التلقائي وعناصر التحكم بالإيماءات أثناء مشاهدة ريلز";
            case "Default (Rec: ENABLE)": return "الافتراضي (موصى به: تفعيل)";
            case "Supported": return "مدعوم";
            case "Experimental Features": return "الميزات التجريبية";
            case "Experimental features": return "ميزات تجريبية";
            case "72 experimental options in Instagram across 10 categories with safe presets": return "72 خياراً تجريبياً في إنستغرام موزعة على 10 فئات مع إعدادات مسبقة آمنة";
            case "Dark Mode: (Disabled)": return "الوضع الداكن: (معطّل)";
            case "Arabic": return "العربية";
            case "English": return "الإنجليزية";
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
            case "Search settings": return "البحث في الإعدادات";
            case "No matching settings": return "لا توجد إعدادات مطابقة";
            case "Try another word. Settings only appear for patches included in this install.": return "جرّب كلمة أخرى. لا تظهر إلا إعدادات الرقع المضمّنة في هذا التثبيت.";
            case "Report a problem": return "الإبلاغ عن مشكلة";
            case "Opens a GitHub report with your versions and settings filled in. Add what happened.": return "يفتح بلاغاً على GitHub يتضمن إصداراتك وإعداداتك. أضف وصفاً لما حدث.";
            case "Support xboyrex": return "دعم xboyrex";
            case "Show all settings as a list": return "عرض جميع الإعدادات في قائمة";
            case "Show settings by category": return "عرض الإعدادات حسب الفئة";
            case "Show categories as rows": return "عرض الفئات كصفوف";
            case "Show categories as a grid": return "عرض الفئات كشبكة";
            case "These settings are locked. Ask to unlock first.": return "هذه الإعدادات مقفلة. اطلب فتح القفل أولاً.";
            case "xboyrex settings are locked": return "إعدادات xboyrex مقفلة";
            case "Couldn't finish that change. Showing what's saved.": return "تعذّر إكمال هذا التغيير. يتم عرض الإعدادات المحفوظة.";
            case "Choose a folder": return "اختيار مجلد";
            case "Use Movies and Pictures": return "استخدام مجلدي Movies وPictures";
            case "Stop using the folder you picked. Saves go back to Movies and Pictures.": return "إيقاف استخدام المجلد المحدد. ستعود الملفات المحفوظة إلى Movies وPictures.";
            case "Saves go to Movies and Pictures again.": return "ستُحفظ الملفات في Movies وPictures مجدداً.";
            case "Custom app icon": return "أيقونة تطبيق مخصصة";
            case "Pick a picture, frame it and add it to your home screen as a shortcut to Instagram.": return "اختر صورة واقتصصها ثم أضفها إلى الشاشة الرئيسية كاختصار لإنستغرام.";
            case "Home header picture": return "صورة رأس الصفحة الرئيسية";
            case "Remove the header picture": return "إزالة صورة الرأس";
            case "The top of Home goes back to your header text, or to Instagram's logo.": return "سيعود أعلى الصفحة الرئيسية إلى نص الرأس أو شعار إنستغرام.";
            case "Pick a picture to show at the top of Home, in place of Instagram's logo or your text.": return "اختر صورة لعرضها أعلى الصفحة الرئيسية بدلاً من شعار إنستغرام أو النص.";
            case "Header picture set.": return "تم تعيين صورة الرأس.";
            case "Header picture removed.": return "تمت إزالة صورة الرأس.";
            case "That isn't a picture.": return "هذا الملف ليس صورة.";
            case "That picture is over %1$d MB.": return "حجم الصورة يتجاوز %1$d ميغابايت.";
            case "Couldn't save the picture.": return "تعذّر حفظ الصورة.";
            case "Couldn't read that picture.": return "تعذّرت قراءة الصورة.";
            case "Exporting xboyrex settings...": return "جارٍ تصدير إعدادات xboyrex...";
            case "Couldn't export xboyrex settings. Try another file.": return "تعذّر تصدير إعدادات xboyrex. جرّب ملفاً آخر.";
            case "xboyrex settings exported.": return "تم تصدير إعدادات xboyrex.";
            case "Undo has expired.": return "انتهت مهلة التراجع.";
            case "Restart Instagram to apply these choices.": return "أعد تشغيل إنستغرام لتطبيق هذه الخيارات.";
            case "Couldn't save the settings. The previous values were restored.": return "تعذّر حفظ الإعدادات. تمت استعادة القيم السابقة.";
            case "Settings restored.": return "تمت استعادة الإعدادات.";
            case "Restored %1$d settings. Kept %2$d newer choices.": return "تمت استعادة %1$d إعداداً مع الإبقاء على %2$d من الخيارات الأحدث.";
            case "Imported %1$d settings.": return "تم استيراد %1$d إعداد.";
            case "Imported %1$d settings. Skipped %2$d that this version doesn't know.": return "تم استيراد %1$d إعداد وتجاوز %2$d لا يعرفها هذا الإصدار.";
            case "Saved profiles added: %d.": return "الملفات الشخصية المحفوظة التي أُضيفت: %d.";
            case "Clear remembered positions": return "مسح مواضع المشاهدة المحفوظة";
            case "Updating remembered positions...": return "جارٍ تحديث مواضع المشاهدة المحفوظة...";
            case "Undo cleared positions": return "التراجع عن مسح المواضع";
            case "Remembered playback positions restored.": return "تمت استعادة مواضع التشغيل المحفوظة.";
            case "You cleared the remembered playback positions.": return "لقد مسحت مواضع التشغيل المحفوظة.";
            case "Couldn't update remembered playback positions.": return "تعذّر تحديث مواضع التشغيل المحفوظة.";
            case "xboyrex is on": return "xboyrex مفعّل";
            case "xboyrex is paused": return "تم إيقاف xboyrex مؤقتاً";
            case "Before you sign in": return "قبل تسجيل الدخول";
            case "Tap to hide this.": return "اضغط لإخفاء هذا.";
            case "xboyrex pauses when Instagram restarts.": return "يتوقف xboyrex مؤقتاً عند إعادة تشغيل إنستغرام.";
            case "Tap to turn it back on.": return "اضغط لإعادة تفعيله.";
            case "xboyrex turns back on when Instagram restarts.": return "سيُعاد تفعيل xboyrex عند إعادة تشغيل إنستغرام.";
            case "Still saving or exporting. Restart once it's done.": return "لا تزال عملية الحفظ أو التصدير جارية. أعد التشغيل بعد اكتمالها.";
            case "Lock again": return "إعادة القفل";
            case "Unlock with": return "إلغاء القفل باستخدام";
            case "Phone lock": return "قفل الهاتف";
            case "xboyrex PIN": return "رمز PIN الخاص بـ xboyrex";
            case "Fingerprint or face only": return "البصمة أو الوجه فقط";
            case "Add a fingerprint or face in your phone's settings first.": return "أضف بصمة أو ميزة التعرف على الوجه من إعدادات الهاتف أولاً.";
            case "This phone has no fingerprint or face unlock to use.": return "هذا الهاتف لا يدعم فتح القفل بالبصمة أو الوجه.";
            case "Set or change the 4 to 8 digit PIN. It stays on this phone and isn't in a backup.": return "عيّن رمز PIN من 4 إلى 8 أرقام أو غيّره. يبقى على هذا الهاتف ولا يُضمّن في النسخة الاحتياطية.";
            case "PIN saved.": return "تم حفظ رمز PIN.";
            case "After 1 minute": return "بعد دقيقة واحدة";
            case "After 5 minutes": return "بعد 5 دقائق";
            case "After 15 minutes": return "بعد 15 دقيقة";
            case "After 1 hour": return "بعد ساعة واحدة";
            case "Right away": return "فوراً";
            case "Locked chats": return "المحادثات المقفلة";
            case "Hidden chats": return "المحادثات المخفية";
            case "Pinned chats": return "المحادثات المثبتة";
            case "Hidden accounts": return "الحسابات المخفية";
            case "Hidden sounds": return "الأصوات المخفية";
            case "Your story fonts": return "خطوط قصصك";
            case "Add a font file": return "إضافة ملف خط";
            case "Username": return "اسم المستخدم";
            case "Hide their posts": return "إخفاء منشوراتهم";
            case "Up to 30 letters, numbers, dots and underscores": return "حتى 30 حرفاً أو رقماً أو نقطة أو شرطة سفلية";
            case "Download quality": return "جودة التنزيل";
            case "Playback quality": return "جودة التشغيل";
            case "Data saver": return "توفير البيانات";
            case "Highest": return "أعلى جودة";
            case "Auto": return "تلقائي";
            case "Best": return "الأفضل";
            case "Smallest": return "أصغر حجم";
            case "Only on mobile data": return "على بيانات الهاتف فقط";
            case "Everywhere": return "في كل مكان";
            case "Only in Reels": return "في ريلز فقط";
            case "Everywhere but Reels": return "في كل مكان باستثناء ريلز";
            case "Stories, posts and reels": return "القصص والمنشورات وريلز";
            case "Stories only": return "القصص فقط";
            case "Burn-in guard": return "الحماية من احتراق الشاشة";
            case "Dim when idle": return "تعتيم عند الخمول";
            case "Dim when idle and shift": return "تعتيم وتحريك عند الخمول";
            case "Never": return "أبداً";
            case "At once": return "فوراً";
            case "Slow": return "بطيء";
            case "Fast": return "سريع";
            case "Medium": return "متوسط";
            case "Large": return "كبير";
            case "Small": return "صغير";
            case "Standard": return "قياسي";
            case "Compact": return "مضغوط";
            case "Tall": return "طويل";
            case "Purple": return "بنفسجي";
            case "Pink": return "وردي";
            case "Red": return "أحمر";
            case "Orange": return "برتقالي";
            case "Green": return "أخضر";
            case "Teal": return "أزرق مخضر";
            case "Dusk blue": return "أزرق الغسق";
            case "Pine": return "أخضر الصنوبر";
            case "Slate": return "رمادي أردوازي";
            case "Material You": return "Material You";
            case "Custom": return "مخصص";
            case "Instagram blue": return "أزرق إنستغرام";
            case "Mute": return "كتم الصوت";
            case "Keep playing": return "متابعة التشغيل";
            case "Time left": return "الوقت المتبقي";
            case "Time posted": return "وقت النشر";
            case "Date and time": return "التاريخ والوقت";
            case "Home": return "الرئيسية";
            case "Profile": return "الملف الشخصي";
            case "Create (+)": return "إنشاء (+)";
            case "Camera": return "الكاميرا";
            case "Activity": return "النشاط";
            case "Creator tools": return "أدوات المنشئ";
            case "Custom tab": return "علامة تبويب مخصصة";
            case "Download": return "تنزيل";
            case "OK": return "حسناً";
            case "Show all": return "عرض الكل";
            case "Gallery": return "المعرض";
            case "Stickers": return "الملصقات";
            case "Voice message": return "رسالة صوتية";
            case "Copy link": return "نسخ الرابط";
            case "Add to story": return "إضافة إلى القصة";
            case "Share to": return "مشاركة إلى";
            case "WhatsApp": return "واتساب";
            case "Copy username": return "نسخ اسم المستخدم";
            case "Copy bio": return "نسخ النبذة";
            case "No accounts are hidden yet.": return "لا توجد حسابات مخفية حتى الآن.";
            case "No sounds are hidden yet.": return "لا توجد أصوات مخفية حتى الآن.";
            case "No fonts added yet.": return "لم تتم إضافة خطوط حتى الآن.";
            case "Recently seen": return "شوهدت مؤخراً";
            case "Profile changes": return "تغييرات الملف الشخصي";
            case "Your saved profiles": return "ملفاتك الشخصية المحفوظة";
            case "Who unfollowed you": return "من ألغى متابعتك";
            case "Follower history": return "سجل المتابعين";
            case "Unfollower list cleared.": return "تم مسح قائمة من ألغوا متابعتك.";
            case "Download history cleared.": return "تم مسح سجل التنزيلات.";
            case "Viewing history cleared.": return "تم مسح سجل المشاهدة.";
            case "Profile history cleared.": return "تم مسح سجل الملف الشخصي.";
            default: return null;
        }
    }

    private static String lookUp(List<String> tags, String english) {
        String first = tags.get(0);
        if (first.equals("ar") || first.startsWith("ar-r")) {
            String translated = arabic(english);
            if (translated != null) return translated;
        }
        if (pseudo(first)) return pseudolocalize(first, english);
        return rowOrKey(tableFor(tags).translations, english);
    }

    private static boolean pseudo(String tag) {
        return ACCENTED.equals(tag) || MIRRORED.equals(tag);
    }

    /** The first tag with a table, remembered until the phone's languages change. */
    private static Table tableFor(List<String> tags) {
        StringBuilder builder = new StringBuilder();
        for (String tag : tags) {
            builder.append(tag).append(',');
        }
        String key = builder.toString();

        Table table = cached;
        if (table != null && key.equals(table.key)) {
            return table;
        }

        Map<String, String> found = null;
        String foundTag = null;
        for (String tag : tags) {
            // English is the language the keys are written in, so it answers where the phone
            // lists it, with no table. Read past, an English-first phone with German second got
            // the German table, which Android's own lookup never gives it.
            if (tag.equals("en") || tag.startsWith("en-r")) {
                foundTag = "en";
                break;
            }
            // Arabic's curated strings live in arabic(); register the locale here too
            // so plural rules and number formatting use Arabic rather than English.
            if (tag.equals("ar") || tag.startsWith("ar-r")) {
                found = Collections.emptyMap();
                foundTag = tag;
                break;
            }
            found = L10nTranslations.of(tag);
            if (found != null) {
                foundTag = tag;
                break;
            }
        }
        table = new Table(key, found, foundTag);
        cached = table;
        return table;
    }

    /**
     * {@code english} as the pseudo-locale {@code tag} draws it. Placeholders are left whole,
     * so the values formatted into them read as they are.
     */
    static String pseudolocalize(String tag, String english) {
        StringBuilder out = new StringBuilder(english.length() * 2);
        Matcher placeholder = PLACEHOLDER.matcher(english);
        int at = 0;
        boolean accented = ACCENTED.equals(tag);
        while (at < english.length()) {
            int next = placeholder.find(at) ? placeholder.start() : english.length();
            String run = english.substring(at, next);
            out.append(accented ? accent(run) : mirror(run));
            if (next < english.length()) {
                out.append(placeholder.group());
                at = placeholder.end();
            } else {
                at = next;
            }
        }
        if (!accented) return out.toString();
        return "[" + out + " " + padding(english.length()) + "]";
    }

    private static String accent(String run) {
        StringBuilder out = new StringBuilder(run.length());
        for (int index = 0; index < run.length(); index++) {
            char letter = run.charAt(index);
            if (letter >= 'a' && letter <= 'z') out.append((char) ACCENTS[letter - 'a']);
            else if (letter >= 'A' && letter <= 'Z') out.append((char) ACCENTS[26 + letter - 'A']);
            else out.append(letter);
        }
        return out.toString();
    }

    /** Each word drawn right to left, the way aapt2 writes ar-XB: a mark, an override, the word. */
    private static String mirror(String run) {
        StringBuilder out = new StringBuilder(run.length() * 2);
        int at = 0;
        while (at < run.length()) {
            if (Character.isWhitespace(run.charAt(at))) {
                out.append(run.charAt(at++));
                continue;
            }
            int end = at;
            while (end < run.length() && !Character.isWhitespace(run.charAt(end))) end++;
            out.append(RIGHT_TO_LEFT_MARK).append(RIGHT_TO_LEFT_OVERRIDE).append(run, at, end)
                    .append(POP_DIRECTIONAL_FORMATTING).append(RIGHT_TO_LEFT_MARK);
            at = end;
        }
        return out.toString();
    }

    /**
     * Whole words, about a third of the string's length and never less than one: a short label
     * grows most in a real translation, so it gets at least a word however short it is.
     */
    private static String padding(int length) {
        int wanted = Math.max(3, (length + 2) / 3);
        StringBuilder out = new StringBuilder();
        for (int index = 0; out.length() < wanted; index++) {
            if (out.length() > 0) out.append(' ');
            out.append(PADDING[index % PADDING.length]);
        }
        return out.toString();
    }
}
