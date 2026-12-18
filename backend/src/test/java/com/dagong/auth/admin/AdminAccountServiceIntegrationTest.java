package com.dagong.auth.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dagong.auth.account.AccountStatus;
import com.dagong.auth.account.ActiveAccountChecker;
import com.dagong.auth.admin.AdminAccountService.AccountInfo;
import com.dagong.auth.admin.AdminAccountService.BlockScope;
import com.dagong.auth.support.TestDatabase;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

/** 실제 PostgreSQL에서 사용자 관리의 막기·풀기·관리자 권한과, 그 결과가 로그인 확인에 바로 반영되는지 확인합니다. */
class AdminAccountServiceIntegrationTest {
    private static final UUID ADMIN = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID TASTER = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static TestDatabase database;
    private AdminAccountService service;
    private ActiveAccountChecker checker;

    @BeforeAll
    static void startDatabase() throws IOException {
        database = TestDatabase.start();
    }

    @AfterAll
    static void stopDatabase() throws IOException {
        if (database != null) database.close();
    }

    @BeforeEach
    void setUp() {
        database.truncateAccounts();
        for (UUID id : List.of(ADMIN, TASTER, OTHER)) {
            database.insertAccount(id, AccountStatus.ACTIVE);
            database.jdbc()
                    .update(
                            "INSERT INTO account_services (membership_id, user_id, svc_cd) VALUES (?, ?, 'MATDAGONG')",
                            UUID.randomUUID(),
                            id);
        }
        database.jdbc().update("INSERT INTO account_roles (user_id, role_cd) VALUES (?, 'ADMIN')", ADMIN);
        database.jdbc().update("UPDATE accounts SET email = 'hongbo@kakao.com' WHERE user_id = ?", TASTER);
        service = database.transactional(new AdminAccountService(database.jdbc()));
        checker = new ActiveAccountChecker(database.jdbc());
    }

    @Test
    void 맛다공만_막으면_맛다공_로그인_확인이_실패하고_풀면_돌아온다() {
        assertThat(checker.isActiveIn(TASTER.toString(), "MATDAGONG")).isTrue();

        service.block(ADMIN, TASTER, BlockScope.MATDAGONG, " 광고 사진 반복 ");
        service.block(ADMIN, TASTER, BlockScope.MATDAGONG, "두 번 누름");

        assertThat(checker.isActiveIn(TASTER.toString(), "MATDAGONG")).isFalse();
        // 맛다공만 막았으므로 다공 계정 자체는 그대로입니다(여다공은 이용 가능).
        assertThat(checker.isActive(TASTER)).isTrue();
        AccountInfo info = service.accounts(List.of(TASTER)).get(0);
        assertThat(info.blockScope()).isEqualTo(BlockScope.MATDAGONG);
        assertThat(info.blockReason()).isEqualTo("광고 사진 반복");
        assertThat(info.blockedAt()).isNotNull();
        assertThat(service.actions(TASTER)).hasSize(1);

        service.unblock(ADMIN, TASTER);

        assertThat(checker.isActiveIn(TASTER.toString(), "MATDAGONG")).isTrue();
        assertThat(service.accounts(List.of(TASTER)).get(0).blockScope()).isNull();
        assertThat(service.actions(TASTER))
                .extracting(AdminAccountService.AccountAction::actionCd)
                .containsExactly("UNBLOCK", "BLOCK");
    }

    @Test
    void 다공_전체를_막으면_계정이_막히고_이유가_남는다() {
        service.block(ADMIN, TASTER, BlockScope.ALL, "불법 사진");

        assertThat(checker.isActive(TASTER)).isFalse();
        assertThat(checker.isActiveIn(TASTER.toString(), "MATDAGONG")).isFalse();
        AccountInfo info = service.accounts(List.of(TASTER)).get(0);
        assertThat(info.blockScope()).isEqualTo(BlockScope.ALL);
        assertThat(info.blockReason()).isEqualTo("불법 사진");

        service.unblock(ADMIN, TASTER);
        assertThat(checker.isActive(TASTER)).isTrue();
    }

    @Test
    void 내_계정과_관리자_계정은_막지_않고_이유가_없으면_막지_않는다() {
        assertThatThrownBy(() -> service.block(ADMIN, ADMIN, BlockScope.ALL, "이유"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("내 계정");
        service.grantAdmin(ADMIN, OTHER);
        assertThatThrownBy(() -> service.block(ADMIN, OTHER, BlockScope.MATDAGONG, "이유"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("관리자 계정");
        assertThatThrownBy(() -> service.block(ADMIN, TASTER, BlockScope.MATDAGONG, "  "))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("이유");
        assertThat(checker.isActiveIn(TASTER.toString(), "MATDAGONG")).isTrue();
    }

    @Test
    void 관리자_권한을_빼면_관리자_로그인_확인이_바로_실패하고_내_권한은_못_뺀다() {
        assertThat(checker.isActiveAdmin(OTHER.toString())).isFalse();

        service.grantAdmin(ADMIN, OTHER);
        assertThat(checker.isActiveAdmin(OTHER.toString())).isTrue();
        assertThat(service.accounts(List.of(OTHER)).get(0).isAdmin()).isTrue();

        service.revokeAdmin(ADMIN, OTHER);
        assertThat(checker.isActiveAdmin(OTHER.toString())).isFalse();
        assertThat(service.actions(OTHER))
                .extracting(AdminAccountService.AccountAction::actionCd)
                .containsExactly("REVOKE_ADMIN", "GRANT_ADMIN");

        assertThatThrownBy(() -> service.revokeAdmin(ADMIN, ADMIN))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("내 관리자 권한");
        assertThat(checker.isActiveAdmin(ADMIN.toString())).isTrue();
    }

    @Test
    void 조치_이력의_처리자는_UUID로_남고_이름으로_바꿔_읽는다() {
        database.jdbc().update("UPDATE accounts SET user_nm = '운영자' WHERE user_id = ?", ADMIN);
        database.jdbc().update("UPDATE accounts SET user_nm = NULL WHERE user_id = ?", OTHER);
        service.block(ADMIN, TASTER, BlockScope.ALL, "불법 사진");

        assertThat(service.actions(TASTER).get(0).adminId()).isEqualTo(ADMIN);
        // 이름이 없는 계정과 없는 계정은 빠집니다.
        assertThat(service.names(List.of(ADMIN, OTHER, UUID.randomUUID()))).containsOnlyKeys(ADMIN);
        assertThat(service.adminProfile(ADMIN).name()).isEqualTo("운영자");
        assertThat(service.adminProfile(OTHER).name()).isNull();
    }

    @Test
    void 이메일은_가려서_보이고_이메일_일부로_찾는다() {
        assertThat(service.accounts(List.of(TASTER)).get(0).maskedEmail()).isEqualTo("ho***@kakao.com");
        assertThat(service.accounts(List.of(OTHER)).get(0).maskedEmail()).isNull();
        assertThat(service.searchByEmail("HONGBO@")).containsExactly(TASTER);
        assertThat(service.searchByEmail("%")).isEmpty();
        assertThat(AdminAccountService.maskEmail("ab@x.com")).isEqualTo("a***@x.com");
    }
}
