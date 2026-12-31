package com.webcheck;

import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    public AuthController(UserRepository users){this.users=users;}

    @PostMapping("/login")
    public String login(@RequestParam String login,@RequestParam String password,HttpSession session,Model model){
        var found=users.findByLogin(login.trim());
        if(found.isEmpty() || !encoder.matches(password,found.get().passwordHash())){
            model.addAttribute("login", login);
            model.addAttribute("error","Name/email or password is incorrect.");
            return "login";
        }
        session.setAttribute("USER_ID",found.get().id());
        return "redirect:/analysis";
    }
    @PostMapping("/register")
    public String register(@RequestParam String name,@RequestParam String email,@RequestParam String password,@RequestParam(required=false,defaultValue="Student") String role,HttpSession session,Model model){
        name=name.trim();email=email.trim().toLowerCase();role=role.trim();
        model.addAttribute("name", name);
        model.addAttribute("email", email);
        model.addAttribute("role", role);
        if(name.length()<2){model.addAttribute("error","Please enter your name.");return "register";}
        if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")){model.addAttribute("error","Please enter a valid email.");return "register";}
        if(password.length()<6){model.addAttribute("error","Password must be at least 6 characters.");return "register";}
        if(users.existsByEmail(email)){model.addAttribute("error","An account with this email already exists.");return "register";}
        long id=users.create(name,email,encoder.encode(password),role.isBlank()?"Student":role);session.setAttribute("USER_ID",id);return "redirect:/analysis";
    }
    @PostMapping("/logout")
    public String logout(HttpSession session){session.invalidate();return "redirect:/login";}
}
