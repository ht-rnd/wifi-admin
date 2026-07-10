package com.ht.wifiadmin.model.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Stable JSON shape for paginated API responses. Avoids exposing Spring Data's internal {@link Page}
 * serialization, whose wire format is not guaranteed to stay stable across framework versions.
 *
 * @param content          page items
 * @param totalElements    total number of matching elements
 * @param totalPages       total number of pages
 * @param number           current zero-based page number
 * @param size             requested page size
 * @param numberOfElements number of elements in this page
 * @param first            whether this is the first page
 * @param last             whether this is the last page
 * @param <T>              item type
 */
public record PageResponse<T>(
        List<T> content,
        long totalElements,
        int totalPages,
        int number,
        int size,
        int numberOfElements,
        boolean first,
        boolean last
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize(),
                page.getNumberOfElements(),
                page.isFirst(),
                page.isLast());
    }
}
