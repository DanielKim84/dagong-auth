-- 관리자 화면 "사용자 관리" 처리 내역이 계정 조치 이력을 (조치 시각, 조치 ID) 순서로 20줄씩 이어 받으므로(2026-12-22),
-- 같은 순서의 색인으로 바꿉니다. 앞 두 칸이 옛 색인(user_id, action_dt DESC)과 같아, 막힌 맛다공 계정의 마지막 BLOCK 찾기도
-- 이 색인을 그대로 씁니다.
CREATE INDEX idx_account_admin_actions_user_dt_id ON account_admin_actions (user_id, action_dt DESC, action_id DESC);
DROP INDEX idx_account_admin_actions_user_dt;
