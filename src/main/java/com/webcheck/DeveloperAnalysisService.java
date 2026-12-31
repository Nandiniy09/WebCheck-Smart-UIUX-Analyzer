package com.webcheck;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.*;

@Service
public class DeveloperAnalysisService {
    public Map<String,Object> analyze(String source) {
        String s = source == null ? "" : source;
        List<Map<String,Object>> issues = new ArrayList<>();
        addHtmlIssues(s, issues); addSecurityIssues(s, issues); addBugIssues(s, issues); addResponsiveIssues(s, issues); addSeoIssues(s, issues); addAccessibilityIssues(s, issues); addQualityIssues(s, issues);
        issues.sort(Comparator.comparingInt(this::severityRank).thenComparingInt(x -> ((Number)x.get("line")).intValue()));
        Map<String,Integer> scores = scores(s, issues);
        int overall = (int)Math.round(scores.values().stream().mapToInt(Integer::intValue).average().orElse(0));
        String fixed = autoFix(s);
        List<Map<String,Object>> top = new ArrayList<>(issues.subList(0, Math.min(5, issues.size())));
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("sourceType", detectType(s)); out.put("issues", issues); out.put("topIssues", top); out.put("scores", scores); out.put("score", overall); out.put("fixed", fixed); out.put("changed", !s.equals(fixed));
        out.put("explanation", explain(s, issues));
        return out;
    }

    private void addHtmlIssues(String s,List<Map<String,Object>> out){
        if(s.isBlank()) return;
        Matcher img=Pattern.compile("<img\\b[^>]*>",Pattern.CASE_INSENSITIVE).matcher(s); while(img.find() && !img.group().matches("(?is).*\\balt\\s*=.*")) add(out,"IMPORTANT","Accessibility","Image is missing alt text",line(s,img.start()),"Screen readers need alternative text for informative images.","Add a meaningful alt attribute.");
        if(s.matches("(?is).*<html\\b(?![^>]*\\blang\\s*=)[^>]*>.*")) add(out,"IMPORTANT","Accessibility","HTML language is not declared",line(s,s.toLowerCase().indexOf("<html")),"The document language helps browsers and assistive technology.","Add lang=\"en\" or the actual page language.");
        if(!s.matches("(?is).*<title>\\s*[^<]+</title>.*")) add(out,"IMPORTANT","SEO","Page title is missing",1,"Search engines and browser tabs need a meaningful title.","Add a unique <title> inside <head>.");
        if(!s.matches("(?is).*name=[\\\"']description[\\\"'].*")) add(out,"SUGGESTION","SEO","Meta description is missing",headLine(s),"A concise description helps search previews and page clarity.","Add a meta description inside <head>.");
        if(count(s,"<h1\\b")==0) add(out,"IMPORTANT","SEO","No primary H1 heading found",1,"A clear main heading improves structure and search understanding.","Add one descriptive <h1>.");
        if(count(s,"<button\\b[^>]*>\\s*</button>")>0) add(out,"IMPORTANT","Accessibility","Empty button detected",firstIndexLine(s,"<button"),"An empty button has no accessible name or visible purpose.","Give the button visible text or an aria-label.");
        if(s.matches("(?is).*<input\\b[^>]*type=[\\\"'](text|email|password)[\\\"'][^>]*>.*") && count(s,"<label\\b")==0) add(out,"IMPORTANT","Accessibility","Form controls have no visible labels",firstIndexLine(s,"<input"),"Placeholders should not be the only way to identify form fields.","Associate each input with a label.");
    }
    private void addSecurityIssues(String s,List<Map<String,Object>> out){
        addPattern(out,s,"CRITICAL","Security","eval() can execute dynamic JavaScript","eval\\s*\\(","Avoid eval(); use explicit functions or safe data handling.");
        addPattern(out,s,"CRITICAL","Security","Dynamic innerHTML assignment needs review","innerHTML\\s*=","Prefer textContent or safe DOM creation when content is not trusted.");
        addPattern(out,s,"IMPORTANT","Security","document.write() is unsafe for modern pages","document\\.write\\s*\\(","Use DOM methods instead of document.write().");
        addPattern(out,s,"IMPORTANT","Security","JavaScript URL detected","javascript:","Use a real event handler or normal URL instead.");
        addPattern(out,s,"CRITICAL","Security","Possible hard-coded secret/token","(?i)(api[_-]?key|secret|password|token)\\s*[:=]\\s*[\\\"'][^\\\"']{8,}[\\\"']","Move real secrets to secure server-side configuration and never commit them.");
        if(s.matches("(?is).*target=[\\\"']_blank[\\\"'].*") && !s.matches("(?is).*target=[\\\"']_blank[\\\"'][^>]*rel=[\\\"'][^\\\"']*noopener.*")) add(out,"IMPORTANT","Security","New-tab link is missing noopener protection",firstIndexLine(s,"target=\"_blank\""),"A new tab should not retain an unnecessary opener reference.","Add rel=\"noopener noreferrer\".");
    }
    private void addBugIssues(String s,List<Map<String,Object>> out){
        if(s.isBlank()) return;
        int openTags=count(s,"<div\\b"), closeTags=count(s,"</div>"); if(openTags!=closeTags) add(out,"CRITICAL","Bug Finder","DIV tags appear unbalanced",1,"Mismatched opening and closing tags can break the page structure.","Check the nearest opening/closing div pair.");
        Matcher img=Pattern.compile("<img\\b[^>]*>",Pattern.CASE_INSENSITIVE).matcher(s); while(img.find() && !img.group().matches("(?is).*\\bsrc\\s*=.*")) add(out,"CRITICAL","Bug Finder","Image has no src attribute",line(s,img.start()),"The browser has no resource to load for this image element.","Add the correct image src.");
        if(s.matches("(?is).*href=[\\\"']#[\\\"'].*")) add(out,"SUGGESTION","Bug Finder","Placeholder link (#) detected",firstIndexLine(s,"href=\"#\""),"This link does not navigate anywhere and may indicate unfinished functionality.","Replace it with the real destination or button behavior.");
        Matcher js=Pattern.compile("\\b(if|for|while)\\s*\\([^)]*$",Pattern.MULTILINE).matcher(s); if(js.find()) add(out,"CRITICAL","Bug Finder","Possible incomplete JavaScript condition",line(s,js.start()),"A control statement appears incomplete in the supplied source.","Complete the condition and closing syntax.");
    }
    private void addResponsiveIssues(String s,List<Map<String,Object>> out){
        if(s.matches("(?is).*<html\\b.*") && !s.matches("(?is).*name=[\\\"']viewport[\\\"'].*")) add(out,"IMPORTANT","Responsive","Responsive viewport meta tag is missing",headLine(s),"Mobile browsers need a viewport declaration for correct scaling.","Add <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">.");
        if(s.matches("(?s).*@media\\s*\\([^)]*\\).*")==false && s.matches("(?s).*<style\\b.*|.*\\.css.*")) add(out,"SUGGESTION","Responsive","No responsive media query detected",1,"A layout may need breakpoint rules to adapt to smaller screens.","Add media queries for important mobile/tablet layout changes.");
        addPattern(out,s,"IMPORTANT","Responsive","Large fixed pixel width may overflow small screens","width\\s*:\\s*[7-9][0-9]{2,3}px","Prefer max-width:100%, flexible units, or responsive containers.");
    }
    private void addSeoIssues(String s,List<Map<String,Object>> out){
        if(!s.matches("(?is).*rel=[\\\"']canonical[\\\"'].*")) add(out,"SUGGESTION","SEO","Canonical URL is not declared",headLine(s),"A canonical link can clarify the preferred URL for duplicate/variant pages.","Add a canonical link when your site needs one.");
    }
    private void addAccessibilityIssues(String s,List<Map<String,Object>> out){
        if(s.matches("(?is).*<a\\b[^>]*>\\s*</a>.*")) add(out,"IMPORTANT","Accessibility","Empty anchor detected",firstIndexLine(s,"<a"),"Links need an accessible name and meaningful destination.","Add visible link text or an accessible label.");
    }
    private void addQualityIssues(String s,List<Map<String,Object>> out){
        addPattern(out,s,"SUGGESTION","Code Quality","Debug console.log() found","console\\.log\\s*\\(","Remove debug logging or replace it with an intentional logging strategy.");
        Matcher rep=Pattern.compile("(?m)^\\s*(.{12,})\\s*$").matcher(s); Map<String,Integer> seen=new HashMap<>(); while(rep.find()){String x=rep.group(1).trim(); if(x.length()>20) seen.put(x,seen.getOrDefault(x,0)+1);} for(var e:seen.entrySet()) if(e.getValue()>=3){add(out,"SUGGESTION","Code Quality","Repeated code line detected",firstIndexLine(s,e.getKey()),"Repeated markup or logic can be harder to maintain.","Consider extracting the repeated structure into a reusable component.");break;}
    }

    private Map<String,Integer> scores(String s,List<Map<String,Object>> issues){
        Map<String,Integer> m=new LinkedHashMap<>(); m.put("Full Code Analyzer",100);m.put("Security",100);m.put("Code Quality",100);m.put("Accessibility",100);m.put("SEO",100);m.put("Responsive",100);m.put("Bug Finder",100);
        for(Map<String,Object> i:issues){String c=String.valueOf(i.get("category"));int p="CRITICAL".equals(i.get("severity"))?20:"IMPORTANT".equals(i.get("severity"))?10:5;String key=switch(c){case "Security"->"Security";case "Code Quality"->"Code Quality";case "Accessibility"->"Accessibility";case "SEO"->"SEO";case "Responsive"->"Responsive";case "Bug Finder"->"Bug Finder";default->"Full Code Analyzer";};m.put(key,Math.max(0,m.get(key)-p));}
        m.put("Full Code Analyzer",(int)Math.round(m.entrySet().stream().filter(e->!e.getKey().equals("Full Code Analyzer")).mapToInt(Map.Entry::getValue).average().orElse(100)));
        return m;
    }
    public String autoFix(String s){
        if(s==null||s.isBlank()) return "";
        String fixed=s;
        boolean html = fixed.matches("(?is).*<html\\b.*") || fixed.matches("(?is).*<body\\b.*") || fixed.matches("(?is).*<head\\b.*");
        if(html && fixed.matches("(?is).*<html\\b[^>]*>.*") && !fixed.matches("(?is).*<html[^>]*\\blang\\s*=.*")) fixed=fixed.replaceFirst("(?is)<html\\b", "<html lang=\"en\"");
        if(html && !fixed.matches("(?is).*<title>\\s*[^<]+</title>.*")){ if(fixed.matches("(?is).*<head\\s*>.*")) fixed=fixed.replaceFirst("(?is)(<head\\s*>)", "$1\n    <title>Web Page</title>"); else fixed="<head>\n    <title>Web Page</title>\n</head>\n"+fixed; }
        if(html && fixed.matches("(?is).*<html\\b.*") && !fixed.matches("(?is).*name=[\"']viewport[\"'].*")) fixed=fixed.replaceFirst("(?is)(<head[^>]*>)", "$1\n    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        if(html && !fixed.matches("(?is).*name=[\"']description[\"'].*")) fixed=fixed.replaceFirst("(?is)(<head[^>]*>)", "$1\n    <meta name=\"description\" content=\"Web page\">");
        if(html) fixed=fixed.replaceAll("(?is)(<img\\b(?![^>]*\\balt\\s*=)[^>]*)(>)", "$1 alt=\"Image\"$2");
        fixed=fixed.replaceAll("(?m)^\\s*console\\.log\\s*\\([^;]*\\);?\\s*$", "");
        if(html) fixed=fixed.replaceAll("(?is)(target=[\"']_blank[\"'])(?![^>]*rel=[\"'][^\"']*noopener)([^>]*)>", "$1 rel=\"noopener noreferrer\"$2>");
        return fixed;
    }
    private Map<String,Object> explain(String s,List<Map<String,Object>> issues){
        String source = s == null ? "" : s;
        String lower = source.toLowerCase(Locale.ROOT);
        List<String> what = new ArrayList<>();
        List<String> improve = new ArrayList<>();
        String type = detectType(source);
        if (source.isBlank()) {
            what.add("No source code was submitted, so the analyzer cannot describe its behavior yet.");
            improve.add("Paste the complete code for one file and run the analysis again.");
        } else {
            int lines = source.split("\\R", -1).length;
            switch (type) {
                case "Java" -> {
                    Matcher classes = Pattern.compile("\\b(class|interface|enum|record)\\s+([A-Za-z_$][\\w$]*)").matcher(source);
                    List<String> names = new ArrayList<>(); while (classes.find()) names.add(classes.group(2));
                    Matcher methods = Pattern.compile("(?m)(?:public|private|protected)\\s+(?:static\\s+)?[\\w<>?,.\\[\\]]+\\s+([A-Za-z_$][\\w$]*)\\s*\\(").matcher(source);
                    int methodCount=0; while(methods.find()) methodCount++;
                    what.add("This is Java source with " + names.size() + " declared class/interface/record type(s)" + (names.isEmpty()?"":" ("+String.join(", ", names.subList(0,Math.min(3,names.size())))+")") + " and approximately " + methodCount + " named methods.");
                    if(lower.contains("@springbootapplication") || lower.contains("@restcontroller") || lower.contains("@controller")) what.add("Spring-style annotations are present; they mark application setup or web request-handling classes.");
                    if(lower.contains("@getmapping") || lower.contains("@postmapping") || lower.contains("@requestmapping")) what.add("Request-mapping annotations define HTTP endpoints; verify each route, input parameter, and response path.");
                    if(lower.contains("repository") || lower.contains("jdbc") || lower.contains("sql") || lower.contains("@entity")) what.add("The code appears to interact with persistence or database-related components; validate query parameters, transactions, and error handling.");
                    if(lower.contains("public static void main")) what.add("A main method is present and can act as the Java program entry point.");
                    if(lower.contains("try") && lower.contains("catch")) what.add("Exception handling is present; check that caught errors are handled meaningfully rather than silently ignored.");
                    if(lower.contains("for (") || lower.contains("while (") || lower.contains("stream()")) what.add("The source contains iteration or collection-processing logic, which determines how groups of values are processed.");
                }
                case "Python" -> {
                    Matcher defs=Pattern.compile("(?m)^\\s*(?:async\\s+)?def\\s+([A-Za-z_]\\w*)\\s*\\(").matcher(source); List<String> names=new ArrayList<>(); while(defs.find())names.add(defs.group(1));
                    Matcher cls=Pattern.compile("(?m)^\\s*class\\s+([A-Za-z_]\\w*)").matcher(source); List<String> classNames=new ArrayList<>();while(cls.find())classNames.add(cls.group(1));
                    what.add("This is Python code with " + names.size() + " function(s) and " + classNames.size() + " class(es).");
                    if(!names.isEmpty())what.add("Detected function(s): " + String.join(", ", names.subList(0,Math.min(4,names.size()))) + ". These define reusable operations called by other parts of the program.");
                    if(lower.contains("input("))what.add("The program reads user input; validate its type and handle blank or unexpected values before using it.");
                    if(lower.contains("pandas") || lower.contains("read_csv") || lower.contains("dataframe"))what.add("Data-analysis operations are present, likely for loading or manipulating tabular data.");
                    if(lower.contains("requests.") || lower.contains("urllib") || lower.contains("httpx"))what.add("The code appears to make web requests; handle timeouts, unsuccessful responses, and connection errors.");
                    if(lower.contains("try:") && lower.contains("except"))what.add("A try/except block is present to handle runtime exceptions.");
                }
                case "SQL" -> {
                    int selects=count(lower,"\\bselect\\b"), inserts=count(lower,"\\binsert\\s+into\\b"), updates=count(lower,"\\bupdate\\b"), deletes=count(lower,"\\bdelete\\s+from\\b"), creates=count(lower,"\\bcreate\\s+table\\b");
                    what.add("This is SQL containing " + selects + " SELECT, " + inserts + " INSERT, " + updates + " UPDATE, " + deletes + " DELETE, and " + creates + " CREATE TABLE statement(s).");
                    if(lower.contains(" join "))what.add("JOIN clauses combine records across tables; confirm the join keys and expected row count.");
                    if(lower.contains("where "))what.add("A WHERE condition filters affected or returned rows; check it carefully before running UPDATE or DELETE statements.");
                    if(lower.contains("order by") || lower.contains("group by"))what.add("The query includes sorting or grouping to organize the result set.");
                }
                case "CSS" -> {
                    int rules=count(source,"(?m)[^{}]+\\{[^{}]*\\}"); int media=count(lower,"@media\\b");
                    what.add("This is CSS styling code with approximately " + rules + " rule block(s) and " + media + " media query block(s).");
                    if(lower.contains("display: flex") || lower.contains("display:flex"))what.add("Flexbox is used to arrange items along a row or column.");
                    if(lower.contains("display: grid") || lower.contains("display:grid"))what.add("CSS Grid is used for two-dimensional layout.");
                    if(lower.contains(":hover"))what.add("Hover-state rules change appearance when a pointer is over an element.");
                    if(lower.contains("position: fixed") || lower.contains("position:fixed"))what.add("Fixed-position elements are anchored to the viewport and should be checked for overlap on small screens.");
                    if(media>0)what.add("Responsive breakpoints are present and can change styles at selected viewport widths.");
                }
                case "JavaScript" -> {
                    Matcher funcs=Pattern.compile("(?m)(?:function\\s+([A-Za-z_$][\\w$]*)\\s*\\(|(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*(?:async\\s*)?(?:\\([^)]*\\)|[A-Za-z_$][\\w$]*)\\s*=>)").matcher(source); List<String> names=new ArrayList<>();while(funcs.find()){String n=funcs.group(1)!=null?funcs.group(1):funcs.group(2);names.add(n);}
                    what.add("This is JavaScript behavior code with approximately " + names.size() + " named function/arrow-function definition(s).");
                    if(!names.isEmpty())what.add("Detected function(s): " + String.join(", ", names.subList(0,Math.min(4,names.size()))) + ". Review where each is called and what values it returns.");
                    if(lower.contains("addeventlistener"))what.add("Event listeners connect user/browser events such as clicks or form submissions to handler functions.");
                    if(lower.contains("queryselector") || lower.contains("getelementbyid"))what.add("The script selects DOM elements, so selector IDs/classes must match elements in the page.");
                    if(lower.contains("fetch(") || lower.contains("axios") || lower.contains("xmlhttprequest"))what.add("An asynchronous HTTP request is present; the response, loading state, and failed-request path should all be handled.");
                    if(lower.contains("localstorage") || lower.contains("sessionstorage"))what.add("Browser storage is used to persist values across interactions or page loads.");
                    if(lower.contains("async ") || lower.contains("await ") || lower.contains(".then("))what.add("Asynchronous logic is present; check promise rejection handling and the order in which updates occur.");
                    if(lower.contains("=>") || lower.contains("function ")) { /* function detail already included above */ }
                }
                case "HTML + CSS/JS" -> {
                    int tags=count(source,"<[a-z][a-z0-9-]*\\b");
                    what.add("This is an HTML/web document with approximately " + tags + " opening element tag(s); those elements define the page structure.");
                    if(lower.contains("<title"))what.add("A page title is defined for the browser tab and search previews."); else improve.add("Add a descriptive <title> element inside the document head.");
                    if(lower.contains("<form"))what.add("A form collects user input; check that each control has a label and the submit action validates the values.");
                    if(lower.contains("<img"))what.add("Images are embedded; verify each image path loads and informative images have meaningful alt text.");
                    if(lower.contains("<a ") || lower.contains("<button"))what.add("Links or buttons provide navigation/actions; ensure links have valid destinations and buttons have working handlers.");
                    if(lower.contains("<style") || lower.contains("style=") || lower.contains(".css"))what.add("Styling is included or linked; CSS controls the layout, spacing, colors, and typography.");
                    if(lower.contains("<script") || lower.contains(".js") || lower.contains("addeventlistener"))what.add("A script is included or referenced to provide interactive behavior; check that it loads and handles expected events.");
                    if(lower.contains("<meta name=\"viewport\"") || lower.contains("name='viewport'"))what.add("A viewport declaration is present for mobile browser scaling.");
                }
                case "C++" -> {
                    what.add("This is C++ source code.");
                    if(lower.contains("#include <iostream>") || lower.contains("cout"))what.add("The iostream/cout pattern is present for console output.");
                    if(lower.contains("cin"))what.add("The program reads console input; validate input values and check stream state if invalid input is possible.");
                    if(lower.contains("int main") || lower.contains("main("))what.add("A main function is present as the program entry point.");
                    if(lower.contains("class "))what.add("A class is declared, which groups data and behavior into a type.");
                }
                default -> what.add("The submitted source could not be confidently classified as a supported language. It contains " + lines + " line(s); the findings below are based only on patterns the analyzer can recognize.");
            }
            if(what.isEmpty()) what.add("The analyzer identified this as " + type + " code, but could not confidently infer a more specific behavior from the submitted text.");
            if(issues.isEmpty()) {
                improve.add("No high-confidence issue matched the current analyzer rules for this code; that does not guarantee the program is bug-free.");
                improve.add("Test the actual behavior with normal, empty, invalid, and boundary-case inputs relevant to this file.");
            } else {
                long critical=issues.stream().filter(i->"CRITICAL".equals(i.get("severity"))).count();
                long important=issues.stream().filter(i->"IMPORTANT".equals(i.get("severity"))).count();
                long suggestions=issues.stream().filter(i->"SUGGESTION".equals(i.get("severity"))).count();
                improve.add("For this source, the scan found " + critical + " Critical, " + important + " Important, and " + suggestions + " Suggestion-level issue(s).");
                for(Map<String,Object> issue:issues){String advice=issue.get("title")+": "+issue.get("fix");if(!improve.contains(advice))improve.add(advice);if(improve.size()>=6)break;}
            }
            if(source.length()>4000) improve.add("This is a longer source file; check the reported line numbers in context because pattern-based analysis cannot fully understand every program path.");
            improve.add("After changing the code, run the analysis again and test the affected feature in its real runtime/browser.");
        }
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("what",what); result.put("problems",issues.stream().map(i->String.valueOf(i.get("title"))).distinct().toList()); result.put("improve",improve);
        return result;
    }
    private void add(List<Map<String,Object>> out,String sev,String cat,String title,int line,String reason,String fix){Map<String,Object> m=new LinkedHashMap<>();m.put("severity",sev);m.put("category",cat);m.put("title",title);m.put("line",Math.max(1,line));m.put("reason",reason);m.put("fix",fix);out.add(m);}
    private void addPattern(List<Map<String,Object>> out,String s,String sev,String cat,String title,String regex,String fix){Matcher m=Pattern.compile(regex,Pattern.CASE_INSENSITIVE).matcher(s);if(m.find())add(out,sev,cat,title,line(s,m.start()),reasonFor(title),fix);}
    private String reasonFor(String t){return switch(t){case "eval() can execute dynamic JavaScript"->"Dynamic code execution is difficult to control and review.";case "Dynamic innerHTML assignment needs review"->"HTML inserted from untrusted data can create injection risks.";case "document.write() is unsafe for modern pages"->"It can interfere with page loading and is hard to maintain.";default->"This pattern deserves review because it can affect safety, reliability, or maintainability.";};}
    private int severityRank(Map<String,Object>x){return switch(String.valueOf(x.get("severity"))){case "CRITICAL"->0;case "IMPORTANT"->1;default->2;};}
    private int count(String s,String regex){Matcher m=Pattern.compile(regex,Pattern.CASE_INSENSITIVE).matcher(s);int n=0;while(m.find())n++;return n;}
    private int line(String s,int index){int n=1;for(int i=0;i<index&&i<s.length();i++)if(s.charAt(i)=='\n')n++;return n;}
    private int firstIndexLine(String s,String token){int i=s.toLowerCase().indexOf(token.toLowerCase());return i<0?1:line(s,i);}
    private int headLine(String s){int i=s.toLowerCase().indexOf("<head");return i<0?1:line(s,i);}
    private String detectType(String s){
        String x=s==null?"":s;
        String l=x.toLowerCase(Locale.ROOT);
        if(l.contains("@springbootapplication")||l.contains("@restcontroller")||l.contains("@controller")||l.contains("public static void main")||(l.matches("(?s).*\\bclass\\s+\\w+.*")&&l.contains("public "))) return "Java";
        if(l.contains("def ")||l.contains("if __name__")||(l.contains("print(")&&l.contains("import "))) return "Python";
        if((l.contains("select ")&&l.contains(" from "))||l.contains("insert into ")||l.contains("create table ")) return "SQL";
        if(l.contains("<html")||l.contains("<body")||l.contains("<div")||l.contains("<section")||l.contains("<style")||l.contains("<script")) return "HTML + CSS/JS";
        if(l.contains("@media")||l.contains("font-family:")||l.contains("display:")||l.contains("margin:")||l.contains("padding:")) return "CSS";
        if(l.contains("function ")||l.contains("=>")||l.contains("console.log")||l.contains("addEventListener")) return "JavaScript";
        if(l.contains("#include")||l.contains("std::")||l.contains("cout")) return "C++";
        return "Unknown / Other";
    }
}
