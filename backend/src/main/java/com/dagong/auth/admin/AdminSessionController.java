package com.dagong.auth.admin;

import com.dagong.auth.account.ActiveAccountChecker;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 다공 관리자 화면(dagong-admin)이 쓰는 로그인 확인 주소입니다. 관리자 토큰인지(audience)와 ADMIN 권한은
 * SecurityConfig.adminApiSecurityFilterChain이 토큰 안의 권한으로 먼저 확인하고, 여기서는 계정이 막히거나 탈퇴하지 않았는지와
 * 관리자 권한이 지금도 있는지(사용자 관리에서 뺐는지)를 DB로 더 봅니다.
 */
@RestController
public class AdminSessionController {
    private final ActiveAccountChecker activeAccountChecker;
    private final JdbcTemplate jdbc;

    public AdminSessionController(ActiveAccountChecker activeAccountChecker, JdbcTemplate jdbc) {
        this.activeAccountChecker = activeAccountChecker;
        this.jdbc = jdbc;
    }

    /** 관리자 서버(dagong-admin)와 맛다공 서버의 관리자 주소가 요청을 처리하기 전에 부릅니다. DB에 아무것도 쓰지 않습니다. */
    @GetMapping("/api/v1/admin/session")
    public ResponseEntity<Void> check(@AuthenticationPrincipal Jwt jwt) {
        // 관리자 권한을 빼면 토큰(최대 30분)이 남아 있어도 여기서 막습니다.
        boolean isActive = activeAccountChecker.isActiveAdmin(jwt.getSubject());
        return ResponseEntity.status(isActive ? HttpStatus.NO_CONTENT : HttpStatus.UNAUTHORIZED)
                .build();
    }

    /** 관리자 화면 위쪽에 보일 이름입니다. 공통 계정 이름(소셜 별명)이 없으면 null입니다. */
    @GetMapping("/api/v1/admin/me")
    public AdminProfile me(@AuthenticationPrincipal Jwt jwt) {
        UUID accountId = UUID.fromString(jwt.getSubject());
        String name = jdbc
                .query(
                        "SELECT user_nm FROM accounts WHERE user_id = ?",
                        (rs, row) -> rs.getString("user_nm"),
                        accountId)
                .stream()
                .findFirst()
                .orElse(null);
        return new AdminProfile(accountId, name);
    }

    public record AdminProfile(UUID accountId, String name) {}
}
