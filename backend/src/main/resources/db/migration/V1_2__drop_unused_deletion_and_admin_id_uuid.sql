-- 쓰지 않는 칼럼·값을 지우고 관리자 조치 이력의 관리자 ID를 UUID 칼럼으로 바꿉니다(2026-12-18).
-- 다공 계정 전체 탈퇴(accounts의 탈퇴 상태·시각, 조치 이력의 탈퇴 조치)와 기간 막기(block_end_dt)는 만든 기능이 없어 값을 넣는 코드가
-- 없었습니다. 다공 전체 탈퇴를 만들 때 그 설계에 맞춰 다시 넣습니다. 맛다공만 탈퇴하는 일은 account_services(WITHDRAWN)가 맡습니다.

-- 쓰지 않던 상태·칼럼을 지우기 전에, 혹시 들어간 값이 있으면 지우지 않고 멈춥니다(Flyway가 이 판 전체를 되돌림).
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM accounts
        WHERE user_st NOT IN ('ACTIVE', 'BLOCKED') OR del_req_dt IS NOT NULL OR del_dt IS NOT NULL
           OR block_end_dt IS NOT NULL
    ) THEN
        RAISE EXCEPTION 'accounts에 탈퇴 상태·시각이나 막기 끝 시각이 든 행이 있어 지우지 않습니다. 먼저 확인해 주세요.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM account_admin_actions
        WHERE action_cd NOT IN ('BLOCK', 'UNBLOCK', 'GRANT_ADMIN', 'REVOKE_ADMIN')
           OR admin_id !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
    ) THEN
        RAISE EXCEPTION 'account_admin_actions에 탈퇴 조치나 UUID가 아닌 관리자 ID가 든 행이 있습니다. 먼저 확인해 주세요.';
    END IF;
END
$$;

-- ============================================================
-- accounts: 다공 전체 탈퇴 상태·시각과 기간 막기 칼럼 지우기
-- ============================================================
ALTER TABLE accounts DROP CONSTRAINT ck_accounts_del_dt;
ALTER TABLE accounts DROP CONSTRAINT ck_accounts_user_st;
ALTER TABLE accounts ADD CONSTRAINT ck_accounts_user_st CHECK (user_st IN ('ACTIVE', 'BLOCKED'));
ALTER TABLE accounts DROP COLUMN del_req_dt, DROP COLUMN del_dt, DROP COLUMN block_end_dt;

COMMENT ON COLUMN accounts.user_st IS '계정 상태: ACTIVE(이용 가능), BLOCKED(관리자가 다공 전체를 막음).';
COMMENT ON COLUMN accounts.block_dt IS '다공 전체를 막은 시각. 풀면 NULL.';
COMMENT ON COLUMN accounts.block_rsn IS '다공 전체를 막은 이유. 풀면 NULL.';

-- ============================================================
-- account_admin_actions: 탈퇴 조치 값 빼기, 관리자 ID를 UUID로
-- ============================================================
ALTER TABLE account_admin_actions DROP CONSTRAINT ck_account_admin_action_cd;
ALTER TABLE account_admin_actions ADD CONSTRAINT ck_account_admin_action_cd CHECK (
    action_cd IN ('BLOCK', 'UNBLOCK', 'GRANT_ADMIN', 'REVOKE_ADMIN')
);
ALTER TABLE account_admin_actions ALTER COLUMN admin_id TYPE UUID USING admin_id::uuid;

COMMENT ON TABLE account_admin_actions IS '관리자가 다공 관리자 "사용자 관리"에서 한 계정 막기·풀기와 관리자 권한 주기·빼기 이력.';
COMMENT ON COLUMN account_admin_actions.action_cd IS
    '조치: BLOCK(막기)·UNBLOCK(풀기), GRANT_ADMIN·REVOKE_ADMIN(관리자 권한 주기·빼기).';
COMMENT ON COLUMN account_admin_actions.admin_id IS '조치한 관리자 계정 UUID(accounts.user_id).';
COMMENT ON COLUMN account_admin_actions.svc_cd IS '막기·풀기 대상 서비스 코드. NULL이면 다공 계정 전체(권한 주기·빼기도 NULL).';
