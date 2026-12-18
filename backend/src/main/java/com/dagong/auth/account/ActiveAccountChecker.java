package com.dagong.auth.account;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 계정이 지금 서비스를 이용할 수 있는 상태인지 확인합니다.
 * 소셜 로그인 시점뿐 아니라 SSO 세션으로 인가 코드나 토큰을 다시 받을 때도 같은 기준을 적용합니다.
 */
@Component
@Transactional(readOnly = true)
public class ActiveAccountChecker {
    private final JdbcTemplate jdbc;

    public ActiveAccountChecker(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isActive(UUID accountId) {
        Boolean active = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM accounts WHERE user_id = ? AND user_st = ?)",
                Boolean.class,
                accountId,
                AccountStatus.ACTIVE.name());
        return Boolean.TRUE.equals(active);
    }

    /**
     * 계정이 이용 가능하고 그 서비스에서 막히지 않았는지입니다(account_services가 BLOCKED면 false). 관리자가 "맛다공만 막기"를 하면
     * 로그인 중인 기기도 서비스 서버의 로그인 확인에서 끊기게 합니다.
     */
    public boolean isActiveIn(String accountId, String serviceCode) {
        UUID id = parse(accountId);
        if (id == null) return false;
        Boolean active = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM accounts a
                    WHERE a.user_id = ? AND a.user_st = ?
                      AND NOT EXISTS (SELECT 1 FROM account_services s
                                      WHERE s.user_id = a.user_id AND s.svc_cd = ? AND s.svc_st = 'BLOCKED'))
                """,
                Boolean.class,
                id,
                AccountStatus.ACTIVE.name(),
                serviceCode);
        return Boolean.TRUE.equals(active);
    }

    /**
     * 계정이 이용 가능하고 관리자 권한(account_roles ADMIN)이 아직 있는지입니다. 관리자 API의 토큰 확인(security
     * ActiveAdminValidator)이 요청마다 불러, 권한을 빼거나 다공 전체를 막으면 남은 관리자 토큰도 바로 막힙니다.
     */
    public boolean isActiveAdmin(String accountId) {
        UUID id = parse(accountId);
        if (id == null) return false;
        Boolean active = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM accounts a
                    JOIN account_roles r ON r.user_id = a.user_id AND r.role_cd = 'ADMIN' AND r.role_st = 'ACTIVE'
                    WHERE a.user_id = ? AND a.user_st = ?)
                """,
                Boolean.class,
                id,
                AccountStatus.ACTIVE.name());
        return Boolean.TRUE.equals(active);
    }

    private static UUID parse(String accountId) {
        try {
            return UUID.fromString(accountId);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return null;
        }
    }

    /** 계정 UUID가 아닌 이름은 이용 가능한 계정으로 보지 않습니다. */
    public boolean isActive(String accountId) {
        try {
            return isActive(UUID.fromString(accountId));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return false;
        }
    }
}
