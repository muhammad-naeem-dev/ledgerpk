package com.ledgerpk.user;

import java.util.List;

/** One page of users. page starts at 0; total is the number of matches on all pages. */
public record UserPage(List<UserSummary> items, int page, int size, long total) {
}
