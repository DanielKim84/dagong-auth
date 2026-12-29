package com.dagong.auth.account;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 맛다공 가입 API의 요청·응답 자료형입니다. */
public final class MembershipModels {
    static final String DISPLAY_NAME_MESSAGE = "닉네임은 1~80자로 입력해 주세요.";
    static final String EMAIL_MESSAGE = "이메일 주소를 확인해 주세요.";
    static final String AGREED_MESSAGE = "만 14세 이상 확인과 약관 동의가 필요해요.";

    private MembershipModels() {}

    /**
     * 맛다공 가입 상태입니다.
     *
     * @param displayName 공통 계정 이름. 소셜 별명을 받지 못했고 아직 가입 전이면 null이고, 가입 화면은 닉네임 칸을 비워 둡니다.
     * @param registered 맛다공 서비스 상태(svc_st)가 ACTIVE일 때만 true입니다. 차단(BLOCKED)은 이 응답 대신 403입니다.
     * @param loginProviders 이 계정에 연결된 소셜 제공자 코드(KAKAO, NAVER). 설정 화면의 연결된 계정에 씁니다.
     * @param profileImageUrl 마지막 로그인 때 소셜 제공자가 준 프로필 사진 주소. 사진 제공에 동의하지 않았거나 기본 사진이면
     *     null입니다. 맛다공 가입 화면이 이 사진을 프로필 사진으로 가져옵니다.
     */
    public record MembershipStatus(
            String displayName,
            String email,
            boolean registered,
            List<String> loginProviders,
            String profileImageUrl) {}

    /**
     * 가입 화면의 입력입니다. 검사 전에 앞뒤 공백을 지우고, 빈 이메일은 입력하지 않은 것으로 봅니다.
     *
     * @param displayName 닉네임. 공백을 지운 뒤 1~80자여야 합니다.
     * @param email 연락처 이메일. 없으면 null입니다.
     * @param agreed 가입 1단계의 필수 동의 세 줄(만 14세 이상 · 이용약관 · 개인정보 처리방침)을 모두 체크했는지. 화면은 셋을
     *     모두 체크해야 넘어가므로 하나로 받고, true가 아니면 가입시키지 않습니다(맛다공 화면 SignupNameStep과 맞춤).
     */
    public record JoinRequest(
            @NotBlank(message = DISPLAY_NAME_MESSAGE) @Size(max = 80, message = DISPLAY_NAME_MESSAGE)
                    String displayName,
            @Size(max = 320, message = EMAIL_MESSAGE)
                    @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = EMAIL_MESSAGE)
                    String email,
            @AssertTrue(message = AGREED_MESSAGE) boolean agreed) {
        public JoinRequest {
            displayName = displayName == null ? "" : displayName.trim();
            email = email == null || email.isBlank() ? null : email.trim();
        }
    }
}
