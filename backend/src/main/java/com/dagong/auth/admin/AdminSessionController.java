package com.dagong.auth.admin;

import com.dagong.auth.admin.AdminAccountService.AdminProfile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 다공 관리자 화면(dagong-admin)이 쓰는 로그인 확인과 관리자 이름입니다. */
@RestController
public class AdminSessionController {
    private final AdminAccountService accounts;

    public AdminSessionController(AdminAccountService accounts) {
        this.accounts = accounts;
    }

    /**
     * 관리자 서버(dagong-admin)와 맛다공 서버의 관리자 주소가 요청을 처리하기 전에 부르는 로그인 확인입니다. DB에 아무것도 쓰지 않습니다.
     * 관리자 토큰인지(audience)·인가 기록이 남았는지·계정이 막히지 않았고 관리자 권한이 지금도 있는지(사용자 관리에서 뺐는지)는 모든
     * 관리자 API와 같이 토큰 확인(SecurityConfig.adminTokenValidator)이 DB로 보고 아니면 401로 답하므로, 여기까지 오면 통과입니다.
     */
    @GetMapping("/api/v1/admin/session")
    public ResponseEntity<Void> check() {
        return ResponseEntity.noContent().build();
    }

    /** 관리자 화면 위쪽에 보일 이름입니다. 공통 계정 이름(소셜 별명)이 없으면 null입니다. */
    @GetMapping("/api/v1/admin/me")
    public AdminProfile me(@AuthenticationPrincipal Jwt jwt) {
        return accounts.adminProfile(AdminAccountController.adminId(jwt));
    }
}
