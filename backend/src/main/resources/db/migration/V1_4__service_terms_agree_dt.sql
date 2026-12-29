-- 맛다공 가입 1단계에서 필수 동의(만 14세 이상 · 이용약관 · 개인정보 처리방침)를 받게 되어(2026-12-29 사용자 결정), 동의한
-- 시각을 가입 행에 남깁니다. 탈퇴 뒤 다시 가입하면 그때 다시 동의받아 새 시각으로 바꿉니다. 이 버전 전에 가입한 행은 NULL입니다.
ALTER TABLE account_services ADD COLUMN terms_agree_dt TIMESTAMPTZ;

COMMENT ON COLUMN account_services.terms_agree_dt IS '가입 화면의 필수 동의(만 14세 이상·이용약관·개인정보 처리방침)를 받은 시각. 동의를 받기 전에 가입한 행은 NULL.';
