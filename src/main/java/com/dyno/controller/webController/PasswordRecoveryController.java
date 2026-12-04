package com.dyno.controller.webController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.dyno.dto.PasswordResetReq;
import com.dyno.dto.RecoveryVerifyReq;
import com.dyno.service.RecoveryVerifyService;
import com.dyno.service.impl.PasswordRecoveryService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/web")
public class PasswordRecoveryController {

    private final RecoveryVerifyService recoveryVerifyService;
    private final PasswordRecoveryService recoveryService;

    public PasswordRecoveryController(
            RecoveryVerifyService recoveryVerifyService,
            PasswordRecoveryService recoveryService) {
        this.recoveryVerifyService = recoveryVerifyService;
        this.recoveryService = recoveryService;
    }

    
    @PostMapping("/forgot-password")
    public String recoveryVerify(
            @ModelAttribute RecoveryVerifyReq request,
            HttpSession session) {

    	 try {
    	        String resetToken =
    	                recoveryVerifyService.recoveryVerify(request);

    	        session.setAttribute("PASSWORD_RESET_TOKEN", resetToken);

    	        return "redirect:/reset-password.html";

    	    } catch (Exception ex) {
    	    	System.out.println(ex);
    	        return "redirect:/recovery-error.html";
    	    }
    }
    @GetMapping("/reset-password")
    public String resetPasswordPage(HttpSession session) {

        if (session.getAttribute("PASSWORD_RESET_TOKEN") == null) {
            return "redirect:/forgot-password";
        }

        return "redirect:reset-password.html";
    }
    
    @PostMapping("/reset-password")
    public String resetPassword(
            @ModelAttribute PasswordResetReq request,
            HttpSession session) {

        String resetToken = (String)
                session.getAttribute("PASSWORD_RESET_TOKEN");

        if (resetToken == null) {
            return "redirect:/forgot.html";
        }

        request.setResetToken(resetToken);

        recoveryService.resetPassword(request);

        session.removeAttribute("PASSWORD_RESET_TOKEN");

        return "redirect:/?reset=success";
    }
}