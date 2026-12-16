-- 2026-12-16 운영 전 버전 초기화: 그동안의 V1~V8을 합친 최초 구조. 이후 작은 변경은 V1_1, V1_2…, 큰 변경은 V2로 올립니다.

-- ============================================================
-- Flyway 적용 기록: DB 도구에서 역할을 바로 확인할 수 있게 설명합니다.
-- ============================================================
COMMENT ON TABLE flyway_schema_history IS 'Flyway 스키마 변경 적용 이력.';
COMMENT ON COLUMN flyway_schema_history.installed_rank IS '마이그레이션 적용 순서.';
COMMENT ON COLUMN flyway_schema_history.version IS '스키마 버전.';
COMMENT ON COLUMN flyway_schema_history.description IS '변경 내용.';
COMMENT ON COLUMN flyway_schema_history.type IS '마이그레이션 유형.';
COMMENT ON COLUMN flyway_schema_history.script IS '실행한 스크립트 이름.';
COMMENT ON COLUMN flyway_schema_history.checksum IS '스크립트 변경 확인용 체크섬.';
COMMENT ON COLUMN flyway_schema_history.installed_by IS '적용한 DB 계정.';
COMMENT ON COLUMN flyway_schema_history.installed_on IS '적용 시각.';
COMMENT ON COLUMN flyway_schema_history.execution_time IS '실행 시간(밀리초).';
COMMENT ON COLUMN flyway_schema_history.success IS '적용 성공 여부.';

-- ============================================================
-- Spring Authorization Server 표: 서비스 클라이언트 등록, 인가·토큰 기록, 사용자 동의
-- ============================================================
CREATE TABLE oauth2_registered_client (
    id VARCHAR(100) PRIMARY KEY,
    client_id VARCHAR(100) NOT NULL UNIQUE,
    client_id_issued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    client_secret VARCHAR(200),
    client_secret_expires_at TIMESTAMPTZ,
    client_name VARCHAR(200) NOT NULL,
    client_authentication_methods VARCHAR(1000) NOT NULL,
    authorization_grant_types VARCHAR(1000) NOT NULL,
    redirect_uris VARCHAR(1000),
    post_logout_redirect_uris VARCHAR(1000),
    scopes VARCHAR(1000) NOT NULL,
    client_settings VARCHAR(2000) NOT NULL,
    token_settings VARCHAR(2000) NOT NULL
);

COMMENT ON TABLE oauth2_registered_client IS '공통 인증 서버를 사용하는 서비스 클라이언트의 OAuth2 설정과 허용된 redirect URI.';
COMMENT ON COLUMN oauth2_registered_client.id IS '클라이언트 등록 레코드 내부 고유 ID.';
COMMENT ON COLUMN oauth2_registered_client.client_id IS '맛다공·여다공 등 서비스가 인증 요청에 사용하는 공개 클라이언트 ID.';
COMMENT ON COLUMN oauth2_registered_client.client_id_issued_at IS '클라이언트 ID 발급 시각.';
COMMENT ON COLUMN oauth2_registered_client.client_secret IS '기밀 클라이언트의 해시된 비밀값. 공개 웹·앱 클라이언트는 NULL일 수 있다.';
COMMENT ON COLUMN oauth2_registered_client.client_secret_expires_at IS '클라이언트 비밀값 만료 시각.';
COMMENT ON COLUMN oauth2_registered_client.client_name IS '사용자 동의 화면 등에 표시할 서비스 이름.';
COMMENT ON COLUMN oauth2_registered_client.client_authentication_methods IS '클라이언트 인증 방식 목록.';
COMMENT ON COLUMN oauth2_registered_client.authorization_grant_types IS '허용할 OAuth2 인가 방식 목록.';
COMMENT ON COLUMN oauth2_registered_client.redirect_uris IS '인가 후 허용되는 서비스 callback 주소 목록.';
COMMENT ON COLUMN oauth2_registered_client.post_logout_redirect_uris IS '로그아웃 후 허용되는 이동 주소 목록.';
COMMENT ON COLUMN oauth2_registered_client.scopes IS '클라이언트가 요청할 수 있는 권한 범위 목록.';
COMMENT ON COLUMN oauth2_registered_client.client_settings IS 'PKCE·사용자 동의 등 클라이언트 보안 설정.';
COMMENT ON COLUMN oauth2_registered_client.token_settings IS 'Access·Refresh·ID 토큰 만료 시간 등 발급 설정.';

CREATE TABLE oauth2_authorization (
    id VARCHAR(100) PRIMARY KEY,
    registered_client_id VARCHAR(100) NOT NULL REFERENCES oauth2_registered_client(id),
    principal_name VARCHAR(200) NOT NULL,
    authorization_grant_type VARCHAR(100) NOT NULL,
    authorized_scopes VARCHAR(1000),
    attributes TEXT,
    state VARCHAR(500),
    authorization_code_value TEXT,
    authorization_code_issued_at TIMESTAMPTZ,
    authorization_code_expires_at TIMESTAMPTZ,
    authorization_code_metadata TEXT,
    access_token_value TEXT,
    access_token_issued_at TIMESTAMPTZ,
    access_token_expires_at TIMESTAMPTZ,
    access_token_metadata TEXT,
    access_token_type VARCHAR(100),
    access_token_scopes VARCHAR(1000),
    oidc_id_token_value TEXT,
    oidc_id_token_issued_at TIMESTAMPTZ,
    oidc_id_token_expires_at TIMESTAMPTZ,
    oidc_id_token_metadata TEXT,
    refresh_token_value TEXT,
    refresh_token_issued_at TIMESTAMPTZ,
    refresh_token_expires_at TIMESTAMPTZ,
    refresh_token_metadata TEXT,
    user_code_value TEXT,
    user_code_issued_at TIMESTAMPTZ,
    user_code_expires_at TIMESTAMPTZ,
    user_code_metadata TEXT,
    device_code_value TEXT,
    device_code_issued_at TIMESTAMPTZ,
    device_code_expires_at TIMESTAMPTZ,
    device_code_metadata TEXT
);

CREATE INDEX idx_oauth2_authorization_client_principal
    ON oauth2_authorization (registered_client_id, principal_name);
CREATE INDEX idx_oauth2_authorization_state ON oauth2_authorization (state);
CREATE INDEX idx_oauth2_authorization_code ON oauth2_authorization (authorization_code_value);
CREATE INDEX idx_oauth2_access_token ON oauth2_authorization (access_token_value);
CREATE INDEX idx_oauth2_refresh_token ON oauth2_authorization (refresh_token_value);
CREATE INDEX idx_oauth2_id_token ON oauth2_authorization (oidc_id_token_value);
CREATE INDEX idx_oauth2_user_code ON oauth2_authorization (user_code_value);
CREATE INDEX idx_oauth2_device_code ON oauth2_authorization (device_code_value);

COMMENT ON TABLE oauth2_authorization IS 'OAuth2 인가 요청과 발급된 authorization code 및 토큰의 상태·수명 정보.';
COMMENT ON COLUMN oauth2_authorization.id IS '인가 레코드 고유 ID.';
COMMENT ON COLUMN oauth2_authorization.registered_client_id IS '인가를 요청한 등록 클라이언트의 내부 ID.';
COMMENT ON COLUMN oauth2_authorization.principal_name IS '인가를 승인한 공통 사용자 식별자.';
COMMENT ON COLUMN oauth2_authorization.authorization_grant_type IS '인가에 사용한 OAuth2 grant 유형.';
COMMENT ON COLUMN oauth2_authorization.authorized_scopes IS '사용자가 허용한 scope 목록.';
COMMENT ON COLUMN oauth2_authorization.attributes IS '인가 요청 과정에서 유지해야 하는 추가 속성.';
COMMENT ON COLUMN oauth2_authorization.state IS '인가 요청과 응답을 연결하고 위조를 방지하는 state 값.';
COMMENT ON COLUMN oauth2_authorization.authorization_code_value IS '발급된 일회용 authorization code 값.';
COMMENT ON COLUMN oauth2_authorization.authorization_code_issued_at IS 'authorization code 발급 시각.';
COMMENT ON COLUMN oauth2_authorization.authorization_code_expires_at IS 'authorization code 만료 시각.';
COMMENT ON COLUMN oauth2_authorization.authorization_code_metadata IS 'authorization code 사용·폐기 상태 메타데이터.';
COMMENT ON COLUMN oauth2_authorization.access_token_value IS '발급한 access token 값.';
COMMENT ON COLUMN oauth2_authorization.access_token_issued_at IS 'access token 발급 시각.';
COMMENT ON COLUMN oauth2_authorization.access_token_expires_at IS 'access token 만료 시각.';
COMMENT ON COLUMN oauth2_authorization.access_token_metadata IS 'access token 사용·폐기 상태 메타데이터.';
COMMENT ON COLUMN oauth2_authorization.access_token_type IS 'access token 유형.';
COMMENT ON COLUMN oauth2_authorization.access_token_scopes IS 'access token에 포함된 권한 범위.';
COMMENT ON COLUMN oauth2_authorization.oidc_id_token_value IS '발급한 OpenID Connect ID token 값.';
COMMENT ON COLUMN oauth2_authorization.oidc_id_token_issued_at IS 'ID token 발급 시각.';
COMMENT ON COLUMN oauth2_authorization.oidc_id_token_expires_at IS 'ID token 만료 시각.';
COMMENT ON COLUMN oauth2_authorization.oidc_id_token_metadata IS 'ID token 사용·폐기 상태 메타데이터.';
COMMENT ON COLUMN oauth2_authorization.refresh_token_value IS '발급한 refresh token 값.';
COMMENT ON COLUMN oauth2_authorization.refresh_token_issued_at IS 'refresh token 발급 시각.';
COMMENT ON COLUMN oauth2_authorization.refresh_token_expires_at IS 'refresh token 만료 시각.';
COMMENT ON COLUMN oauth2_authorization.refresh_token_metadata IS 'refresh token 사용·폐기 상태 메타데이터.';
COMMENT ON COLUMN oauth2_authorization.user_code_value IS 'Device Authorization Grant에서 발급하는 사용자 코드.';
COMMENT ON COLUMN oauth2_authorization.user_code_issued_at IS '사용자 코드 발급 시각.';
COMMENT ON COLUMN oauth2_authorization.user_code_expires_at IS '사용자 코드 만료 시각.';
COMMENT ON COLUMN oauth2_authorization.user_code_metadata IS '사용자 코드 상태 메타데이터.';
COMMENT ON COLUMN oauth2_authorization.device_code_value IS 'Device Authorization Grant에서 발급하는 장치 코드.';
COMMENT ON COLUMN oauth2_authorization.device_code_issued_at IS '장치 코드 발급 시각.';
COMMENT ON COLUMN oauth2_authorization.device_code_expires_at IS '장치 코드 만료 시각.';
COMMENT ON COLUMN oauth2_authorization.device_code_metadata IS '장치 코드 상태 메타데이터.';

CREATE TABLE oauth2_authorization_consent (
    registered_client_id VARCHAR(100) NOT NULL REFERENCES oauth2_registered_client(id),
    principal_name VARCHAR(200) NOT NULL,
    authorities VARCHAR(1000) NOT NULL,
    PRIMARY KEY (registered_client_id, principal_name)
);

COMMENT ON TABLE oauth2_authorization_consent IS '사용자가 서비스 클라이언트에 허용한 scope와 권한 동의 내역.';
COMMENT ON COLUMN oauth2_authorization_consent.registered_client_id IS '동의를 받은 서비스 클라이언트 내부 ID.';
COMMENT ON COLUMN oauth2_authorization_consent.principal_name IS '동의한 공통 사용자 식별자.';
COMMENT ON COLUMN oauth2_authorization_consent.authorities IS '사용자가 해당 서비스에 허용한 권한 목록.';

-- ============================================================
-- 공통 계정: 소셜 ID로 식별하고, 이메일과 본인 확인 정보는 선택적으로 연결합니다.
-- 표시 이름은 소셜 별명이 없으면 비워 두고 서비스 가입 때 사용자가 정한 닉네임으로 채웁니다.
-- ============================================================
CREATE TABLE accounts (
    user_id UUID PRIMARY KEY,
    email VARCHAR(320),
    email_vrf_dt TIMESTAMPTZ,
    phone_no VARCHAR(32),
    phone_vrf_dt TIMESTAMPTZ,
    ci_hash VARCHAR(128),
    ci_vrf_dt TIMESTAMPTZ,
    user_nm VARCHAR(80),
    user_st VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    reg_dt TIMESTAMPTZ NOT NULL DEFAULT now(),
    upd_dt TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_login_dt TIMESTAMPTZ,
    del_req_dt TIMESTAMPTZ,
    del_dt TIMESTAMPTZ,
    block_dt TIMESTAMPTZ,
    block_end_dt TIMESTAMPTZ,
    block_rsn VARCHAR(500),
    CONSTRAINT ck_accounts_user_st CHECK (user_st IN ('ACTIVE', 'BLOCKED', 'DELETION_PENDING', 'DELETED')),
    CONSTRAINT ck_accounts_del_dt CHECK ((user_st <> 'DELETED') OR del_dt IS NOT NULL)
);

-- 본인 확인 정보는 향후 휴대폰 인증을 도입할 때만 채우며, CI 원문은 보관하지 않습니다.
CREATE UNIQUE INDEX uk_accounts_ci_hash ON accounts (ci_hash) WHERE ci_hash IS NOT NULL;
CREATE UNIQUE INDEX uk_accounts_verified_phone ON accounts (phone_no)
    WHERE phone_no IS NOT NULL AND phone_vrf_dt IS NOT NULL;

COMMENT ON TABLE accounts IS '맛다공과 여다공이 함께 사용하는 공통 사용자 계정.';
COMMENT ON COLUMN accounts.user_id IS '서비스 간 공통 사용자를 식별하는 UUID.';
COMMENT ON COLUMN accounts.email IS '사용자가 선택적으로 등록하는 연락 이메일. 로그인 식별자로 쓰지 않는다.';
COMMENT ON COLUMN accounts.email_vrf_dt IS '사용자 이메일 확인 시각. 미확인 또는 미등록이면 NULL.';
COMMENT ON COLUMN accounts.phone_no IS '향후 휴대폰 본인 확인에 사용할 번호.';
COMMENT ON COLUMN accounts.phone_vrf_dt IS '휴대폰 번호 본인 확인 시각.';
COMMENT ON COLUMN accounts.ci_hash IS '향후 본인 확인에서 중복 가입을 막기 위한 CI 비밀키 해시. CI 원문은 저장하지 않는다.';
COMMENT ON COLUMN accounts.ci_vrf_dt IS 'CI 기반 본인 확인 시각.';
COMMENT ON COLUMN accounts.user_nm IS '공통 계정의 표시 이름. 처음 로그인 때 소셜 별명으로 채우고(없으면 NULL), 서비스 가입 때 사용자가 정한 닉네임으로 바꾼다.';
COMMENT ON COLUMN accounts.user_st IS '계정 상태: ACTIVE, BLOCKED, DELETION_PENDING, DELETED.';
COMMENT ON COLUMN accounts.reg_dt IS '계정 생성 시각.';
COMMENT ON COLUMN accounts.upd_dt IS '계정 정보 수정 시각.';
COMMENT ON COLUMN accounts.last_login_dt IS '가장 최근 공통 로그인 성공 시각.';
COMMENT ON COLUMN accounts.del_req_dt IS '계정 탈퇴 요청 시각.';
COMMENT ON COLUMN accounts.del_dt IS '계정 탈퇴 완료 시각.';
COMMENT ON COLUMN accounts.block_dt IS '계정 전체 차단 시작 시각.';
COMMENT ON COLUMN accounts.block_end_dt IS '계정 전체 차단 해제 예정 시각. 영구 차단이면 NULL.';
COMMENT ON COLUMN accounts.block_rsn IS '현재 계정 전체 차단 사유.';

-- ============================================================
-- 소셜 로그인 연결: 소셜 이메일은 계정 연락처로 쓰지 않으므로 보관하지 않습니다.
-- 프로필 사진 주소는 사진 제공에 동의했을 때만 받고 로그인마다 그때 받은 값으로 바꿉니다.
-- 서비스(맛다공)는 가입할 때 이 주소의 사진을 한 번 내려받아 자기 프로필 사진으로 저장합니다.
-- ============================================================
CREATE TABLE social_identities (
    social_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES accounts(user_id),
    provider_cd VARCHAR(32) NOT NULL,
    provider_uid VARCHAR(255) NOT NULL,
    reg_dt TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_auth_dt TIMESTAMPTZ,
    unlink_dt TIMESTAMPTZ,
    profile_img_url VARCHAR(1000)
);
CREATE INDEX idx_social_user ON social_identities(user_id);
CREATE UNIQUE INDEX uk_social_provider_active ON social_identities (provider_cd, provider_uid)
    WHERE unlink_dt IS NULL;

COMMENT ON TABLE social_identities IS '소셜 제공자 계정과 공통 계정의 연결.';
COMMENT ON COLUMN social_identities.social_id IS '소셜 계정 연결 레코드 UUID.';
COMMENT ON COLUMN social_identities.user_id IS '연결된 공통 사용자 ID.';
COMMENT ON COLUMN social_identities.provider_cd IS '소셜 제공자 코드. 예: KAKAO, NAVER.';
COMMENT ON COLUMN social_identities.provider_uid IS '소셜 제공자가 발급한 사용자 고유 ID.';
COMMENT ON COLUMN social_identities.reg_dt IS '소셜 계정 연결 시각.';
COMMENT ON COLUMN social_identities.last_auth_dt IS '해당 소셜 계정의 최근 인증 성공 시각.';
COMMENT ON COLUMN social_identities.unlink_dt IS '소셜 연결 해제 시각. NULL인 연결만 로그인에 사용할 수 있다.';
COMMENT ON COLUMN social_identities.profile_img_url IS
    '마지막 로그인 때 소셜 제공자가 준 프로필 사진 주소(https). 사진 제공에 동의하지 않았거나 기본 사진이면 NULL.';

-- ============================================================
-- 서비스별 가입: 공통 계정에서 맛다공·여다공 이용 현황을 따로 확인합니다.
-- ============================================================
CREATE TABLE account_services (
    membership_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES accounts(user_id),
    svc_cd VARCHAR(32) NOT NULL,
    svc_st VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    join_dt TIMESTAMPTZ NOT NULL DEFAULT now(),
    del_req_dt TIMESTAMPTZ,
    del_dt TIMESTAMPTZ,
    last_access_dt TIMESTAMPTZ,
    CONSTRAINT uk_account_services_user_svc UNIQUE (user_id, svc_cd),
    CONSTRAINT ck_account_services_svc_cd CHECK (svc_cd IN ('MATDAGONG', 'YEODAGONG')),
    CONSTRAINT ck_account_services_svc_st CHECK (
        svc_st IN ('ACTIVE', 'WITHDRAWAL_PENDING', 'WITHDRAWN', 'BLOCKED')
    ),
    CONSTRAINT ck_account_services_del_dt CHECK (
        (svc_st <> 'WITHDRAWN') OR del_dt IS NOT NULL
    )
);

CREATE INDEX idx_account_services_svc_st ON account_services (svc_cd, svc_st, user_id);

COMMENT ON TABLE account_services IS '공통 계정의 서비스별 가입·탈퇴·이용 상태.';
COMMENT ON COLUMN account_services.membership_id IS '서비스 가입 레코드 UUID.';
COMMENT ON COLUMN account_services.user_id IS '서비스에 가입한 공통 사용자 ID.';
COMMENT ON COLUMN account_services.svc_cd IS '서비스 코드: MATDAGONG 또는 YEODAGONG.';
COMMENT ON COLUMN account_services.svc_st IS '서비스 내 상태: ACTIVE, WITHDRAWAL_PENDING, WITHDRAWN, BLOCKED.';
COMMENT ON COLUMN account_services.join_dt IS '서비스 가입 시각.';
COMMENT ON COLUMN account_services.del_req_dt IS '서비스 탈퇴 요청 시각.';
COMMENT ON COLUMN account_services.del_dt IS '서비스 탈퇴 완료 시각.';
COMMENT ON COLUMN account_services.last_access_dt IS '해당 서비스의 최근 접속 시각.';

-- ============================================================
-- 관리자 조치 이력: 현재 상태와 별도로 보관해 차단·탈퇴 이력을 추적합니다.
-- ============================================================
CREATE TABLE account_admin_actions (
    action_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES accounts(user_id),
    admin_id VARCHAR(160) NOT NULL,
    action_cd VARCHAR(32) NOT NULL,
    rsn VARCHAR(500),
    action_dt TIMESTAMPTZ NOT NULL DEFAULT now(),
    svc_cd VARCHAR(32),
    CONSTRAINT ck_account_admin_action_cd CHECK (
        action_cd IN ('BLOCK', 'UNBLOCK', 'REQUEST_DELETION', 'COMPLETE_DELETION', 'RESTORE')
    ),
    CONSTRAINT ck_account_admin_action_svc CHECK (
        svc_cd IS NULL OR svc_cd IN ('MATDAGONG', 'YEODAGONG')
    ),
    CONSTRAINT fk_account_admin_action_svc FOREIGN KEY (user_id, svc_cd)
        REFERENCES account_services (user_id, svc_cd)
);
CREATE INDEX idx_account_admin_actions_user_dt ON account_admin_actions (user_id, action_dt DESC);

COMMENT ON TABLE account_admin_actions IS '관리자가 수행한 계정 전체·서비스별 조치 이력.';
COMMENT ON COLUMN account_admin_actions.action_id IS '관리자 조치 이력 UUID.';
COMMENT ON COLUMN account_admin_actions.user_id IS '조치 대상 공통 사용자 ID.';
COMMENT ON COLUMN account_admin_actions.admin_id IS '조치를 수행한 관리자 ID.';
COMMENT ON COLUMN account_admin_actions.action_cd IS '조치 코드: BLOCK, UNBLOCK, REQUEST_DELETION, COMPLETE_DELETION, RESTORE.';
COMMENT ON COLUMN account_admin_actions.rsn IS '조치 사유.';
COMMENT ON COLUMN account_admin_actions.action_dt IS '조치가 기록된 시각.';
COMMENT ON COLUMN account_admin_actions.svc_cd IS '대상 서비스 코드. NULL이면 계정 전체 대상.';

-- ============================================================
-- 계정 권한: 관리자와 슈퍼 맛객 권한은 공통 계정에서 관리하고 access token에 서명해 전달합니다.
-- ============================================================
CREATE TABLE account_roles (
    user_id UUID NOT NULL REFERENCES accounts(user_id) ON DELETE CASCADE,
    role_cd VARCHAR(24) NOT NULL,
    role_st VARCHAR(12) NOT NULL DEFAULT 'ACTIVE',
    granted_by UUID REFERENCES accounts(user_id),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at TIMESTAMPTZ,
    PRIMARY KEY (user_id, role_cd),
    CONSTRAINT ck_account_roles_role CHECK (role_cd IN ('ADMIN', 'SUPER_TASTER')),
    CONSTRAINT ck_account_roles_status CHECK (role_st IN ('ACTIVE', 'REVOKED')),
    CONSTRAINT ck_account_roles_revoked_at CHECK ((role_st <> 'REVOKED') OR revoked_at IS NOT NULL)
);

CREATE INDEX idx_account_roles_active_user
    ON account_roles (user_id, role_cd) WHERE role_st = 'ACTIVE';

COMMENT ON TABLE account_roles IS '공통 계정의 관리자·슈퍼 맛객 권한과 부여·회수 이력.';
COMMENT ON COLUMN account_roles.user_id IS '권한을 부여받은 공통 계정 UUID.';
COMMENT ON COLUMN account_roles.role_cd IS '권한 종류: ADMIN 또는 SUPER_TASTER.';
COMMENT ON COLUMN account_roles.role_st IS '권한 상태: ACTIVE 또는 REVOKED.';
COMMENT ON COLUMN account_roles.granted_by IS '권한을 부여한 관리자 계정 UUID.';
COMMENT ON COLUMN account_roles.granted_at IS '권한을 부여한 시각.';
COMMENT ON COLUMN account_roles.revoked_at IS '권한을 회수한 시각.';

-- ============================================================
-- 맛다공 기기별 로그인: 인가 기록마다 어느 기기에서 했는지 남기고, 같은 종류(휴대폰·PC)의 기기는 계정마다 하나만 로그인합니다.
-- oauth2_authorization 행은 Spring Authorization Server가 관리하므로 외래 키를 두지 않고, 활성 여부는 조회할 때 이어 봅니다.
-- ============================================================
CREATE TABLE matdagong_device_logins (
    authorization_id VARCHAR(100) PRIMARY KEY,
    user_id UUID NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    device_type VARCHAR(10) NOT NULL,
    reg_dt TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_matdagong_device_logins_type CHECK (device_type IN ('MOBILE', 'PC'))
);

CREATE INDEX idx_matdagong_device_logins_user ON matdagong_device_logins (user_id, device_type);
CREATE INDEX idx_matdagong_device_logins_device ON matdagong_device_logins (device_id);

COMMENT ON TABLE matdagong_device_logins IS '맛다공 로그인(oauth2_authorization 행)을 한 기기. 같은 종류의 다른 기기에서 로그인하면 이전 기기 행과 인가 기록을 지운다.';
COMMENT ON COLUMN matdagong_device_logins.authorization_id IS 'oauth2_authorization.id. 인가 기록이 지워지거나 만료되면 그 기기는 로그인 중이 아니다.';
COMMENT ON COLUMN matdagong_device_logins.user_id IS '로그인한 공통 계정 ID(accounts.user_id).';
COMMENT ON COLUMN matdagong_device_logins.device_id IS '인증 서버가 브라우저에 심은 기기 쿠키(dagong_device) 값. 같은 브라우저의 여러 탭은 같은 기기다.';
COMMENT ON COLUMN matdagong_device_logins.device_type IS '로그인 때 브라우저 정보로 나눈 기기 종류: MOBILE(휴대폰·태블릿), PC.';
COMMENT ON COLUMN matdagong_device_logins.reg_dt IS '이 기기로 맛다공에 로그인(인가 기록 생성)한 시각.';

-- ============================================================
-- 맛다공 기기 로그아웃 안내: 다른 기기의 로그인 때문에 로그아웃된 기기입니다.
-- 그 기기가 다음에 로그인 화면을 열 때 한 번 안내하고 지웁니다.
-- ============================================================
CREATE TABLE matdagong_device_signouts (
    device_id VARCHAR(64) PRIMARY KEY,
    signed_out_dt TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE matdagong_device_signouts IS '다른 기기 로그인으로 로그아웃된 기기. 로그인 화면이 "다른 기기에서 로그인되어 로그아웃됐어요"를 한 번 보이고 지운다.';
COMMENT ON COLUMN matdagong_device_signouts.device_id IS '로그아웃된 기기의 기기 쿠키 값.';
COMMENT ON COLUMN matdagong_device_signouts.signed_out_dt IS
    '다른 기기 로그인 때문에 이 기기를 로그아웃시킨 시각. 이 기기가 로그인 화면을 열어 안내를 보면 행을 지운다.';
