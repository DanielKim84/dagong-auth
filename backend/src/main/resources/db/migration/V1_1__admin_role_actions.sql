-- 관리자 화면 "사용자 관리"에서 관리자 권한을 주고 뺀 일도 계정 조치 이력에 남깁니다(2026-12-18).
ALTER TABLE account_admin_actions DROP CONSTRAINT ck_account_admin_action_cd;
ALTER TABLE account_admin_actions ADD CONSTRAINT ck_account_admin_action_cd CHECK (
    action_cd IN ('BLOCK', 'UNBLOCK', 'REQUEST_DELETION', 'COMPLETE_DELETION', 'RESTORE', 'GRANT_ADMIN', 'REVOKE_ADMIN')
);
COMMENT ON COLUMN account_admin_actions.action_cd IS
    '조치: BLOCK(막기)·UNBLOCK(풀기), GRANT_ADMIN·REVOKE_ADMIN(관리자 권한 주기·빼기), 탈퇴 처리 등. svc_cd가 NULL이면 다공 계정 전체.';
COMMENT ON COLUMN account_admin_actions.admin_id IS '조치한 관리자 계정 UUID(글자).';
