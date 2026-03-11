package com.fintech.aggregation.dto;
import java.util.List;
public record PagedResponse<T>(long total, int page, int pageSize, int totalPages, List<T> items) {}
