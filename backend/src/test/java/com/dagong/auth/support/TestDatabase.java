package com.dagong.auth.support;

import com.dagong.auth.account.AccountStatus;
import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/**
 * DB 테스트용 빈 DB입니다. 테스트 클래스의 @BeforeAll에서 한 번 준비해 실제 Flyway 마이그레이션을 적용하고, 테스트마다
 * {@link #truncateAccounts()}로 비웁니다.
 *
 * <p>보통은 embedded PostgreSQL을 띄웁니다. 회사 PC는 관리자 권한 셸에서 PostgreSQL이 뜨지 않으므로, 환경 변수 TEST_DB_URL이
 * 있으면 원격 테스트 전용 DB(Neon dagong_auth_test, 개발 DB와 분리)의 {@link #SCHEMA} 스키마를 씁니다. 원격은 마이그레이션이
 * 느려 테스트 실행(JVM)마다 한 번만 스키마를 새로 만들고, 마이그레이션이 넣은 기본 데이터는 옆 스키마(_seed)에 복사해 둡니다.
 * 그 뒤 테스트 클래스마다 모든 테이블을 비우고 기본 데이터를 되돌려 갓 마이그레이션한 DB와 같게 시작합니다. 이 변수는
 * backend/build.gradle이 루트 .env를 읽어 넣습니다(맛다공 EmbeddedPostgresTestSupport와 같은 방식).
 */
public final class TestDatabase implements AutoCloseable {
    private static final String SCHEMA = "test_auth";

    /** 원격 테스트 DB 연결입니다. 테스트 실행 동안 한 번 만들어 모든 테스트 클래스가 함께 쓰므로 close()에서 닫지 않습니다. */
    private static HikariDataSource externalDataSource;

    /** 마이그레이션이 기본 데이터를 넣은 테이블(만든 순서)입니다. */
    private static List<String> seedTables = List.of();

    /** embedded일 때만 있습니다. */
    private final EmbeddedPostgres postgres;
    // getPostgresDatabase()는 부를 때마다 새 DataSource를 만듭니다. 트랜잭션이 JdbcTemplate에 적용되도록 하나만 씁니다.
    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    private TestDatabase(EmbeddedPostgres postgres, DataSource dataSource) {
        this.postgres = postgres;
        this.dataSource = dataSource;
        this.jdbc = new JdbcTemplate(dataSource);
    }

    public static TestDatabase start() throws IOException {
        String externalUrl = System.getenv("TEST_DB_URL");
        if (externalUrl != null && !externalUrl.isBlank()) return new TestDatabase(null, externalDatabase(externalUrl));
        EmbeddedPostgres postgres = EmbeddedPostgres.start();
        DataSource dataSource = postgres.getPostgresDatabase();
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
        return new TestDatabase(postgres, dataSource);
    }

    /**
     * 처음이면 스키마를 지우고 새로 만들어 마이그레이션한 뒤 기본 데이터를 복사해 두고, 이미 했으면 모든 테이블을 비우고 기본 데이터를
     * 되돌립니다. Neon은 연결 설정의 기본 스키마를 무시하므로 연결마다 search_path를 직접 정합니다.
     */
    private static synchronized DataSource externalDatabase(String url) {
        String seed = SCHEMA + "_seed";
        if (externalDataSource == null) {
            HikariDataSource pool = new HikariDataSource();
            pool.setJdbcUrl(url);
            pool.setUsername(System.getenv("TEST_DB_USERNAME"));
            pool.setPassword(System.getenv("TEST_DB_PASSWORD"));
            pool.setMaximumPoolSize(6);
            pool.setConnectionInitSql("SET search_path TO " + SCHEMA);
            JdbcTemplate jdbc = new JdbcTemplate(pool);
            jdbc.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE; DROP SCHEMA IF EXISTS " + seed + " CASCADE; "
                    + "CREATE SCHEMA " + SCHEMA + "; CREATE SCHEMA " + seed);
            Flyway.configure()
                    .dataSource(pool)
                    .schemas(SCHEMA)
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();
            seedTables = tables(jdbc).stream()
                    .filter(table -> Boolean.TRUE.equals(
                            jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM " + table + ")", Boolean.class)))
                    .toList();
            seedTables.forEach(table -> jdbc.execute("CREATE TABLE " + seed + "." + table + " AS TABLE " + table));
            externalDataSource = pool;
            return pool;
        }
        JdbcTemplate jdbc = new JdbcTemplate(externalDataSource);
        List<String> tables = tables(jdbc);
        if (!tables.isEmpty()) jdbc.execute("TRUNCATE " + String.join(", ", tables) + " RESTART IDENTITY CASCADE");
        for (String table : seedTables) {
            jdbc.execute("INSERT INTO " + table + " OVERRIDING SYSTEM VALUE SELECT * FROM " + seed + "." + table);
        }
        return externalDataSource;
    }

    /** 스키마의 테이블을 만든 순서로 돌려줍니다(Flyway 기록 제외). 되돌릴 때 참조되는 테이블이 먼저 채워집니다. */
    private static List<String> tables(JdbcTemplate jdbc) {
        return jdbc.queryForList(
                """
                SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE n.nspname = ? AND c.relkind = 'r' AND c.relname <> 'flyway_schema_history'
                ORDER BY c.oid
                """,
                String.class,
                SCHEMA);
    }

    public JdbcTemplate jdbc() {
        return jdbc;
    }

    /** 운영과 같은 @Transactional 동작(롤백·noRollbackFor)을 확인하도록 Service를 트랜잭션 프록시로 감쌉니다. */
    @SuppressWarnings("unchecked")
    public <T> T transactional(T service) {
        ProxyFactory proxyFactory = new ProxyFactory(service);
        proxyFactory.setProxyTargetClass(true);
        proxyFactory.addAdvice(new TransactionInterceptor(
                (TransactionManager) new DataSourceTransactionManager(dataSource),
                new AnnotationTransactionAttributeSource()));
        return (T) proxyFactory.getProxy();
    }

    /** 계정과 계정을 참조하는 표(소셜 연결, 서비스 가입, 권한 등)를 모두 비웁니다. */
    public void truncateAccounts() {
        jdbc.update("TRUNCATE accounts CASCADE");
    }

    public void insertAccount(UUID accountId, AccountStatus status) {
        // 탈퇴 완료 계정은 스키마 제약상 탈퇴 시각이 있어야 합니다.
        jdbc.update(
                """
                INSERT INTO accounts (user_id, user_nm, user_st, del_dt)
                VALUES (?, ?, ?, CASE WHEN ? = 'DELETED' THEN now() END)
                """,
                accountId,
                "맛객",
                status.name(),
                status.name());
    }

    @Override
    public void close() throws IOException {
        if (postgres != null) postgres.close();
    }
}
