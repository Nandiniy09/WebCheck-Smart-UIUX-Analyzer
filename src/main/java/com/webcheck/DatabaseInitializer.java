package com.webcheck;

import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInitializer {
    private final JdbcTemplate jdbc;
    public DatabaseInitializer(JdbcTemplate jdbc){this.jdbc=jdbc;}

    @PostConstruct
    public void initialize(){
        jdbc.execute("CREATE TABLE IF NOT EXISTS users (id BIGINT PRIMARY KEY AUTO_INCREMENT,name VARCHAR(80) NOT NULL,email VARCHAR(160) NOT NULL UNIQUE,password_hash VARCHAR(255) NOT NULL,role VARCHAR(80) NOT NULL DEFAULT 'Website Builder',created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS projects (id BIGINT PRIMARY KEY AUTO_INCREMENT,user_id BIGINT NOT NULL,name VARCHAR(160) NOT NULL,source LONGTEXT NOT NULL,latest_score INT NOT NULL DEFAULT 0,created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,INDEX idx_projects_user(user_id))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS analyses (id BIGINT PRIMARY KEY AUTO_INCREMENT,user_id BIGINT NOT NULL,project_id BIGINT NOT NULL,name VARCHAR(160) NOT NULL,source LONGTEXT NOT NULL,score INT NOT NULL,modules_json LONGTEXT NOT NULL,fixed_source LONGTEXT NOT NULL,created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,INDEX idx_analyses_user(user_id),INDEX idx_analyses_project(project_id))");

        // Keep databases created by an older WebCheck build compatible with this build.
        ensureColumn("projects","user_id","BIGINT NOT NULL DEFAULT 0");
        ensureColumn("projects","source","LONGTEXT NOT NULL");
        ensureColumn("projects","latest_score","INT NOT NULL DEFAULT 0");
        ensureColumn("projects","created_at","TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP");
        ensureColumn("projects","updated_at","TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP");
        ensureColumn("analyses","user_id","BIGINT NOT NULL DEFAULT 0");
        ensureColumn("analyses","project_id","BIGINT NOT NULL DEFAULT 0");
        ensureColumn("analyses","source","LONGTEXT NOT NULL");
        ensureColumn("analyses","score","INT NOT NULL DEFAULT 0");
        ensureColumn("analyses","modules_json","LONGTEXT NOT NULL");
        ensureColumn("analyses","fixed_source","LONGTEXT NOT NULL");
        ensureColumn("analyses","created_at","TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP");
        // Legacy compatibility: older test builds could leave invalid analysis rows
        // without a creation timestamp. They are not valid history records.
        jdbc.update("DELETE FROM analyses WHERE created_at IS NULL");
    }

    private void ensureColumn(String table,String column,String definition){
        Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name=? AND column_name=?",Integer.class,table,column);
        if(n!=null && n==0) jdbc.execute("ALTER TABLE "+table+" ADD COLUMN "+column+" "+definition);
    }
}
