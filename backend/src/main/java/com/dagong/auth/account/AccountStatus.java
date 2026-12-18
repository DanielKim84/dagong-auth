package com.dagong.auth.account;

/**
 * 맛다공과 여다공 전체에 적용되는 계정 상태입니다. 다공 계정 전체 탈퇴는 아직 없어 상태도 두지 않았습니다(만들 때 accounts.user_st
 * CHECK와 함께 더함). 맛다공만 탈퇴하는 일은 서비스 가입 상태({@link ServiceStatus})가 맡습니다.
 */
public enum AccountStatus {
    /** 로그인과 가입된 서비스 이용이 가능한 상태입니다. */
    ACTIVE,

    /** 관리자가 모든 서비스에서 로그인을 차단한 상태입니다. */
    BLOCKED
}
