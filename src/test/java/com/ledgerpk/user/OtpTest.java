package com.ledgerpk.user;

import com.ledgerpk.TestApi;
import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.user.internal.FakeSmsGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static com.ledgerpk.TestApi.assertProblem;
import static com.ledgerpk.TestApi.latestCode;
import static com.ledgerpk.TestApi.post;
import static com.ledgerpk.TestApi.randomPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The one-time SMS codes used at signup and login. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class OtpTest {

    static final String PASSWORD = "secret-password";

    @Value("${local.server.port}")
    int port;

    @Autowired
    FakeSmsGateway sms;

    @Autowired
    JdbcClient jdbc;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void noAccountExistsUntilTheCodeIsRight() {
        String phone = randomPhone();
        OtpSentResponse sent = startSignup(phone);
        assertThat(sent.sentTo()).contains("****").doesNotContain(phone);
        assertThat(usersWithPhone(phone)).isZero();

        verifySignup(sent.challengeId(), latestCode(sms, phone));

        assertThat(usersWithPhone(phone)).isOne();
    }

    @Test
    void codeIsStoredOnlyAsAHash() {
        String phone = randomPhone();
        OtpSentResponse sent = startSignup(phone);

        String stored = jdbc.sql("SELECT code_hash FROM otp_challenges WHERE id = ?")
                .param(sent.challengeId()).query(String.class).single();

        assertThat(stored).hasSize(64).isNotEqualTo(latestCode(sms, phone));
    }

    @Test
    void fiveWrongCodesEndTheCode() {
        String phone = randomPhone();
        OtpSentResponse sent = startSignup(phone);
        String rightCode = latestCode(sms, phone);
        String wrongCode = "%06d".formatted((Integer.parseInt(rightCode) + 1) % 1_000_000);

        for (int i = 0; i < 4; i++) {
            assertProblem(400, "OTP_INVALID", () -> verifySignup(sent.challengeId(), wrongCode));
        }
        assertProblem(400, "OTP_ATTEMPTS_EXCEEDED", () -> verifySignup(sent.challengeId(), wrongCode));

        // Now even the right code is refused: the user has to ask for a new one.
        assertProblem(400, "OTP_ATTEMPTS_EXCEEDED", () -> verifySignup(sent.challengeId(), rightCode));
    }

    @Test
    void aCodeWorksOnlyOnce() {
        String phone = randomPhone();
        TestApi.signUp(http, sms, phone, "Ali Khan", PASSWORD);
        OtpSentResponse sent = post(http, "/api/v1/auth/login", new LoginRequest(phone, PASSWORD), OtpSentResponse.class);
        String code = latestCode(sms, phone);

        verifyLogin(sent.challengeId(), code);

        assertProblem(400, "OTP_EXPIRED", () -> verifyLogin(sent.challengeId(), code));
    }

    @Test
    void aLoginCodeCannotFinishASignup() {
        String phone = randomPhone();
        TestApi.signUp(http, sms, phone, "Ali Khan", PASSWORD);
        OtpSentResponse sent = post(http, "/api/v1/auth/login", new LoginRequest(phone, PASSWORD), OtpSentResponse.class);

        assertProblem(400, "OTP_INVALID", () -> verifySignup(sent.challengeId(), latestCode(sms, phone)));
    }

    @Test
    void aNewCodeNeedsAMinuteWait() {
        OtpSentResponse sent = startSignup(randomPhone());
        assertThat(sent.resendInSeconds()).isEqualTo(60);

        assertThatThrownBy(() -> post(http, "/api/v1/auth/otp/resend", new ResendCodeRequest(sent.challengeId()), OtpSentResponse.class))
                .isInstanceOfSatisfying(HttpClientErrorException.class, e -> {
                    assertThat(e.getStatusCode().value()).isEqualTo(429);
                    assertThat(e.getResponseBodyAsString()).contains("OTP_RESEND_TOO_SOON");
                    assertThat(e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isNotBlank();
                });
    }

    private OtpSentResponse startSignup(String phone) {
        return post(http, "/api/v1/auth/signup", new SignupRequest(phone, "Ali Khan", PASSWORD), OtpSentResponse.class);
    }

    private LoginResponse verifySignup(UUID challengeId, String code) {
        return post(http, "/api/v1/auth/signup/verify", new VerifyCodeRequest(challengeId, code), LoginResponse.class);
    }

    private LoginResponse verifyLogin(UUID challengeId, String code) {
        return post(http, "/api/v1/auth/login/verify", new VerifyCodeRequest(challengeId, code), LoginResponse.class);
    }

    private long usersWithPhone(String phone) {
        return jdbc.sql("SELECT count(*) FROM users WHERE phone = ?").param(phone).query(Long.class).single();
    }
}
