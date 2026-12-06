package ua.education.api;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;

public class LoggingFilter implements Filter {
    private static final Logger log=LoggerFactory.getLogger(LoggingFilter.class);
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req=(HttpServletRequest)request; StatusResponse wrapped=new StatusResponse((HttpServletResponse)response); long start=System.nanoTime();
        try { chain.doFilter(request,wrapped); } finally {
            long ms=(System.nanoTime()-start)/1_000_000; int status=wrapped.getStatus(); String path=req.getRequestURI()+(req.getQueryString()==null?"":"?"+req.getQueryString());
            if(status>=500)log.error("{} {} {} {} ms",req.getMethod(),path,status,ms); else if(status>=400)log.warn("{} {} {} {} ms",req.getMethod(),path,status,ms); else log.info("{} {} {} {} ms",req.getMethod(),path,status,ms);
        }
    }
    private static class StatusResponse extends HttpServletResponseWrapper {
        private int status=SC_OK; StatusResponse(HttpServletResponse response){super(response);}
        @Override public void setStatus(int value){status=value;super.setStatus(value);}
        @Override public void sendError(int value)throws IOException{status=value;super.sendError(value);}
        @Override public void sendError(int value,String message)throws IOException{status=value;super.sendError(value,message);}
    }
}
