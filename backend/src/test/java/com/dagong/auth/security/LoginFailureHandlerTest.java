package com.dagong.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

/** 소셜 로그인 실패 때, 로그인 전에 저장된 인가 요청이 관리자 화면 client의 것이면 오류 화면 주소에 ?service=admin을 잇는지 봅니다. */
class LoginFailureHandlerTest {
    private final AuthenticationFailureHandler handler =
            SecurityConfig.loginFailureHandler("http://localhost:5840/login?error", "dagong-admin-web");

    @Test
    void 관리자_화면_로그인이_실패하면_관리자_표시를_잇는다() throws Exception {
        assertThat(failAfterAuthorizationRequest("dagong-admin-web"))
                .isEqualTo("http://localhost:5840/login?error&service=admin");
    }

    @Test
    void 맛다공_로그인이나_저장된_요청_없는_실패는_그대로_오류_화면으로_간다() throws Exception {
        assertThat(failAfterAuthorizationRequest("matdagong-web-dev")).isEqualTo("http://localhost:5840/login?error");
        assertThat(fail(new MockHttpSession())).isEqualTo("http://localhost:5840/login?error");
    }

    private String failAfterAuthorizationRequest(String clientId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest authorize = new MockHttpServletRequest("GET", "/oauth2/authorize");
        authorize.setSession(session);
        authorize.setParameter("client_id", clientId);
        new HttpSessionRequestCache().saveRequest(authorize, new MockHttpServletResponse());
        return fail(session);
    }

    private String fail(MockHttpSession session) throws Exception {
        MockHttpServletRequest callback = new MockHttpServletRequest("GET", "/login/oauth2/code/kakao");
        callback.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationFailure(callback, response, new BadCredentialsException("소셜 로그인 실패"));
        return response.getRedirectedUrl();
    }
}
