package com.fu.pets.social.identity.adapter.in.web;

import java.util.List;

/**
 * Paged list envelope matching the frontend {@code PageResult<T>} contract.
 */
public record PageResponse<T>(List<T> list, long total, int page, int pageSize) {
}
