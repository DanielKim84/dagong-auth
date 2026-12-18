package com.dagong.auth.admin;

import com.dagong.auth.admin.AdminAccountService.AccountAction;
import com.dagong.auth.admin.AdminAccountService.AccountInfo;
import com.dagong.auth.admin.AdminAccountService.BlockScope;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 다공 관리자 화면이 쓰는 공통 계정 조회·조치입니다(관리자 토큰·ADMIN만, SecurityConfig.adminApiSecurityFilterChain).
 * 각 서비스 DB는 처리한 관리자를 계정 UUID로만 남기므로, "처리 끝" 목록에 보일 이름도 여기서 읽습니다.
 */
@RestController
public class AdminAccountController {
    private final JdbcTemplate jdbc;
    private final AdminAccountService accounts;

    public AdminAccountController(JdbcTemplate jdbc, AdminAccountService accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    /** 계정 UUID별 공통 계정 이름입니다. 이름이 없거나 없는 계정은 빠집니다. */
    @GetMapping("/api/v1/admin/accounts/names")
    public Map<UUID, String> names(@RequestParam List<UUID> ids) {
        AdminAccountService.requireFewIds(ids);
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

    /** 사용자 관리 목록·상세의 로그인 방법·이메일(가림)·막힘·마지막 로그인·관리자 여부입니다. */
    @GetMapping("/api/v1/admin/accounts")
    public List<AccountInfo> accounts(@RequestParam List<UUID> ids) {
        return accounts.accounts(ids);
    }

    /** 이메일로 찾기: 가입할 때 적은 이메일에 이 글자가 들어간 맛다공 계정 UUID입니다. */
    @GetMapping("/api/v1/admin/accounts/search")
    public List<UUID> search(@RequestParam String email) {
        return accounts.searchByEmail(email);
    }

    @GetMapping("/api/v1/admin/accounts/{accountId}/actions")
    public List<AccountAction> actions(@PathVariable UUID accountId) {
        return accounts.actions(accountId);
    }

    public record BlockRequest(@NotNull(message = "막을 범위를 골라 주세요.") BlockScope scope, String reason) {}

    @PostMapping("/api/v1/admin/accounts/{accountId}/block")
    public ResponseEntity<Void> block(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountId, @Valid @RequestBody BlockRequest request) {
        accounts.block(adminId(jwt), accountId, request.scope(), request.reason());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/admin/accounts/{accountId}/unblock")
    public ResponseEntity<Void> unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountId) {
        accounts.unblock(adminId(jwt), accountId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/v1/admin/accounts/{accountId}/admin")
    public ResponseEntity<Void> grantAdmin(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountId) {
        accounts.grantAdmin(adminId(jwt), accountId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/admin/accounts/{accountId}/admin")
    public ResponseEntity<Void> revokeAdmin(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountId) {
        accounts.revokeAdmin(adminId(jwt), accountId);
        return ResponseEntity.noContent().build();
    }

    private static UUID adminId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
