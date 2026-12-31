package com.webcheck;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.*;

@Controller
public class AnalysisWorkflowController {
    private final AnalysisRepository repo; private final DeveloperAnalysisService analyzer; private final UiUxAnalysisService ui;
    public AnalysisWorkflowController(AnalysisRepository repo,DeveloperAnalysisService analyzer,UiUxAnalysisService ui){this.repo=repo;this.analyzer=analyzer;this.ui=ui;}
    private Long uid(HttpSession s){Object x=s.getAttribute("USER_ID");return x instanceof Long?(Long)x:null;}
    @PostMapping("/analysis/run")
    public String run(@RequestParam String name,@RequestParam String source,HttpSession session,Model model){
        if(source==null||source.isBlank()){
            return "redirect:/analysis?emptySource=true";
        }
        Map<String,Object> r=new LinkedHashMap<>(analyzer.analyze(source)); r.put("uiux",ui.analyze(source));String projectName=(name==null||name.isBlank())?"Untitled Website":name.trim();int score=((Number)r.get("score")).intValue(); int uiScore=((Number)((Map<String,Object>)r.get("uiux")).get("score")).intValue(); score=Math.round((score+uiScore)/2f); r.put("overallScore",score);long project=repo.saveProject(uid(session),projectName,source,score);long id=repo.saveAnalysis(uid(session),project,projectName,source,score,JsonUtil.toJson(r),String.valueOf(r.get("fixed")));return "redirect:/report?analysis="+id;
    }
    @PostMapping("/history/delete")
    public String deleteHistory(@RequestParam long id,HttpSession session){
        Long userId=uid(session);
        if(userId!=null) repo.deleteAnalysis(userId,id);
        return "redirect:/history";
    }

    @PostMapping("/analysis/refresh")
    public String refresh(@RequestParam long id,HttpSession session){var row=repo.byId(uid(session),id);if(row==null)return "redirect:/analysis";Map<String,Object> r=new LinkedHashMap<>(analyzer.analyze(String.valueOf(row.get("source")))); r.put("uiux",ui.analyze(String.valueOf(row.get("source")))); int score=((Number)r.get("score")).intValue(); int uiScore=((Number)((Map<String,Object>)r.get("uiux")).get("score")).intValue(); score=Math.round((score+uiScore)/2f); r.put("overallScore",score);repo.saveAnalysis(uid(session),((Number)row.get("project_id")).longValue(),String.valueOf(row.get("name")),String.valueOf(row.get("source")),score,JsonUtil.toJson(r),String.valueOf(r.get("fixed")));return "redirect:/report";}
}
