package com.dagong.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.dagong.auth.account.AccountStatus;
import com.dagong.auth.account.ActiveAccountChecker;
import com.dagong.auth.admin.AdminAccountService;
import com.dagong.auth.support.TestDatabase;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * 관리자 API 토큰 확인(SecurityConfig.adminTokenValidator)이 토큰 안의 roles가 아니라 DB의 지금 권한을 보는지 실제 스키마로 봅니다.
 * 권한을 뺀 관리자는 남은 토큰(만료 전, 인가 기록도 남음)으로 막기·권한 주기 등 어떤 관리자 API에도 닿지 못해야 합니다.
 */
class AdminTokenValidatorIntegrationTest {
    private static final String ISSUER = "http://localhost:4840";
    private static final String ADMIN_CLIENT_ID = "dagong-admin-web";
    private static final UUID OWNER = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID HELPER = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private static TestDatabase database;
    private AdminAccountService accounts;
    private OAuth2TokenValidator<Jwt> validator;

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
        database.jdbc().update("TRUNCATE oauth2_registered_client CASCADE");
        database.truncateAccounts();
        database.jdbc()
                .update(
                        """
                        INSERT INTO oauth2_registered_client (
                            id, client_id, client_name, client_authentication_methods, authorization_grant_types,
                            scopes, client_settings, token_settings
                        ) VALUES ('admin', ?, '관리자', 'none', 'authorization_code', 'openid', '{}', '{}')
                        """,
                        ADMIN_CLIENT_ID);
        for (UUID id : List.of(OWNER, HELPER)) {
            database.insertAccount(id, AccountStatus.ACTIVE);
            // 두 관리자 모두 아직 인가 기록이 남은(로그아웃하지 않은) 토큰을 들고 있습니다.
            database.jdbc()
                    .update(
                            """
                            INSERT INTO oauth2_authorization (
                                id, registered_client_id, principal_name, authorization_grant_type, access_token_value
                            ) VALUES (?, 'admin', ?, 'authorization_code', ?)
                            """,
                            "auth-" + id,
                            id.toString(),
                            token(id));
        }
        database.jdbc().update("INSERT INTO account_roles (user_id, role_cd) VALUES (?, 'ADMIN')", OWNER);
        accounts = database.transactional(new AdminAccountService(database.jdbc()));
        validator = SecurityConfig.adminTokenValidator(
                ISSUER, ADMIN_CLIENT_ID, database.jdbc(), new ActiveAccountChecker(database.jdbc()));
    }

    @Test
    void 권한을_빼면_남은_관리자_토큰이_바로_거부된다() {
        accounts.grantAdmin(OWNER, HELPER);
        assertThat(validator.validate(adminJwt(HELPER)).hasErrors()).isFalse();

        accounts.revokeAdmin(OWNER, HELPER);

        // 토큰 안의 roles(ADMIN)·인가 기록·만료는 그대로지만 DB 권한이 없어 거부됩니다.
        assertThat(validator.validate(adminJwt(HELPER)).hasErrors()).isTrue();
        assertThat(validator.validate(adminJwt(OWNER)).hasErrors()).isFalse();
    }

    @Test
    void 다공_전체가_막힌_관리자_토큰도_거부된다() {
        database.jdbc().update("UPDATE accounts SET user_st = 'BLOCKED' WHERE user_id = ?", OWNER);

        assertThat(validator.validate(adminJwt(OWNER)).hasErrors()).isTrue();
    }

    @Test
    void 관리자_권한을_받은_적_없는_계정의_토큰은_거부된다() {
        assertThat(validator.validate(adminJwt(HELPER)).hasErrors()).isTrue();
    }

    @Test
    void 관리자여도_인가_기록이_지워진_토큰이나_다른_client_토큰은_거부된다() {
        database.jdbc().update("DELETE FROM oauth2_authorization WHERE principal_name = ?", OWNER.toString());
        assertThat(validator.validate(adminJwt(OWNER)).hasErrors()).isTrue();

        Jwt matdagongToken = jwt(HELPER, "matdagong-web-dev");
        accounts.grantAdmin(OWNER, HELPER);
        assertThat(validator.validate(matdagongToken).hasErrors()).isTrue();
    }

    private static String token(UUID accountId) {
        return "token-" + accountId;
    }

    private static Jwt adminJwt(UUID accountId) {
        return jwt(accountId, ADMIN_CLIENT_ID);
    }

    private static Jwt jwt(UUID accountId, String audience) {
        return Jwt.withTokenValue(token(accountId))
                .header("alg", "RS256")
                .issuer(ISSUER)
                .audience(List.of(audience))
                .subject(accountId.toString())
                .claim("roles", List.of("ADMIN"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(1800))
                .build();
    }
}
