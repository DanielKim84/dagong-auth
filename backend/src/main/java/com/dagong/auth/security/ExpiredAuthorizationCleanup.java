package com.dagong.auth.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 만료된 인가 기록(oauth2_authorization)을 매일 새벽 지웁니다. Spring Authorization Server는 다 쓴 기록을 지우지 않아, 맛다공·관리자
 * 로그인마다 행이 쌓입니다(전에는 다른 기기 로그인·로그아웃·맛다공 탈퇴 때만 지움).
 *
 * <p>브라우저 공개 client라 refresh token이 없으므로, 인가 코드·access token·ID token이 모두 만료되면 그 기록으로는 아무것도 할 수
 * 없습니다. 토큰 시각 확인의 허용 오차(기본 60초)를 넉넉히 넘기도록 만료 뒤 한 시간이 지난 기록만 지웁니다. 인가 기록이 사라진
 * 맛다공 기기 로그인(matdagong_device_logins)도 함께 지웁니다(외래 키가 없어 따로 정리).
 */
@Component
public class ExpiredAuthorizationCleanup {
    private final JdbcTemplate jdbc;

    public ExpiredAuthorizationCleanup(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 맛다공 서버의 새벽 정리(4시 15분 알림 · 25분 활동 기록)와 겹치지 않게 4시 35분에 돕니다. 같은 4시 35분에 맛다공 장소 모듈의 맛객 기록
     * 수 맞춤(TasterRecordCounts), 4시 40분에 커뮤니티 모듈의 취향 태그 맞춤(ProfileTagSync)이 돌지만 맛다공 DB만 쓰는 일이라 이 정리와
     * 부딪히지 않습니다.
     */
    @Scheduled(cron = "0 35 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void deleteExpired() {
        // GREATEST는 NULL을 건너뛰므로 발급된 것 중 가장 늦은 만료 시각으로 봅니다. 모두 NULL인 기록은 남깁니다.
        jdbc.update(
                """
                DELETE FROM oauth2_authorization
                WHERE GREATEST(authorization_code_expires_at, access_token_expires_at, oidc_id_token_expires_at,
                               refresh_token_expires_at) < now() - interval '1 hour'
                """);
        jdbc.update(
                """
                DELETE FROM matdagong_device_logins d
                WHERE NOT EXISTS (SELECT 1 FROM oauth2_authorization a WHERE a.id = d.authorization_id)
                """);
    }
}
