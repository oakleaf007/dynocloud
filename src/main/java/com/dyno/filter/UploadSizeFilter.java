//package com.dyno.filter;
//
//import java.io.IOException;
//
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.stereotype.Component;
//import org.springframework.web.filter.OncePerRequestFilter;
//
//import com.dyno.entity.User;
//import com.dyno.repository.UserRepository;
//import com.dyno.service.StorageQuotaService;
//import com.dyno.service.UserService;
//
//import jakarta.servlet.FilterChain;
//import jakarta.servlet.ServletException;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//
//
//public class UploadSizeFilter extends OncePerRequestFilter {
//	
//	private final StorageQuotaService quotaService;
//	private final UserService userService;
//	
//	public UploadSizeFilter(StorageQuotaService quotaService, UserService userService) {
//	
//		this.quotaService = quotaService;
//		this.userService = userService;
//	
//	}
//
//	@Override
//	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
//			throws ServletException, IOException {
//		// TODO Auto-generated method stub
//		if(!request.getRequestURI().equals("/web/files/upload")) {
//			filterChain.doFilter(request, response);
//			return;
//		}
//		
//		long contentLength = request.getContentLengthLong();
//		if(contentLength<0) {
//			response.sendError(411, "Content-Length required");
//			return;
//		}
//	
//		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
//		System.out.println("Authentication: " + auth);
//		
//		
//		String username="";
//		if(auth!=null && auth.isAuthenticated()) {
//			username = auth.getName();
//			System.out.println("Extracted username in filter:"+ username); 
//		}
//		
////		Calculates and returns available storage
//		
//		User user = userService.getUserByUsername(username);
//		
//		
//		
//		long availableBytes =  quotaService.checkQuota(user.getId());
//		
//		
//		
//		System.out.println("Storage available:"+availableBytes);
//		
//		System.out.println("Upaloading/request size: "+contentLength);
//		if(availableBytes<=0 || availableBytes< contentLength) {
//			System.out.println(" Rejecting upload");
//			response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
//			response.setContentType("text/plain;charset=UTF-8");
//			
//			response.getWriter().write(
//					"Insufficeient storage space available: " + availableBytes +"bytes."+
//						"uploading size : ~"+contentLength
//					
//					);
//			  response.flushBuffer();
//			return;
//		}
//		
//		
//		
//		
//		filterChain.doFilter(request, response);
//		
//	}
//	
//	
//
//}
