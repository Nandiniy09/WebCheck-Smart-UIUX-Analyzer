package com.webcheck;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import java.util.*;

@Controller
public class WebCheckController {
  private final AnalysisRepository repo; private final DeveloperAnalysisService dev; private final UiUxAnalysisService ui; private final UserRepository users; private final WebsiteSourceFetcher fetcher;
  public WebCheckController(AnalysisRepository repo,DeveloperAnalysisService dev,UiUxAnalysisService ui,UserRepository users,WebsiteSourceFetcher fetcher){this.repo=repo;this.dev=dev;this.ui=ui;this.users=users;this.fetcher=fetcher;}
  private Long uid(HttpSession s){Object x=s.getAttribute("USER_ID");return x instanceof Long?(Long)x:null;}
  private Map<String,Object> combined(String source){Map<String,Object> d=new LinkedHashMap<>(dev.analyze(source)); Map<String,Object> u=ui.analyze(source); d.put("uiux",u); int a=((Number)d.get("score")).intValue(), b=((Number)u.get("score")).intValue(); d.put("overallScore",Math.round((a+b)/2f)); return d;}
  private void common(Model m,HttpSession s){var u=users.findById(uid(s));u.ifPresent(x->{m.addAttribute("user",x);m.addAttribute("userName",x.name());m.addAttribute("userRole",x.role());});}
  @GetMapping("/") public String home(){return "index";}
  @GetMapping("/login") public String login(HttpSession s){return uid(s)!=null?"redirect:/analysis":"login";}
  @GetMapping("/register") public String register(HttpSession s){return uid(s)!=null?"redirect:/analysis":"register";}
  @GetMapping("/analysis") public String analysis(Model m,HttpSession s,@RequestParam(required=false) boolean emptySource){
    common(m,s);
    m.addAttribute("importedSource", "");
    if(emptySource) m.addAttribute("error", "Paste your HTML/CSS/JS code first.");
    return "analysis";
}
  @PostMapping("/analysis/import-url") public String importUrl(@RequestParam String url,Model m,HttpSession s){common(m,s);m.addAttribute("importedUrl",url);try{String source=fetcher.fetch(url);m.addAttribute("importedSource",source);m.addAttribute("importNotice","Public page source fetched. Review it, then click Run Analysis. External or cross-domain assets may not be included.");}catch(Exception e){m.addAttribute("importedSource","");m.addAttribute("error",e.getMessage()==null?"Could not fetch that website. It may block automated requests.":e.getMessage());}return "analysis";}
  @GetMapping("/report") public String report(@RequestParam(required=false) Long analysis,Model m,HttpSession s){common(m,s);var row=analysis==null?repo.latest(uid(s)):repo.byId(uid(s),analysis);if(row==null)return "redirect:/analysis";m.addAttribute("row",row);m.addAttribute("result",combined(String.valueOf(row.get("source"))));return "report";}
  @GetMapping("/history") public String history(Model m,HttpSession s){common(m,s);m.addAttribute("history",repo.recent(uid(s)));return "history";}
  @GetMapping("/projects") public String projects(Model m,HttpSession s){common(m,s);m.addAttribute("projects",repo.projects(uid(s)));return "projects";}
  @GetMapping("/settings") public String settings(Model m,HttpSession s){common(m,s);return "settings";}
  @GetMapping("/dev-tools") public String devTools(Model m,HttpSession s){common(m,s);var row=repo.latest(uid(s));if(row!=null){m.addAttribute("source",row.get("source"));m.addAttribute("result",combined(String.valueOf(row.get("source"))));}return "dev-tools";}
  private String latest(String page,Model m,HttpSession s){common(m,s);var row=repo.latest(uid(s));if(row==null)return "redirect:/analysis";m.addAttribute("row",row);m.addAttribute("result",combined(String.valueOf(row.get("source"))));return page;}
  @GetMapping("/suggestions") public String suggestions(Model m,HttpSession s){return latest("suggestions",m,s);}
  @GetMapping("/auto-fix") public String autoFix(Model m,HttpSession s){return latest("auto-fix",m,s);}
  @GetMapping("/comparison") public String comparison(Model m,HttpSession s){return latest("comparison",m,s);}
  @GetMapping("/live-preview") public String preview(@RequestParam(required=false) Long analysis,Model m,HttpSession s){common(m,s);var row=analysis==null?repo.latest(uid(s)):repo.byId(uid(s),analysis);if(row==null)return "redirect:/analysis";m.addAttribute("row",row);m.addAttribute("result",combined(String.valueOf(row.get("source"))));return "live-preview";}
  @GetMapping("/score") public String score(Model m,HttpSession s){return latest("score",m,s);}
  @GetMapping("/ui-analysis") public String uiAnalysis(Model m,HttpSession s){return module("UI / Visual","ui",m,s);}
  @GetMapping("/ux-analysis") public String uxAnalysis(Model m,HttpSession s){return module("UX / Flow","ux",m,s);}
  @GetMapping("/code-analysis") public String codeAnalysis(Model m,HttpSession s){return module("Code Quality","code",m,s);}
  @GetMapping("/responsive") public String responsive(Model m,HttpSession s){return module("Responsive","responsive",m,s);}
  @GetMapping("/accessibility") public String accessibility(Model m,HttpSession s){return module("Accessibility","accessibility",m,s);}
  @GetMapping("/design-layout") public String design(Model m,HttpSession s){return module("Design & Layout","design",m,s);}
  @GetMapping("/color-typography") public String typography(Model m,HttpSession s){return module("Color & Typography","typography",m,s);}
  @GetMapping("/interactive") public String interactive(Model m,HttpSession s){return module("Interactive Elements","interactive",m,s);}
  private String module(String title,String key,Model m,HttpSession s){common(m,s);var row=repo.latest(uid(s));if(row==null)return "redirect:/analysis";Map<String,Object> r=combined(String.valueOf(row.get("source")));Map<String,Object> uiux=(Map<String,Object>)r.get("uiux");Map<String,Object> mod=(Map<String,Object>)((Map<String,Object>)uiux.get("modules")).get(key);m.addAttribute("row",row);m.addAttribute("module",mod);m.addAttribute("moduleTitle",title);m.addAttribute("moduleKey",key);return "ui-module";}
}
