package com.ledgerpk.user;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.ledger.Ledger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class UserServiceTest {

    @Autowired
    UserService userService;

    @Autowired
    Ledger ledger;

    @Autowired
    JdbcClient jdbc;

    @Test
    void signupCreatesUserWithEmptyWalletAndHashedPassword() {
        SignupResponse response = userService.signup(new SignupRequest(randomPhone(), "Ali Khan", "secret-password"));

        assertThat(ledger.balanceOf(response.walletId())).isZero();
        String hash = jdbc.sql("SELECT password_hash FROM users WHERE id = ?")
                .param(response.userId())
                .query(String.class).single();
        assertThat(hash).isNotEqualTo("secret-password").startsWith("$2");
    }

    @Test
    void samePhoneCannotSignUpTwice() {
        String phone = randomPhone();
        userService.signup(new SignupRequest(phone, "Ali Khan", "secret-password"));

        assertThatThrownBy(() -> userService.signup(new SignupRequest(phone, "Someone Else", "other-password")))
                .isInstanceOf(PhoneAlreadyRegisteredException.class);
    }

    private static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}