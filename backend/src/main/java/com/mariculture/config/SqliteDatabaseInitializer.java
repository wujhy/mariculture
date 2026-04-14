package com.mariculture.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ResourceLoaderAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@Profile("sqlite")
public class SqliteDatabaseInitializer implements ResourceLoaderAware {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private ResourceLoader resourceLoader;

    public SqliteDatabaseInitializer(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Bean
    public ApplicationRunner sqliteSchemaBootstrap() {
        return args -> {
            if (!tableExists("species") || !tableExists("cage") || !tableExists("alert_event") || !tableExists("inspection_record")) {
                runScript("classpath:db/migration/V1__init_schema.sql");
            }

            ensureColumn("species", "common_diseases", "varchar(255)");
            ensureColumn("cage", "dissolved_oxygen", "varchar(16)");
            ensureColumn("cage", "ph", "varchar(16)");
            ensureColumn("cage", "operation_state", "varchar(64)");

            ensureTable("""
                    create table if not exists mobile_task (
                        id integer primary key autoincrement,
                        task_code varchar(32) not null unique,
                        title varchar(128) not null,
                        area varchar(64) not null,
                        deadline varchar(32) not null,
                        status varchar(16) not null default '待处理',
                        sort_order integer not null default 0
                    )
                    """);

            ensureTable("""
                    create table if not exists farming_batch (
                        id integer primary key autoincrement,
                        batch_code varchar(32) not null unique,
                        species_name varchar(64) not null,
                        cage_code varchar(32) not null,
                        seeded_on varchar(32) not null,
                        target_harvest_on varchar(32) not null,
                        feed_brand varchar(64) not null,
                        status varchar(16) not null default '养殖中'
                    )
                    """);

            ensureTable("""
                    create table if not exists feeding_plan (
                        id integer primary key autoincrement,
                        plan_code varchar(32) not null unique,
                        batch_code varchar(32) not null,
                        cage_code varchar(32) not null,
                        feed_name varchar(64) not null,
                        recommended_amount varchar(32) not null,
                        feeding_window varchar(64) not null,
                        strategy varchar(255) not null,
                        status varchar(16) not null default '待执行',
                        sort_order integer not null default 0
                    )
                    """);

            runScript("classpath:db/migration/V3__seed_demo_data.sql");
            runScript("classpath:db/migration/V4__water_quality_records.sql");
            runScript("classpath:db/migration/V6__facility_assets.sql");
            runScript("classpath:db/migration/V7__sales_orders.sql");
            runScript("classpath:db/migration/V8__audit_logs.sql");
            runScript("classpath:db/migration/V9__device_telemetry.sql");
            runScript("classpath:db/migration/V10__facility_layout.sql");
            runScript("classpath:db/migration/V11__app_dictionaries.sql");
            updateSpeciesCommonDiseases();
        };
    }

    @Override
    public void setResourceLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    private void runScript(String location) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setSqlScriptEncoding(StandardCharsets.UTF_8.name());
        populator.addScript(resourceLoader.getResource(location));
        DatabasePopulatorUtils.execute(populator, dataSource);
    }

    private void ensureColumn(String tableName, String columnName, String definition) {
        if (!columnExists(tableName, columnName)) {
            jdbcTemplate.execute("alter table " + tableName + " add column " + columnName + " " + definition);
        }
    }

    private void updateSpeciesCommonDiseases() {
        jdbcTemplate.update("""
                update species
                set common_diseases = case code
                    when 'RHV-YELLOW' then '刺激隐核虫、弧菌性肠炎'
                    when 'POMPANO' then '链球菌病、鳃部寄生虫'
                    when 'GROUPER' then '虹彩病毒、诺卡氏菌病'
                    when 'SEABASS' then '弧菌病、烂鳃病'
                    else common_diseases
                end
                where common_diseases is null or trim(common_diseases) = ''
                """);
    }

    private void ensureTable(String sql) {
        jdbcTemplate.execute(sql);
    }

    private boolean tableExists(String tableName) {
        Integer matches = jdbcTemplate.queryForObject(
                "select count(*) from sqlite_master where type = 'table' and name = ?",
                Integer.class,
                tableName
        );
        return matches != null && matches > 0;
    }

    private boolean columnExists(String tableName, String columnName) {
        List<String> columns = jdbcTemplate.query(
                "pragma table_info(" + tableName + ")",
                (rs, rowNum) -> rs.getString("name")
        );
        return columns.stream().anyMatch(columnName::equalsIgnoreCase);
    }
}
