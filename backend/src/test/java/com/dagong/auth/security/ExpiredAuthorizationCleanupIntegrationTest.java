package com.dagong.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.dagong.auth.support.TestDatabase;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 만료된 지 한 시간이 지난 인가 기록과 그 기록을 잃은 기기 로그인만 지우는지 실제 스키마로 봅니다. */
class ExpiredAuthorizationCleanupIntegrationTest {
    private static TestDatabase database;

    @BeforeAll
    static void startDatabase() throws IOException {
        database = TestDatabase.start();
    }

    @AfterAll
    static void stopDatabase() throws IOException {
        if (database != null) database.close();
    }

    @BeforeEach
    void setUp() {
        database.jdbc().update("TRUNCATE oauth2_registered_client, matdagong_device_logins CASCADE");
        database.jdbc()
                .update(
                        """
                        INSERT INTO oauth2_registered_client (
                            id, client_id, client_name, client_authentication_methods, authorization_grant_types,
                            scopes, client_settings, token_settings
                        ) VALUES ('client', 'matdagong-web-dev', '맛다공', 'none', 'authorization_code', 'openid', '{}', '{}')
                        """);
    }

    @Test
    void 만료되고_한_시간이_지난_인가_기록과_그_기기_로그인만_지운다() {
        // 토큰까지 받고 하루 전에 끝난 로그인, 코드만 받고 토큰으로 바꾸지 않은 지 오래된 기록 → 지움
        insertAuthorization("old-token", "now() - interval '2 days'", "now() - interval '1 day'");
        insertAuthorization("old-code", "now() - interval '2 days'", null);
        // 방금 만료(허용 오차 안), 아직 쓰는 토큰, 코드를 막 받은 기록, 만료 시각이 없는 기록 → 남김
        insertAuthorization("just-expired", "now() - interval '40 minutes'", "now() - interval '5 minutes'");
        insertAuthorization("live-token", "now() - interval '10 minutes'", "now() + interval '20 minutes'");
        insertAuthorization("fresh-code", "now() + interval '4 minutes'", null);
        insertAuthorization("no-expiry", null, null);
        insertDeviceLogin("old-token");
        insertDeviceLogin("live-token");

        new ExpiredAuthorizationCleanup(database.jdbc()).deleteExpired();

        assertThat(database.jdbc().queryForList("SELECT id FROM oauth2_authorization ORDER BY id", String.class))
                .containsExactly("fresh-code", "just-expired", "live-token", "no-expiry");
        assertThat(database.jdbc().queryForList("SELECT authorization_id FROM matdagong_device_logins", String.class))
                .containsExactly("live-token");
    }

    private static void insertAuthorization(String id, String codeExpiresAt, String accessTokenExpiresAt) {
        database.jdbc()
                .update(
                        """
                        INSERT INTO oauth2_authorization (
                            id, registered_client_id, principal_name, authorization_grant_type,
                            authorization_code_expires_at, access_token_expires_at
                        ) VALUES (?, 'client', 'account', 'authorization_code', %s, %s)
                        """
                                // 테스트가 정한 시각 식만 넣습니다. null은 SQL NULL이 됩니다.
                                .formatted(codeExpiresAt, accessTokenExpiresAt),
                        id);
    }

    private static void insertDeviceLogin(String authorizationId) {
        database.jdbc()
                .update(
                        """
                        INSERT INTO matdagong_device_logins (authorization_id, user_id, device_id, device_type)
                        VALUES (?, ?, ?, 'PC')
                        """,
                        authorizationId,
                        UUID.randomUUID(),
                        "device-" + authorizationId);
    }
}
