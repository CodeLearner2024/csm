package com.clubsport;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

public final class PaginationSupport {

    public static final int PAGE_SIZE = 10;

    private PaginationSupport() {
    }

    public static Pageable request(int page) {
        return request(page, Sort.unsorted());
    }

    public static Pageable request(int page, Sort sort) {
        return PageRequest.of(Math.max(0, page), PAGE_SIZE, sort);
    }

    public static <T> Page<T> fromList(List<T> items, int requestedPage) {
        int lastPage = Math.max(0, (items.size() - 1) / PAGE_SIZE);
        int page = Math.min(Math.max(0, requestedPage), lastPage);
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, items.size());
        return new PageImpl<>(items.subList(start, end), PageRequest.of(page, PAGE_SIZE), items.size());
    }
}
