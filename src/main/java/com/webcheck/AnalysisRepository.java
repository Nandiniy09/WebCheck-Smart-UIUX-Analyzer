package com.webcheck;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
public class AnalysisRepository {
    private final JdbcTemplate jdbc;
    public AnalysisRepository(JdbcTemplate jdbc){this.jdbc=jdbc;}

    public long saveProject(long userId, String name, String source, int score){
        var existing = jdbc.query("SELECT id FROM projects WHERE user_id=? AND name=? LIMIT 1", (rs,n)->rs.getLong("id"), userId, name);
        if(existing.isEmpty()){
            jdbc.update("INSERT INTO projects(user_id,name,source,latest_score) VALUES(?,?,?,?)", userId,name,source,score);
            return jdbc.queryForObject("SELECT id FROM projects WHERE user_id=? AND name=? ORDER BY id DESC LIMIT 1", Long.class,userId,name);
        }
        long id=existing.get(0);
        jdbc.update("UPDATE projects SET source=?,latest_score=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",source,score,id);
        return id;
    }

    public long saveAnalysis(long userId,long projectId,String name,String source,int score,String modulesJson,String fixed){
        jdbc.update("INSERT INTO analyses(user_id,project_id,name,source,score,modules_json,fixed_source) VALUES(?,?,?,?,?,?,?)",userId,projectId,name,source,score,modulesJson,fixed);
        return jdbc.queryForObject("SELECT id FROM analyses WHERE user_id=? ORDER BY id DESC LIMIT 1",Long.class,userId);
    }

    public List<Map<String,Object>> recent(long userId){
        return jdbc.queryForList(
            "SELECT id,project_id,COALESCE(NULLIF(TRIM(name),''),'Untitled Website') AS name,score,modules_json,created_at " +
            "FROM analyses WHERE user_id=? AND source IS NOT NULL AND TRIM(source)<>'' " +
            "ORDER BY id DESC LIMIT 30",userId);
    }
    public int deleteAnalysis(long userId,long id){
        return jdbc.update("DELETE FROM analyses WHERE user_id=? AND id=?",userId,id);
    }
    public List<Map<String,Object>> projects(long userId){
        return jdbc.queryForList("SELECT id,name,latest_score,updated_at FROM projects WHERE user_id=? ORDER BY updated_at DESC",userId);
    }
    public Map<String,Object> latest(long userId){
        var rows=jdbc.queryForList("SELECT id,project_id,name,source,score,modules_json,fixed_source,created_at FROM analyses WHERE user_id=? ORDER BY id DESC LIMIT 1",userId);
        return rows.isEmpty()?null:rows.get(0);
    }
    public Map<String,Object> byId(long userId,long id){
        var rows=jdbc.queryForList("SELECT id,project_id,name,source,score,modules_json,fixed_source,created_at FROM analyses WHERE user_id=? AND id=?",userId,id);
        return rows.isEmpty()?null:rows.get(0);
    }
    public long count(long userId){return jdbc.queryForObject("SELECT COUNT(*) FROM analyses WHERE user_id=?",Long.class,userId);}
    public long projectCount(long userId){return jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE user_id=?",Long.class,userId);}
}
