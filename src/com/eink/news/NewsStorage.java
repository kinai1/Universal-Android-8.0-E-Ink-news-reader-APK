package com.eink.news;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class NewsStorage {
    private static final String PREF = "eink_news_prefs";

    public static class Channel {
        public final String name;
        public final String url;
        public final boolean custom;

        public Channel(String name, String url, boolean custom) {
            this.name = name;
            this.url = url;
            this.custom = custom;
        }
    }

    public static List<Channel> getChannels(Context ctx) {
        List<Channel> defaults = new ArrayList<>();
        defaults.add(new Channel("公視焦點", "https://news.pts.org.tw/xml/newsfeed.xml", false));
        defaults.add(new Channel("台灣生活", "https://news.ltn.com.tw/rss/life.xml", false));
        defaults.add(new Channel("台灣政治", "https://news.ltn.com.tw/rss/politics.xml", false));
        defaults.add(new Channel("國際新聞", "https://news.ltn.com.tw/rss/world.xml", false));
        defaults.add(new Channel("BBC中文", "https://feeds.bbci.co.uk/zhongwen/trad/rss.xml", false));
        defaults.add(new Channel("財經商業", "https://news.ltn.com.tw/rss/business.xml", false));
        defaults.add(new Channel("科技新報", "https://technews.tw/feed/", false));
        defaults.add(new Channel("iThome", "https://www.ithome.com.tw/rss", false));
        defaults.add(new Channel("體育賽事", "https://news.ltn.com.tw/rss/sports.xml", false));
        defaults.add(new Channel("娛樂影視", "https://news.ltn.com.tw/rss/entertainment.xml", false));

        // Append user custom RSS channels
        try {
            String raw = sp(ctx).getString("custom_channels", "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                defaults.add(new Channel(o.optString("name", "自訂"), o.optString("url", ""), true));
            }
        } catch (Exception ignored) {}

        defaults.add(new Channel("★ 我的收藏", "__BOOKMARKS__", false));

        // Apply saved custom channel order if present
        try {
            String orderRaw = sp(ctx).getString("channel_order", "");
            if (orderRaw != null && !orderRaw.isEmpty()) {
                JSONArray orderArr = new JSONArray(orderRaw);
                if (orderArr.length() > 0) {
                    List<Channel> ordered = new ArrayList<>();
                    List<Channel> remaining = new ArrayList<>(defaults);
                    for (int i = 0; i < orderArr.length(); i++) {
                        String url = orderArr.optString(i, "");
                        for (int j = 0; j < remaining.size(); j++) {
                            if (url.equals(remaining.get(j).url)) {
                                ordered.add(remaining.remove(j));
                                break;
                            }
                        }
                    }
                    ordered.addAll(remaining);
                    return ordered;
                }
            }
        } catch (Exception ignored) {}

        return defaults;
    }

    public static void saveChannelOrder(Context ctx, List<Channel> channels) {
        try {
            JSONArray arr = new JSONArray();
            for (Channel ch : channels) {
                arr.put(ch.url);
            }
            sp(ctx).edit().putString("channel_order", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static void addCustomChannel(Context ctx, String name, String url) {
        try {
            String raw = sp(ctx).getString("custom_channels", "[]");
            JSONArray arr = new JSONArray(raw);
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("url", url);
            arr.put(o);
            sp(ctx).edit().putString("custom_channels", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static void removeCustomChannel(Context ctx, String url) {
        try {
            String raw = sp(ctx).getString("custom_channels", "[]");
            JSONArray arr = new JSONArray(raw);
            JSONArray next = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (!url.equals(o.optString("url"))) {
                    next.put(o);
                }
            }
            sp(ctx).edit().putString("custom_channels", next.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static List<NewsItem> getBookmarks(Context ctx) {
        List<NewsItem> list = new ArrayList<>();
        try {
            String raw = sp(ctx).getString("bookmarks", "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new NewsItem(
                    o.optString("title"),
                    o.optString("link"),
                    o.optString("source"),
                    o.optString("pubDate"),
                    o.optString("summary"),
                    o.optString("fullText")
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static boolean isBookmarked(Context ctx, String link) {
        if (link == null || link.isEmpty()) return false;
        for (NewsItem it : getBookmarks(ctx)) {
            if (link.equals(it.link)) return true;
        }
        return false;
    }

    public static boolean toggleBookmark(Context ctx, NewsItem item) {
        List<NewsItem> list = getBookmarks(ctx);
        boolean removed = false;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (item.link.equals(list.get(i).link)) {
                list.remove(i);
                removed = true;
            }
        }
        if (!removed) {
            list.add(0, item);
            if (list.size() > 80) list = list.subList(0, 80);
        }
        saveBookmarks(ctx, list);
        return !removed;
    }

    private static void saveBookmarks(Context ctx, List<NewsItem> list) {
        try {
            JSONArray arr = new JSONArray();
            for (NewsItem it : list) {
                JSONObject o = new JSONObject();
                o.put("title", it.title);
                o.put("link", it.link);
                o.put("source", it.source);
                o.put("pubDate", it.pubDate);
                o.put("summary", it.summary);
                o.put("fullText", it.fullText);
                arr.put(o);
            }
            sp(ctx).edit().putString("bookmarks", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static int getListFontSizeSp(Context ctx) {
        return sp(ctx).getInt("list_font_size_sp", 17);
    }

    public static void setListFontSizeSp(Context ctx, int spVal) {
        sp(ctx).edit().putInt("list_font_size_sp", Math.max(13, Math.min(27, spVal))).apply();
    }

    public static int getFontSizeSp(Context ctx) {
        return sp(ctx).getInt("font_size_sp", 20);
    }

    public static void setFontSizeSp(Context ctx, int spVal) {
        sp(ctx).edit().putInt("font_size_sp", Math.max(14, Math.min(30, spVal))).apply();
    }

    public static class FontOption {
        public final String label;
        public final String key;
        public FontOption(String label, String key) {
            this.label = label;
            this.key = key;
        }
    }

    public static List<FontOption> listFonts() {
        List<FontOption> list = new ArrayList<>();
        list.add(new FontOption("系統黑體（預設）", "sans"));
        list.add(new FontOption("系統粗黑體（高對比）", "bold"));
        list.add(new FontOption("系統明體（襯線）", "serif"));

        File fontsDir = new File(Environment.getExternalStorageDirectory(), "Fonts");
        if (!fontsDir.exists()) {
            fontsDir = new File(Environment.getExternalStorageDirectory(), "fonts");
        }
        if (fontsDir.exists() && fontsDir.isDirectory()) {
            File[] files = fontsDir.listFiles();
            if (files != null) {
                Arrays.sort(files, new Comparator<File>() {
                    @Override public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
                });
                for (File f : files) {
                    if (!f.isFile()) continue;
                    String n = f.getName();
                    String lo = n.toLowerCase();
                    if (lo.endsWith(".ttf") || lo.endsWith(".otf") || lo.endsWith(".ttc")) {
                        String display = n.substring(0, n.lastIndexOf('.'));
                        list.add(new FontOption(display, f.getAbsolutePath()));
                    }
                }
            }
        }
        return list;
    }

    public static String getFontKey(Context ctx) {
        return sp(ctx).getString("font_key", "sans");
    }

    public static void setFontKey(Context ctx, String key) {
        sp(ctx).edit().putString("font_key", key).apply();
    }

    public static Typeface loadTypeface(Context ctx) {
        String key = getFontKey(ctx);
        if ("serif".equals(key)) return Typeface.SERIF;
        if ("bold".equals(key)) return Typeface.DEFAULT_BOLD;
        if ("sans".equals(key) || key == null || key.isEmpty()) return Typeface.SANS_SERIF;
        try {
            File f = new File(key);
            if (f.exists()) return Typeface.createFromFile(f);
        } catch (Exception ignored) {}
        return Typeface.SANS_SERIF;
    }

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }
}
