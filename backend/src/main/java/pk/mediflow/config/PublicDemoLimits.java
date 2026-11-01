package pk.mediflow.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;

/** Single-instance public-demo admission limits; no external cache or database. */
@Configuration
@Profile("live & portfolio-demo")
public class PublicDemoLimits implements HttpSessionListener {
    private int sessions;
    private final Map<String, Window> windows=new HashMap<>();
    private record Window(long minute,int requests,int logins) { }
    @Override public synchronized void sessionCreated(HttpSessionEvent event) { sessions++; }
    @Override public synchronized void sessionDestroyed(HttpSessionEvent event) { sessions--; }
    @Bean ServletListenerRegistrationBean<PublicDemoLimits> demoSessionListener() {
        return new ServletListenerRegistrationBean<>(this);
    }
    @Bean FilterRegistrationBean<OncePerRequestFilter> demoLimitsFilter() {
        var filter=new OncePerRequestFilter() {
            @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
                String path=request.getRequestURI();
                if (!path.startsWith("/api/") || path.equals("/api/health")) { chain.doFilter(request,response); return; }
                boolean write=!Set.of("GET","HEAD","OPTIONS").contains(request.getMethod());
                synchronized(PublicDemoLimits.this) {
                    long minute=System.currentTimeMillis()/60000;
                    windows.entrySet().removeIf(e->e.getValue().minute()!=minute);
                    // remoteAddr is set by the hosting platform's trusted forwarding layer.
                    String key=request.getRemoteAddr();
                    if (!windows.containsKey(key)&&windows.size()>=2000) { reject(response,503,"Demo is busy. Try again shortly."); return; }
                    Window old=windows.getOrDefault(key,new Window(minute,0,0));
                    int logins=old.logins()+(path.equals("/api/auth/login")?1:0);
                    if(old.requests()>=240 || logins>10) { reject(response,429,"Too many requests. Please wait one minute."); return; }
                    windows.put(key,new Window(minute,old.requests()+1,logins));
                    HttpSession session=request.getSession(false);
                    if(session!=null&&System.currentTimeMillis()-session.getCreationTime()>3600000) {
                        session.invalidate(); reject(response,401,"Demo session expired. Log in again."); return;
                    }
                    if(session==null&&(write||path.equals("/api/auth/csrf"))) {
                        if(sessions>=50) { reject(response,503,"All demo sessions are occupied. Please try later."); return; }
                        session=request.getSession(true);
                    }
                    if(write&&session!=null&&!path.equals("/api/auth/logout")) {
                        Integer used=(Integer)session.getAttribute("demo.writeCount");
                        if(used!=null&&used>=100) { reject(response,429,"Demo action limit reached. Log out and start a new session."); return; }
                        session.setAttribute("demo.writeCount",used==null?1:used+1);
                    }
                }
                chain.doFilter(request,response);
            }
        };
        var registration=new FilterRegistrationBean<OncePerRequestFilter>(filter);
        // After Boot's forwarded-header filter; before Spring Security and CSRF session creation.
        registration.setOrder(-110);
        return registration;
    }
    private static void reject(HttpServletResponse response,int status,String detail) throws IOException {
        response.setStatus(status); response.setContentType("application/problem+json");
        response.setHeader("Retry-After","60");
        response.getWriter().write("{\"status\":"+status+",\"detail\":\""+detail+"\"}");
    }
}
