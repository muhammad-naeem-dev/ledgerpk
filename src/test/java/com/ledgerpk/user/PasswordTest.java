package com.ledgerpk.user;

import com.ledgerpk.TestApi;
import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.shared.PhoneMask;
import com.ledgerpk.user.internal.FakeSmsGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import static com.ledgerpk.TestApi.assertProblem;
import static com.ledgerpk.TestApi.latestCode;
import static com.ledgerpk.TestApi.post;
import static com.ledgerpk.TestApi.randomPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Password rules, forgotten passwords and changing a password. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class PasswordTest {

    static final String PASSWORD = "secret-password";
    static final String NEW_PASSWORD = "a-brand-new-password";

    @Value("${local.server.port}")
    int port;

    @Autowired
    FakeSmsGateway sms;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void commonPasswordIsRefused() {
        // "football" is on the blocklist; the check ignores upper and lower case.
        assertProblem(400, "WEAK_PASSWORD", () -> startSignup(randomPhone(), "Football"));
    }

    @Test
    void passwordWithThePhoneNumberIsRefused() {
        String phone = randomPhone();
        String localNumber = "0" + phone.substring(3);   // +923001234567 -> 03001234567

        assertProblem(400, "WEAK_PASSWORD", () -> startSignup(phone, localNumber));
    }

    @Test
    void forgottenPasswordCanBeResetWithACode() {
        String phone = randomPhone();
        TestApi.signUp(http, sms, phone, "Sara Ahmed", PASSWORD);

        OtpSentResponse sent = post(http, "/api/v1/auth/password/forgot", new ForgotPasswordRequest(phone), OtpSentResponse.class);
        http.post().uri("/api/v1/auth/password/reset")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ResetPasswordRequest(sent.challengeId(), latestCode(sms, phone), NEW_PASSWORD))
                .retrieve().toBodilessEntity();

        assertThatThrownBy(() -> TestApi.login(http, sms, phone, PASSWORD))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
        assertThat(TestApi.login(http, sms, phone, NEW_PASSWORD)).isNotBlank();
    }

    @Test
    void unknownPhoneGetsTheSameAnswerButNoSms() {
        String phone = randomPhone();

        OtpSentResponse sent = post(http, "/api/v1/auth/password/forgot", new ForgotPasswordRequest(phone), OtpSentResponse.class);

        assertThat(sent.challengeId()).isNotNull();
        assertThat(sent.sentTo()).isEqualTo(PhoneMask.mask(phone));
        assertThat(sms.latestTextTo(phone)).isEmpty();
    }

    @Test
    void changingThePasswordNeedsTheCurrentOne() {
        String phone = randomPhone();
        String token = TestApi.signUp(http, sms, phone, "Sara Ahmed", PASSWORD);

        assertProblem(400, "WRONG_PASSWORD", () -> changePassword(token, "not-my-password", NEW_PASSWORD));
        changePassword(token, PASSWORD, NEW_PASSWORD);

        assertThat(TestApi.login(http, sms, phone, NEW_PASSWORD)).isNotBlank();
    }

    private OtpSentResponse startSignup(String phone, String password) {
        return post(http, "/api/v1/auth/signup", new SignupRequest(phone, "Ali Khan", password), OtpSentResponse.class);
    }

    private void changePassword(String token, String currentPassword, String newPassword) {
        http.post().uri("/api/v1/me/password")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChangePasswordRequest(currentPassword, newPassword))
                .retrieve().toBodilessEntity();
    }
}
