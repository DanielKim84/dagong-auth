package com.dagong.auth.admin;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 다공 관리자 화면이 쓰는 공통 계정 조회·조치입니다: 관리자 이름·처리자 이름, "사용자 관리"의 계정 정보·이메일로 찾기·조치 이력,
 * 막기·풀기·관리자 권한 주기·빼기. 조치는 account_admin_actions에 남깁니다. 부르는 사람이 지금도 관리자인지는 토큰 확인
 * (SecurityConfig.adminTokenValidator)이 요청마다 DB로 먼저 봅니다.
 *
 * <p>맛다공만 막으면 account_services(MATDAGONG)를, 다공 전체를 막으면 accounts를 BLOCKED로 둡니다. 로그인 중인 기기는 서비스
 * 서버가 요청마다 묻는 로그인 확인(/api/v1/matdagong/session, 30초 기억)에서 끊깁니다. 자기 계정과 관리자 계정은 막지 않고,
 * 자기 관리자 권한은 빼지 않습니다(관리자가 한 명도 남지 않는 일을 막음).
 */
@Service
@Transactional
public class AdminAccountService {
    /** 한 번에 묻는 계정 수 상한입니다. 관리자 목록 한 묶음보다 넉넉합니다. */
    static final int MAX_IDS = 100;

    static final int MAX_REASON_LENGTH = 500;
    private static final String MATDAGONG = "MATDAGONG";

    private final JdbcTemplate jdbc;

    public AdminAccountService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 막는 범위입니다. MATDAGONG은 맛다공만, ALL은 다공 계정 전체(여다공 포함)입니다. */
    public enum BlockScope {
        MATDAGONG,
        ALL
    }

    /**
     * 사용자 관리 목록·상세에 보일 공통 계정 정보입니다. 막은 이유(blockReason)·마지막 로그인(lastLoginAt)도 상세에 보여 줍니다
     * (2026-12-18 사용자 결정, 관리자 화면 UsersView).
     *
     * @param maskedEmail 가입할 때 적은 이메일을 가린 값("ho***@kakao.com"), 적지 않았으면 null
     * @param blockScope 막혀 있으면 범위(전체가 막혔으면 ALL), 아니면 null
     */
    public record AccountInfo(
            UUID accountId,
            List<String> loginProviders,
            String maskedEmail,
            BlockScope blockScope,
            OffsetDateTime blockedAt,
            String blockReason,
            OffsetDateTime lastLoginAt,
            boolean isAdmin) {}

    /**
     * 계정 조치 이력 한 줄입니다(svcCd가 null이면 다공 전체). svcCd·reason은 관리자 화면 상세가 막은 범위·이유로 보여 줍니다
     * (2026-12-18 사용자 결정).
     */
    public record AccountAction(String actionCd, String svcCd, String reason, UUID adminId, OffsetDateTime actionAt) {}

    /** 관리자 화면 위쪽에 보일 이름입니다. 공통 계정 이름(소셜 별명)이 없으면 name은 null입니다. */
    public record AdminProfile(UUID accountId, String name) {}

    @Transactional(readOnly = true)
    public AdminProfile adminProfile(UUID accountId) {
        // 이름이 NULL인 행도 있으므로 stream().findFirst()(NULL이면 NPE)를 쓰지 않습니다.
        List<String> names =
                jdbc.queryForList("SELECT user_nm FROM accounts WHERE user_id = ?", String.class, accountId);
        return new AdminProfile(accountId, names.isEmpty() ? null : names.get(0));
    }

    /**
     * 계정 UUID별 공통 계정 이름입니다. 각 서비스 DB는 처리한 관리자를 계정 UUID로만 남기므로 "처리 끝" 목록에 보일 이름을 여기서
     * 읽습니다. 이름이 없거나 없는 계정은 빠집니다.
     */
    @Transactional(readOnly = true)
    public Map<UUID, String> names(List<UUID> ids) {
        requireFewIds(ids);
        Map<UUID, String> names = new LinkedHashMap<>();
        if (ids.isEmpty()) return names;
        jdbc.query(
                "SELECT user_id, user_nm FROM accounts WHERE user_id = ANY(?::uuid[]) AND user_nm IS NOT NULL",
                rs -> {
                    names.put(rs.getObject("user_id", UUID.class), rs.getString("user_nm"));
                },
                (Object) ids.toArray(UUID[]::new));
        return names;
    }

    @Transactional(readOnly = true)
    public List<AccountInfo> accounts(List<UUID> ids) {
        requireFewIds(ids);
        if (ids.isEmpty()) return List.of();
        UUID[] idArray = ids.toArray(UUID[]::new);
        Map<UUID, List<String>> providers = new LinkedHashMap<>();
        jdbc.query(
                """
                SELECT user_id, provider_cd FROM social_identities
                WHERE user_id = ANY(?::uuid[]) AND unlink_dt IS NULL
                ORDER BY reg_dt
                """,
                rs -> {
                    providers
                            .computeIfAbsent(rs.getObject("user_id", UUID.class), id -> new ArrayList<>())
                            .add(rs.getString("provider_cd"));
                },
                (Object) idArray);
        // 서비스 막힘의 시각·이유는 계정 조치 이력의 마지막 BLOCK에서 읽습니다(account_services에는 칸이 없음).
        return jdbc.query(
                """
                SELECT a.user_id, a.email, a.user_st, a.block_dt, a.block_rsn, a.last_login_dt, s.svc_st,
                       last_block.action_dt AS svc_block_dt, last_block.rsn AS svc_block_rsn,
                       EXISTS (SELECT 1 FROM account_roles r
                               WHERE r.user_id = a.user_id AND r.role_cd = 'ADMIN' AND r.role_st = 'ACTIVE') AS is_admin
                FROM accounts a
                LEFT JOIN account_services s ON s.user_id = a.user_id AND s.svc_cd = 'MATDAGONG'
                LEFT JOIN LATERAL (
                    SELECT action_dt, rsn FROM account_admin_actions x
                    WHERE x.user_id = a.user_id AND x.svc_cd = 'MATDAGONG' AND x.action_cd = 'BLOCK'
                    ORDER BY action_dt DESC LIMIT 1
                ) last_block ON s.svc_st = 'BLOCKED'
                WHERE a.user_id = ANY(?::uuid[])
                """,
                (rs, row) -> {
                    UUID id = rs.getObject("user_id", UUID.class);
                    boolean isAllBlocked = "BLOCKED".equals(rs.getString("user_st"));
                    boolean isServiceBlocked = "BLOCKED".equals(rs.getString("svc_st"));
                    BlockScope scope = isAllBlocked ? BlockScope.ALL : isServiceBlocked ? BlockScope.MATDAGONG : null;
                    return new AccountInfo(
                            id,
                            providers.getOrDefault(id, List.of()),
                            maskEmail(rs.getString("email")),
                            scope,
                            rs.getObject(isAllBlocked ? "block_dt" : "svc_block_dt", OffsetDateTime.class),
                            scope == null ? null : rs.getString(isAllBlocked ? "block_rsn" : "svc_block_rsn"),
                            rs.getObject("last_login_dt", OffsetDateTime.class),
                            rs.getBoolean("is_admin"));
                },
                (Object) idArray);
    }

    /** 가입할 때 적은 이메일에 이 글자가 들어간 맛다공 가입 계정입니다(최대 MAX_IDS명). */
    @Transactional(readOnly = true)
    public List<UUID> searchByEmail(String text) {
        String query = text == null ? "" : text.strip().toLowerCase();
        if (query.length() < 2) return List.of();
        String pattern = "%" + query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return jdbc.query(
                """
                SELECT a.user_id FROM accounts a
                JOIN account_services s ON s.user_id = a.user_id AND s.svc_cd = 'MATDAGONG'
                WHERE lower(a.email) LIKE ? ESCAPE '\\'
                ORDER BY a.reg_dt DESC
                LIMIT ?
                """,
                (rs, row) -> rs.getObject("user_id", UUID.class),
                pattern,
                MAX_IDS);
    }

    @Transactional(readOnly = true)
    public List<AccountAction> actions(UUID accountId) {
        return jdbc.query(
                """
                SELECT action_cd, svc_cd, rsn, admin_id, action_dt FROM account_admin_actions
                WHERE user_id = ? ORDER BY action_dt DESC LIMIT 50
                """,
                (rs, row) -> new AccountAction(
                        rs.getString("action_cd"),
                        rs.getString("svc_cd"),
                        rs.getString("rsn"),
                        rs.getObject("admin_id", UUID.class),
                        rs.getObject("action_dt", OffsetDateTime.class)),
                accountId);
    }

    public void block(UUID adminId, UUID accountId, BlockScope scope, String reason) {
        String memo = reason == null ? "" : reason.strip();
        if (memo.isEmpty()) throw badRequest("막는 이유를 적어 주세요.");
        if (memo.length() > MAX_REASON_LENGTH) throw badRequest("막는 이유는 %d자까지 적을 수 있어요.".formatted(MAX_REASON_LENGTH));
        if (adminId.equals(accountId)) throw badRequest("내 계정은 막을 수 없어요.");
        requireAccount(accountId);
        if (isAdmin(accountId)) throw conflict("관리자 계정은 막을 수 없어요. 먼저 관리자 권한을 빼 주세요.");
        int changed;
        if (scope == BlockScope.ALL) {
            changed = jdbc.update(
                    """
                    UPDATE accounts SET user_st = 'BLOCKED', block_dt = now(), block_rsn = ?, upd_dt = now()
                    WHERE user_id = ? AND user_st = 'ACTIVE'
                    """,
                    memo,
                    accountId);
        } else {
            changed = jdbc.update(
                    """
                    UPDATE account_services SET svc_st = 'BLOCKED'
                    WHERE user_id = ? AND svc_cd = 'MATDAGONG' AND svc_st = 'ACTIVE'
                    """,
                    accountId);
            if (changed == 0 && !hasMatdagongRow(accountId)) throw conflict("맛다공에 가입한 계정만 막을 수 있어요.");
        }
        // 이미 막혀 있으면(두 번 누름) 이력을 다시 남기지 않습니다.
        if (changed > 0) record(accountId, adminId, "BLOCK", scope == BlockScope.ALL ? null : MATDAGONG, memo);
    }

    /** 맛다공만 막힘과 다공 전체 막힘을 모두 풉니다. 막혀 있지 않으면 아무 일도 하지 않습니다. */
    public void unblock(UUID adminId, UUID accountId) {
        requireAccount(accountId);
        int all = jdbc.update(
                """
                UPDATE accounts SET user_st = 'ACTIVE', block_dt = NULL, block_rsn = NULL, upd_dt = now()
                WHERE user_id = ? AND user_st = 'BLOCKED'
                """,
                accountId);
        if (all > 0) record(accountId, adminId, "UNBLOCK", null, null);
        int service = jdbc.update(
                """
                UPDATE account_services SET svc_st = 'ACTIVE'
                WHERE user_id = ? AND svc_cd = 'MATDAGONG' AND svc_st = 'BLOCKED'
                """,
                accountId);
        if (service > 0) record(accountId, adminId, "UNBLOCK", MATDAGONG, null);
    }

    public void grantAdmin(UUID adminId, UUID accountId) {
        Boolean isActive = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM accounts WHERE user_id = ? AND user_st = 'ACTIVE')",
                Boolean.class,
                accountId);
        if (!Boolean.TRUE.equals(isActive)) throw conflict("막힌 계정에는 관리자 권한을 줄 수 없어요.");
        if (isAdmin(accountId)) return;
        jdbc.update(
                """
                INSERT INTO account_roles (user_id, role_cd, role_st, granted_by, granted_at)
                VALUES (?, 'ADMIN', 'ACTIVE', ?, now())
                ON CONFLICT (user_id, role_cd) DO UPDATE
                SET role_st = 'ACTIVE', granted_by = EXCLUDED.granted_by, granted_at = now(), revoked_at = NULL
                """,
                accountId,
                adminId);
        record(accountId, adminId, "GRANT_ADMIN", null, null);
    }

    public void revokeAdmin(UUID adminId, UUID accountId) {
        if (adminId.equals(accountId)) throw badRequest("내 관리자 권한은 뺄 수 없어요.");
        int changed = jdbc.update(
                """
                UPDATE account_roles SET role_st = 'REVOKED', revoked_at = now()
                WHERE user_id = ? AND role_cd = 'ADMIN' AND role_st = 'ACTIVE'
                """,
                accountId);
        if (changed > 0) record(accountId, adminId, "REVOKE_ADMIN", null, null);
    }

    /** "ho***@kakao.com"처럼 앞 두 글자(짧으면 한 글자)만 남깁니다. */
    static String maskEmail(String email) {
        if (email == null || email.isBlank()) return null;
        int at = email.indexOf('@');
        if (at <= 0) return "***";
        String local = email.substring(0, at);
        int keep = local.length() > 2 ? 2 : 1;
        return local.substring(0, keep) + "***" + email.substring(at);
    }

    private static void requireFewIds(List<UUID> ids) {
        if (ids.size() > MAX_IDS) throw badRequest("한 번에 %d명까지 물을 수 있어요.".formatted(MAX_IDS));
    }

    private boolean isAdmin(UUID accountId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                """
                SELECT EXISTS (SELECT 1 FROM account_roles
                               WHERE user_id = ? AND role_cd = 'ADMIN' AND role_st = 'ACTIVE')
                """,
                Boolean.class,
                accountId));
    }

    private boolean hasMatdagongRow(UUID accountId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM account_services WHERE user_id = ? AND svc_cd = 'MATDAGONG')",
                Boolean.class,
                accountId));
    }

    private void requireAccount(UUID accountId) {
        Boolean exists = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM accounts WHERE user_id = ?)", Boolean.class, accountId);
        if (!Boolean.TRUE.equals(exists)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "없는 계정이에요.");
    }

    private void record(UUID accountId, UUID adminId, String actionCd, String svcCd, String reason) {
        jdbc.update(
                """
                INSERT INTO account_admin_actions (action_id, user_id, admin_id, action_cd, rsn, svc_cd)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                accountId,
                adminId,
                actionCd,
                reason,
                svcCd);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
