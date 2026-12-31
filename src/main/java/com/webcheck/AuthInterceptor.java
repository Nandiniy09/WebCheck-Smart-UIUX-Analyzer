package com.webcheck;
import jakarta.servlet.http.HttpServletRequest;import jakarta.servlet.http.HttpServletResponse;import org.springframework.stereotype.Component;import org.springframework.web.servlet.HandlerInterceptor;
@Component public class AuthInterceptor implements HandlerInterceptor{
 public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler)throws Exception{String p=req.getRequestURI();if(p.equals("/")||p.equals("/login")||p.equals("/register")||p.startsWith("/css/")||p.startsWith("/js/")||p.startsWith("/images/")||p.equals("/error"))return true;if(req.getSession(false)==null||req.getSession(false).getAttribute("USER_ID")==null){res.sendRedirect("/login");return false;}return true;}
}
