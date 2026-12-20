package com.ledgerpk.user;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Everything a user does before they have a token. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public OtpSentResponse signup(@Valid @RequestBody SignupRequest request) {
        return authService.startSignup(request);
    }

    @PostMapping("/signup/verify")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse verifySignup(@Valid @RequestBody VerifyCodeRequest request) {
        return authService.finishSignup(request);
    }

    @PostMapping("/login")
    public OtpSentResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.startLogin(request);
    }

    @PostMapping("/login/verify")
    public LoginResponse verifyLogin(@Valid @RequestBody VerifyCodeRequest request) {
        return authService.finishLogin(request);
    }

    @PostMapping("/otp/resend")
    public OtpSentResponse resendCode(@Valid @RequestBody ResendCodeRequest request) {
        return authService.resendCode(request);
    }

    @PostMapping("/password/forgot")
    public OtpSentResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return authService.forgotPassword(request);
    }

    @PostMapping("/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
    }
}
