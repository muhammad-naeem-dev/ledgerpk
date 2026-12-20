package com.ledgerpk.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Only ADMIN tokens reach this controller (see SecurityConfig). */
@RestController
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    /** Search by phone or name. page starts at 0; size is at most 100. */
    @GetMapping("/api/v1/admin/users")
    public AdminUsersPage list(@RequestParam(name = "query", defaultValue = "") String query,
                               @RequestParam(name = "page", defaultValue = "0") int page,
                               @RequestParam(name = "size", defaultValue = "20") int size) {
        return adminUserService.list(query, page, size);
    }
}
