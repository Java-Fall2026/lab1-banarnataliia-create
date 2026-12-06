package ua.education.api;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
public final class RequestSupport {
    private RequestSupport(){}
    public static String identity(HttpServletRequest request){String p=request.getPathInfo(); if(p==null||p.equals("/"))throw ApiException.notFound("Missing identity","Ресурс не знайдено"); String raw=p.substring(1); if(raw.isBlank()||raw.contains("/"))throw ApiException.notFound("Invalid resource path","Шлях не знайдено"); return raw;}
    public static int integer(String value,String name,int def,int min){if(value==null)return def;if(!value.matches("[0-9]{1,10}")||(value.length()==10&&value.compareTo("2147483647")>0))throw ApiException.badRequest(name+" must be a valid integer","Параметр "+name+" має бути коректним цілим числом");int n=Integer.parseInt(value);if(n<min)throw ApiException.badRequest(name+" below minimum", "Параметр "+name+" має бути не меншим за "+min);return n;}
    public static <T> List<T> paginate(List<T> list,HttpServletRequest req){int offset=integer(req.getParameter("offset"),"offset",0,0);int limit=integer(req.getParameter("limit"),"limit",Integer.MAX_VALUE,1);if(offset>=list.size())return List.of();return list.subList(offset,(int)Math.min((long)list.size(),(long)offset+limit));}
    public static String encode(String value){return java.net.URLEncoder.encode(value,StandardCharsets.UTF_8).replace("+","%20");}
}
