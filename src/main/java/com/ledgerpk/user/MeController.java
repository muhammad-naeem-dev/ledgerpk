package com.ledgerpk.user;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final UserService userService;
    private final HistoryService historyService;
    private final AuthService authService;

    public MeController(UserService userService, HistoryService historyService, AuthService authService) {
        this.userService = userService;
        this.historyService = historyService;
        this.authService = authService;
    }

    /** The user id comes from the verified token, never from the request body. */
    @GetMapping
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.profile(UUID.fromString(jwt.getSubject()));
    }

    /** First page: no cursor. Next page: pass the nextCursor from the previous page. */
    @GetMapping("/transactions")
    public HistoryPage transactions(@AuthenticationPrincipal Jwt jwt,
                                    @RequestParam(name = "cursor", required = false) Long cursor,
                                    @RequestParam(name = "limit", defaultValue = "20") int limit) {
        return historyService.history(UUID.fromString(jwt.getSubject()), cursor, limit);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(UUID.fromString(jwt.getSubject()), request);
    }
}
