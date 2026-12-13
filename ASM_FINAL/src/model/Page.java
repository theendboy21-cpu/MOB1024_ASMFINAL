package model;

import java.util.Collections;
import java.util.List;

public record Page<T>(List<T> items, int page, int size, long totalItems) {
    public int totalPages() {
        if (size <= 0) return 0;
        return (int) Math.ceil((double) totalItems / size);
    }

    public static <T> Page<T> of(List<T> all, int page, int size) {
        int validSize = Math.max(1, size);
        int validPage = Math.max(1, page);
        long total = all.size();
        int fromIndex = (validPage - 1) * validSize;
        if (fromIndex >= total) {
            return new Page<>(Collections.emptyList(), validPage, validSize, total);
        }
        int toIndex = Math.min(fromIndex + validSize, (int) total);
        return new Page<>(all.subList(fromIndex, toIndex), validPage, validSize, total);
    }
}