package com.github.edg_thexu.better_experience.client.gui;


import java.util.List;
import java.util.Locale;

// 每次编辑只编译一次查询，再匹配缓存中的名称和注册表 ID。
public record SpaceBlockSearch(List<String> terms) {
    public SpaceBlockSearch {
        terms = List.copyOf(terms);
    }

    public static SpaceBlockSearch parse(String query) {
        String normalized = query.strip().toLowerCase(Locale.ROOT);
        return new SpaceBlockSearch(normalized.isEmpty() ? List.of() : List.of(normalized.split("\\s+")));
    }

    public boolean matches(String name, String id) {
        return terms.stream().allMatch(term -> term.startsWith("@")
            ? id.substring(0, id.indexOf(':')).contains(term.substring(1))
            : id.contains(term) || SearchText.of(name).matches(term, term));
    }
}
