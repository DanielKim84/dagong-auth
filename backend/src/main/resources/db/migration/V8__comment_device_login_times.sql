-- 2026-12-16 정리: V5에서 설명을 빠뜨린 시각 칼럼에 설명을 답니다(구조는 그대로).
COMMENT ON COLUMN matdagong_device_logins.reg_dt IS '이 기기로 맛다공에 로그인(인가 기록 생성)한 시각.';
COMMENT ON COLUMN matdagong_device_signouts.signed_out_dt IS
    '다른 기기 로그인 때문에 이 기기를 로그아웃시킨 시각. 이 기기가 로그인 화면을 열어 안내를 보면 행을 지운다.';
