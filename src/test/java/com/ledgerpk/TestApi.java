package com.ledgerpk;

import com.ledgerpk.user.LoginRequest;
import com.ledgerpk.user.LoginResponse;
import com.ledgerpk.user.OtpSentResponse;
import com.ledgerpk.user.SignupRequest;
import com.ledgerpk.user.VerifyCodeRequest;
import com.ledgerpk.user.internal.FakeSmsGateway;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Helpers for HTTP tests: signup and login go through the real two steps, reading each code from the fake SMS. */
public final class TestApi {

    private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

    private TestApi() {
    }

    /** Signs up and enters the SMS code. Returns an access token. */
    public static String signUp(RestClient http, FakeSmsGateway sms, String phone, String fullName, String password) {
        OtpSentResponse sent = post(http, "/api/v1/auth/signup", new SignupRequest(phone, fullName, password), OtpSentResponse.class);
        VerifyCodeRequest verify = new VerifyCodeRequest(sent.challengeId(), latestCode(sms, phone));
        return post(http, "/api/v1/auth/signup/verify", verify, LoginResponse.class).accessToken();
    }

    /** Logs in with the password and then the SMS code. Returns an access token. */
    public static String login(RestClient http, FakeSmsGateway sms, String phone, String password) {
        OtpSentResponse sent = post(http, "/api/v1/auth/login", new LoginRequest(phone, password), OtpSentResponse.class);
        VerifyCodeRequest verify = new VerifyCodeRequest(sent.challengeId(), latestCode(sms, phone));
        return post(http, "/api/v1/auth/login/verify", verify, LoginResponse.class).accessToken();
    }

    /** The code in the newest SMS sent to this phone. */
    public static String latestCode(FakeSmsGateway sms, String phone) {
        String text = sms.latestTextTo(phone).orElseThrow(() -> new AssertionError("No SMS was sent to " + phone));
        Matcher matcher = CODE.matcher(text);
        if (!matcher.find()) {
            throw new AssertionError("No code in the SMS: " + text);
        }
        return matcher.group(1);
    }

    public static <T> T post(RestClient http, String path, Object body, Class<T> type) {
        return http.post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(type);
    }

    /** The call fails with this status, as problem details with this code. */
    public static void assertProblem(int status, String code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(HttpClientErrorException.class, e -> {
            assertThat(e.getStatusCode().value()).isEqualTo(status);
            assertThat(e.getResponseHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
            assertThat(e.getResponseBodyAsString()).contains("\"code\":\"" + code + "\"");
        });
    }

    public static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}
