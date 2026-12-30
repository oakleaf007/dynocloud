package com.dyno.controller.webController;


import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller

public class AdminLogoutController {
	   private final SecurityContextLogoutHandler logoutHandler =
	            new SecurityContextLogoutHandler();

	    @PostMapping("/web/admin/logout")
	    public ResponseEntity<Void> logout(HttpServletRequest req,
	    		HttpServletResponse res,
	    		Authentication auth){
	    	
	    	logoutHandler.logout(req, res, auth);
	    	
	    	return ResponseEntity
	    			.status(HttpStatus.FOUND)
	    			.header(HttpHeaders.LOCATION,"/web/admin")
	    			.build();
	    	
	    }

}
