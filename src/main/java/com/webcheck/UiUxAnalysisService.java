package com.webcheck;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.*;

@Service
public class UiUxAnalysisService {
  public Map<String,Object> analyze(String s){
    String src=s==null?"":s; Map<String,Object> m=new LinkedHashMap<>();
    m.put("ui", module("UI / Visual", ui(src))); m.put("ux",module("UX / Flow",ux(src))); m.put("code",module("Code Quality",code(src))); m.put("responsive",module("Responsive",responsive(src))); m.put("accessibility",module("Accessibility",access(src))); m.put("design",module("Design & Layout",design(src))); m.put("typography",module("Color & Typography",type(src))); m.put("interactive",module("Interactive Elements",interactive(src)));
    int total=0; for(Object x:m.values()) total+=((Number)((Map<?,?>)x).get("score")).intValue();
    Map<String,Object> out=new LinkedHashMap<>(); out.put("modules",m); out.put("score",Math.round(total/(float)m.size())); return out;
  }
  private Map<String,Object> module(String n,R r){return Map.of("name",n,"score",r.score,"checks",r.checks,"findings",r.findings);}
  record R(int score,List<String> findings,List<String> checks){}
  private R ui(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();int h=count(s,"<h[1-6]\\b"),b=count(s,"<(button|a)\\b"),img=count(s,"<img\\b");c.add("Headings: "+h);c.add("Actions: "+b);c.add("Images: "+img);if(h==0){x-=15;f.add("Add a clear heading hierarchy.");}if(b==0){x-=15;f.add("Add clear navigation or calls to action.");}if(img>0&&count(s,"<img[^>]*\\balt\\s*=")==0){x-=15;f.add("Add meaningful image alt text.");}return r(x,f,c);}
  private R ux(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();int nav=count(s,"<nav\\b"),forms=count(s,"<form\\b"),labels=count(s,"<label\\b");c.add("Navigation regions: "+nav);c.add("Forms: "+forms);c.add("Labels: "+labels);if(nav==0){x-=12;f.add("Add semantic navigation for easier wayfinding.");}if(forms>0&&labels<forms){x-=15;f.add("Associate form fields with visible labels.");}return r(x,f,c);}
  private R code(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();int lines=s.isBlank()?0:s.split("\\R",-1).length;int inline=count(s,"style=")+count(s,"on[a-z]+\\s*=");c.add("Source lines: "+lines);c.add("Inline declarations: "+inline);c.add("Scripts: "+count(s,"<script\\b"));if(inline>8){x-=12;f.add("Reduce inline styles and event handlers.");}if(s.contains("eval(")||s.contains("innerHTML =")){x-=10;f.add("Review dynamic HTML execution patterns.");}return r(x,f,c);}
  private R responsive(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();boolean vp=s.matches("(?is).*<meta[^>]+name=[\\\"']viewport[\\\"'].*");int media=count(s,"@media"),fixed=count(s,"width\\s*:\\s*[7-9][0-9]{2,3}px");c.add("Viewport: "+(vp?"Yes":"No"));c.add("Media queries: "+media);c.add("Large fixed widths: "+fixed);if(!vp){x-=25;f.add("Add the responsive viewport meta tag.");}if(media==0){x-=18;f.add("Add responsive breakpoints for mobile/tablet.");}if(fixed>2){x-=10;f.add("Review large fixed widths for overflow.");}return r(x,f,c);}
  private R access(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();boolean lang=s.matches("(?is).*<html[^>]+lang=[\\\"'][^\\\"']+[\\\"']");int img=count(s,"<img\\b"),alt=count(s,"<img[^>]*\\balt\\s*="),inp=count(s,"<input\\b"),lab=count(s,"<label\\b");c.add("Language: "+(lang?"Yes":"No"));c.add("Images with alt: "+alt+" / "+img);c.add("Labels: "+lab+" / "+inp);if(!lang){x-=15;f.add("Declare the page language.");}if(img>alt){x-=18;f.add("Add meaningful alt text to images.");}if(inp>lab){x-=12;f.add("Provide accessible form labels.");}return r(x,f,c);}
  private R design(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();int rules=count(s,"\\{[^{}]*:[^{}]*\\}");c.add("CSS rule blocks: "+rules);if(rules<3){x-=15;f.add("Add consistent layout and component styling.");}return r(x,f,c);}
  private R type(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();int sizes=count(s,"font-size\\s*:");c.add("Font-size declarations: "+sizes);if(sizes==0){x-=10;f.add("Define a readable typography scale.");}return r(x,f,c);}
  private R interactive(String s){int x=100;List<String>f=new ArrayList<>(),c=new ArrayList<>();int btn=count(s,"<button\\b")+count(s,"<a\\b");c.add("Interactive controls: "+btn);if(btn==0){x-=18;f.add("Add clear interactive controls for user tasks.");}if(count(s,"<button[^>]*>\\s*</button>")>0){x-=10;f.add("Give empty buttons accessible names.");}return r(x,f,c);}
  private R r(int x,List<String>f,List<String>c){return new R(Math.max(0,Math.min(100,x)),f,c);}
  private int count(String s,String p){Matcher m=Pattern.compile(p,Pattern.CASE_INSENSITIVE|Pattern.MULTILINE).matcher(s);int n=0;while(m.find())n++;return n;}
}
