package com.ledgerpk.user;

import java.util.List;

/** nextCursor is null on the last page. */
public record HistoryPage(List<HistoryItem> items, Long nextCursor) {
}