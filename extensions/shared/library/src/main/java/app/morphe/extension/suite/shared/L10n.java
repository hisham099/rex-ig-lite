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
            case "Language & Translator set to %s": return "تم ضبط اللغة والمترجم على %s";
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
            case "InstaRex Settings": return "إعدادات InstaRex";
            case "4-Tier InstaRex Translator Engine Active": return "محرك الترجمة InstaRex بأربع طبقات نشط";
            case "Disable Ads, Hide Suggested Content, Link Sanitizer & App Lock": return "تعطيل الإعلانات وإخفاء المحتوى المقترح وتنظيف الروابط وقفل التطبيق";
            case "Video & Story playback, 60fps high quality upload, Story Likes History & Mentions": return "تشغيل الفيديو والقصص ورفع بجودة عالية 60 إطارًا في الثانية وسجل إعجابات القصص والإشارات";
            case "UI Tweaks": return "تخصيص الواجهة";
            case "AMOLED Theme, Custom Fonts, Chat Background, Navigation & Action Bar": return "سمة AMOLED والخطوط المخصصة وخلفية المحادثات والتنقل وشريط الإجراءات";
            case "Focus Mode": return "وضع التركيز";
            case "Timed Focus Lock & Distraction-Free Controls (Stories, Reels, Explore, Comments)": return "قفل تركيز بوقت محدد والتحكم في إخفاء المشتتات (القصص والريلز والاستكشاف والتعليقات)";
            case "Miscellaneous": return "متفرقات";
            case "Deleted Messages Vault, Saved Profiles/Captions/Bios, Follow-Back Badge & Video Splitter": return "خزنة الرسائل المحذوفة والملفات الشخصية والتعليقات والنبذات المحفوظة وشارة متابعة بالمثل وتقسيم الفيديو";
            case "Zero-Prompt Direct Download, DASH 4K/1080p Muxer, Audio MP3 & Folder by Username": return "تنزيل مباشر دون مطالبات ودمج DASH بدقة 4K/1080p وصوت MP3 ومجلد حسب اسم المستخدم";
            case "Initial Features": return "الميزات التجريبية";
            case "72 verified Instagram experimental flags across 10 categories (Media, Reels, Stories, DM, Profiles, UI & Notes)": return "72 خيارًا تجريبيًا موثقًا في إنستغرام ضمن 10 فئات (الوسائط والريلز والقصص والرسائل والملفات الشخصية والواجهة والملاحظات)";
            case "App Cache Cleaner": return "منظف ذاكرة التطبيق";
            case "MetaConfig Overrides, Recommended Flags, Experiment Mappings & Signature Spoof": return "تجاوزات MetaConfig والخيارات الموصى بها وملفات مطابقة التجارب وانتحال التوقيع";
            case "View Blocked Profiles Secretly": return "عرض الملفات الشخصية المحظورة سرًا";
            case "Inspect profiles and bios of blocked or restricted accounts without unblocking": return "استعراض الملفات الشخصية والنبذات للحسابات المحظورة أو المقيّدة دون إلغاء الحظر";
            case "Info": return "معلومات";
            case "About InstaRex": return "حول InstaRex";
            case "by xboyrex • About, Updates (.mpp / OTA), Changelogs & Backup/Restore": return "بواسطة xboyrex • نبذة وتحديثات (.mpp / OTA) وسجل التغييرات والنسخ الاحتياطي والاستعادة";
            case "SETTINGS": return "الإعدادات";
            case "FEATURES": return "الميزات";
            case "InstaRex • Rex IG Lite Settings": return "إعدادات InstaRex • Rex IG Lite";
            case "Color Mode": return "وضع الألوان";
            case "Dark Mode": return "الوضع الداكن";
            case "Ghost Mode: (Enabled)": return "وضع التخفي: (مفعّل)";
            case "DND Mode: (Enabled)": return "عدم الإزعاج: (مفعّل)";
            case "Unlimited Replays on View Once Media": return "إعادة تشغيل غير محدودة لوسائط العرض لمرة واحدة";
            case "Hide replay status when viewing one-time media again": return "إخفاء حالة إعادة المشاهدة عند فتح الوسائط لمرة أخرى";
            case "Hide Message Seen in DM": return "إخفاء علامة قراءة الرسائل";
            case "Hide read receipts in direct messages": return "إخفاء إشعار قراءة الرسائل المباشرة";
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
            case "REELS & PLAYBACK": return "الريلز والتشغيل";
            case "Reclaim empty bottom gesture bar padding under the navigation bar": return "استعادة المساحة الفارغة أسفل شريط التنقل";
            case "Disable Suggested Reels": return "تعطيل الريلز المقترحة";
            case "Remove suggested reels and account carousels from Feed": return "إزالة الريلز المقترحة وشرائح الحسابات من الخلاصة";
            case "Copy Caption Without Hashtags": return "نسخ الوصف دون وسوم";
            case "Automatically strip #hashtags when copying post or reel captions": return "إزالة الوسوم تلقائيًا عند نسخ وصف المنشور أو الريلز";
            case "Remove Tracking from Shared Links": return "إزالة التتبع من روابط المشاركة";
            case "Strip igshid, utm, and tracking parameters when copying or sharing URLs": return "حذف معرّفات التتبع مثل igshid وutm عند نسخ الروابط أو مشاركتها";
            case "Open Links in External Browser": return "فتح الروابط في متصفح خارجي";
            case "Bypass Instagram's in-app browser and open URLs in your default browser": return "تجاوز متصفح إنستغرام الداخلي وفتح الروابط في متصفحك الافتراضي";
            case "Import Initial Features (json)": return "استيراد الميزات الأولية (json)";
            case "Default": return "الافتراضي";
            case "Apply": return "تطبيق";
            case "Close": return "إغلاق";
            case "Confirm": return "تأكيد";
            case "Next": return "التالي";
            case "Previous": return "السابق";
            case "Yes": return "نعم";
            case "No": return "لا";
            case "Loading...": return "جارٍ التحميل...";
            case "Error": return "خطأ";
            case "Success": return "تم بنجاح";
            case "Warning": return "تحذير";
            case "General": return "عام";
            case "Advanced": return "متقدم";
            case "Other": return "أخرى";
            case "Category": return "الفئة";
            case "Status": return "الحالة";
            case "Description": return "الوصف";
            case "Recommended": return "موصى به";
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
