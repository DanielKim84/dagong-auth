package com.dagong.auth.admin;

import com.dagong.auth.admin.AdminAccountService.AccountInfo;
import com.dagong.auth.admin.AdminAccountService.ActionCode;
import com.dagong.auth.admin.AdminAccountService.ActionPage;
import com.dagong.auth.admin.AdminAccountService.BlockScope;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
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
 * 다공 관리자 화면이 쓰는 공통 계정 조회·조치입니다. 관리자 화면 client의 토큰이고 부르는 계정이 지금도 관리자일 때만 닿습니다
 * (SecurityConfig.adminApiSecurityFilterChain·adminTokenValidator).
 */
@RestController
public class AdminAccountController {
    private final AdminAccountService accounts;

    public AdminAccountController(AdminAccountService accounts) {
        this.accounts = accounts;
    }

    /** 서비스 DB에 UUID로만 남은 처리자의 이름입니다(한 번에 100명까지). */
    @GetMapping("/api/v1/admin/accounts/names")
    public Map<UUID, String> names(@RequestParam List<UUID> ids) {
        return accounts.names(ids);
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

    /**
     * 계정 조치 이력을 최근 순서로 20줄씩 나눠 줍니다. codes는 보일 조치 종류(예: GRANT_ADMIN,REVOKE_ADMIN)이고, cursor는 앞 묶음의
     * nextCursor입니다(첫 묶음은 비움).
     */
    @GetMapping("/api/v1/admin/accounts/{accountId}/actions")
    public ActionPage actions(
            @PathVariable UUID accountId,
            @RequestParam List<ActionCode> codes,
            @RequestParam(required = false) String cursor) {
        return accounts.actions(accountId, codes, cursor);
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

    static UUID adminId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
