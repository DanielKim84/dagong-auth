package com.dagong.auth.security;

import com.dagong.auth.account.ActiveAccountChecker;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * 관리자 API(/api/v1/admin/**)에 온 토큰의 주인이 지금도 관리자인지 DB로 확인합니다(계정이 막히지 않았고 account_roles ADMIN이
 * ACTIVE). 토큰 안의 roles는 발급할 때의 권한이라, 사용자 관리에서 권한을 빼거나 다공 전체를 막아도 토큰 만료(기본 30분)까지 남습니다.
 * 이 확인이 없으면 권한을 뺀 관리자가 남은 토큰으로 이 서버를 직접 불러 막기·권한 주기를 할 수 있었습니다(2026-12-18 점검).
 *
 * <p>로그인 확인 주소(/api/v1/admin/session)도 이 확인에 맡기므로 기준은 {@link ActiveAccountChecker#isActiveAdmin} 하나입니다.
 */
class ActiveAdminValidator implements OAuth2TokenValidator<Jwt> {
    private final ActiveAccountChecker activeAccountChecker;

    ActiveAdminValidator(ActiveAccountChecker activeAccountChecker) {
        this.activeAccountChecker = activeAccountChecker;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (activeAccountChecker.isActiveAdmin(jwt.getSubject())) return OAuth2TokenValidatorResult.success();
        // 오류 코드는 OAuth2 표준 값(invalid_token)을 그대로 씁니다.
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "관리자 권한이 없는 계정입니다.", null));
    }
}
