package com.ledgerpk.admin;

import java.util.List;

public record AdminUsersPage(List<AdminUserRow> items, int page, int size, long total) {
}
