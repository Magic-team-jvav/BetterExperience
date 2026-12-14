package com.github.edg_thexu.better_experience.client.gui;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.ibm.icu.text.Transliterator;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.regex.Pattern;

public record SearchText(String original, String pinyin, String initials) {
    private static final Pattern HAN = Pattern.compile("\\p{IsHan}");
    private static final Pattern PINYIN_WORD = Pattern.compile("[a-z0-9]+");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s'-]+");
    private static final ThreadLocal<Transliterator> PINYIN = ThreadLocal.withInitial(
        () -> Transliterator.getInstance("Han-Latin; Latin-ASCII"));
    private static final LoadingCache<String, SearchText> CACHE = CacheBuilder.newBuilder()
        .maximumSize(16384)
        .build(CacheLoader.from(SearchText::index));

    public static String compact(String query) {
        return SEPARATORS.matcher(query).replaceAll("");
    }

    public static SearchText of(Component component) {
        return of(component.getString());
    }

    public static SearchText of(String name) {
        return CACHE.getUnchecked(name.toLowerCase(Locale.ROOT));
    }

    private static SearchText index(String original) {
        if (!HAN.matcher(original).find()) return new SearchText(original, "", "");

        // 初始化页面时构建拼音索引，输入时只查找字符串。
        var words = PINYIN_WORD.matcher(PINYIN.get().transliterate(original).toLowerCase(Locale.ROOT));
        StringBuilder pinyin = new StringBuilder();
        StringBuilder initials = new StringBuilder();
        while (words.find()) {
            pinyin.append(words.group());
            initials.append(words.group().charAt(0));
        }
        return new SearchText(original, pinyin.toString(), initials.toString());
    }

    public boolean matches(String query, String compactPinyin) {
        return original.contains(query) || !compactPinyin.isEmpty()
            && (pinyin.contains(compactPinyin) || initials.contains(compactPinyin));
    }
}
