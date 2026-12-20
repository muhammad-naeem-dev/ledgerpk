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
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import static com.ledgerpk.TestApi.assertProblem;
import static com.ledgerpk.TestApi.post;
import static com.ledgerpk.TestApi.randomPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AuthFlowTest {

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
    void signupCreatesUserWithEmptyWalletAndHashedPassword() {
        String phone = randomPhone();
        String token = TestApi.signUp(http, sms, phone, "Sara Ahmed", PASSWORD);

        MeResponse me = me(token);
        assertThat(me.phone()).isEqualTo(phone);
        assertThat(me.fullName()).isEqualTo("Sara Ahmed");
        assertThat(me.balance()).isZero();
        String hash = jdbc.sql("SELECT password_hash FROM users WHERE phone = ?").param(phone).query(String.class).single();
        assertThat(hash).isNotEqualTo(PASSWORD).startsWith("$2");   // a BCrypt hash, never the password itself
    }

    @Test
    void loginNeedsPasswordAndCode() {
        String phone = randomPhone();
        TestApi.signUp(http, sms, phone, "Sara Ahmed", PASSWORD);

        String token = TestApi.login(http, sms, phone, PASSWORD);

        assertThat(me(token).phone()).isEqualTo(phone);
    }

    @Test
    void samePhoneCannotSignUpTwice() {
        String phone = randomPhone();
        TestApi.signUp(http, sms, phone, "Ali Khan", PASSWORD);

        assertProblem(409, "PHONE_ALREADY_REGISTERED",
                () -> post(http, "/api/v1/auth/signup", new SignupRequest(phone, "Someone Else", "other-password"), OtpSentResponse.class));
    }

    @Test
    void wrongPasswordIsRejected() {
        String phone = randomPhone();
        TestApi.signUp(http, sms, phone, "Sara Ahmed", PASSWORD);

        assertProblem(401, "INVALID_CREDENTIALS",
                () -> post(http, "/api/v1/auth/login", new LoginRequest(phone, "wrong-password"), OtpSentResponse.class));
    }

    @Test
    void unknownPhoneIsRejected() {
        assertProblem(401, "INVALID_CREDENTIALS",
                () -> post(http, "/api/v1/auth/login", new LoginRequest(randomPhone(), PASSWORD), OtpSentResponse.class));
    }

    @Test
    void profileNeedsAToken() {
        assertThatThrownBy(() -> http.get().uri("/api/v1/me").retrieve().toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = TestApi.signUp(http, sms, randomPhone(), "Sara Ahmed", PASSWORD);

        // Change one character in the middle of the signature.
        String[] parts = token.split("\\.");
        char c = parts[2].charAt(10);
        String signature = parts[2].substring(0, 10) + (c == 'A' ? 'B' : 'A') + parts[2].substring(11);
        String tampered = parts[0] + "." + parts[1] + "." + signature;

        assertThatThrownBy(() -> me(tampered)).isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void loggedInUserCanLookUpARecipientByPhone() {
        String saraPhone = randomPhone();
        TestApi.signUp(http, sms, saraPhone, "Sara Ahmed", PASSWORD);
        String token = TestApi.signUp(http, sms, randomPhone(), "Ali Khan", PASSWORD);

        // {phone} is a URI variable, so "+" is sent as %2B and not read as a space.
        RecipientResponse sara = http.get().uri("/api/v1/recipients?phone={phone}", saraPhone)
                .header("Authorization", "Bearer " + token)
                .retrieve().body(RecipientResponse.class);
        assertThat(sara.fullName()).isEqualTo("Sara Ahmed");

        assertThatThrownBy(() -> http.get().uri("/api/v1/recipients?phone={phone}", randomPhone())
                .header("Authorization", "Bearer " + token)
                .retrieve().toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.NotFound.class);
    }

    private MeResponse me(String token) {
        return http.get().uri("/api/v1/me")
                .header("Authorization", "Bearer " + token)
                .retrieve().body(MeResponse.class);
    }
}
