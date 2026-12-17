package com.dagong.auth.admin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 다공 관리자 화면이 쓰는 공통 계정 조회입니다(관리자 토큰·ADMIN만, SecurityConfig.adminApiSecurityFilterChain).
 * 각 서비스 DB는 처리한 관리자를 계정 UUID로만 남기므로, "처리 끝" 목록에 보일 이름을 여기서 읽습니다.
 */
@RestController
public class AdminAccountController {
    /** 한 번에 묻는 계정 수 상한입니다. 관리자 목록 한 묶음(사진 40장)의 처리자보다 넉넉합니다. */
    private static final int MAX_IDS = 100;

    private final JdbcTemplate jdbc;

    public AdminAccountController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 계정 UUID별 공통 계정 이름입니다. 이름이 없거나 없는 계정은 빠집니다. */
    @GetMapping("/api/v1/admin/accounts/names")
    public Map<UUID, String> names(@RequestParam List<UUID> ids) {
        if (ids.size() > MAX_IDS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "한 번에 %d명까지 물을 수 있어요.".formatted(MAX_IDS));
        }
        Map<UUID, String> names = new LinkedHashMap<>();
        if (ids.isEmpty()) return names;
        jdbc.query(
                "SELECT user_id, user_nm FROM accounts WHERE user_id = ANY(?::uuid[]) AND user_nm IS NOT NULL",
                rs -> {
                    names.put(rs.getObject("user_id", UUID.class), rs.getString("user_nm"));
                },
                (Object) ids.toArray(UUID[]::new));
        return names;
    }
}
