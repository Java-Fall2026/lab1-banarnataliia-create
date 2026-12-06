package ua.education.api;

import jakarta.servlet.http.*;
import ua.education.model.Course;
import ua.education.model.CourseLevel;
import ua.education.repository.CourseRepository;
import ua.education.repository.SortOrder;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class CourseServlet extends HttpServlet {
    private final CourseRepository repository; private final JsonSupport json;
    private final Map<String,Comparator<Course>> comparators=Map.of(
            "courseCode",Comparator.comparing(Course::getCourseCode),
            "title",Comparator.comparing(Course::getTitle),
            "price",Comparator.comparingDouble(Course::getPrice));
    public CourseServlet(CourseRepository repository,JsonSupport json){this.repository=repository;this.json=json;}
    @Override protected void service(HttpServletRequest req,HttpServletResponse res)throws IOException{switch(req.getMethod()){case "GET"->doGet(req,res);case "POST"->doPost(req,res);case "PUT"->doPut(req,res);case "DELETE"->doDelete(req,res);default->throw ApiException.methodNotAllowed("Unsupported method","Цей HTTP-метод не підтримується");}}
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{
        String path=req.getPathInfo();if(path==null||path.isEmpty()||path.equals("/")){json.write(res,200,collection(req));return;}if(path.equals("/stats")){json.write(res,200,repository.countByDifficulty());return;}
        Course item=repository.findByIdentity(RequestSupport.identity(req)).orElseThrow(()->ApiException.notFound("Course not found","Курс не знайдено"));json.write(res,200,item);
    }
    private List<Course> collection(HttpServletRequest req){
        List<Course> result=repository.findAll();String q=req.getParameter("q");if(q!=null)result=repository.findByTitle(q);
        String minText=req.getParameter("minPrice"),maxText=req.getParameter("maxPrice");if(minText!=null||maxText!=null){double min=parsePrice(minText,0,"minPrice"),max=parsePrice(maxText,Double.MAX_VALUE,"maxPrice");if(min>max)throw ApiException.badRequest("minPrice exceeds maxPrice","minPrice не може перевищувати maxPrice");List<Course> range=repository.findByPriceBetween(min,max);result=result.stream().filter(range::contains).toList();}
        String sort=req.getParameter("sort");if(sort==null)sort="courseCode";Comparator<Course> cmp=comparators.get(sort);if(cmp==null)throw ApiException.badRequest("Unknown sort field: "+sort,"Невідоме поле сортування: "+sort);SortOrder order=parseOrder(req.getParameter("order"));if(order==SortOrder.DESC)cmp=cmp.reversed();List<Course> filtered=result;List<Course> sorted=repository.findAllSorted(cmp).stream().filter(filtered::contains).toList();return RequestSupport.paginate(sorted,req);
    }
    private double parsePrice(String value,double fallback,String name){if(value==null)return fallback;if(!value.matches("[0-9]+(?:\\.[0-9]+)?"))throw ApiException.badRequest(name+" must be a non-negative number","Параметр "+name+" має бути невід’ємним числом");double parsed=Double.parseDouble(value);if(!Double.isFinite(parsed))throw ApiException.badRequest(name+" must be finite","Параметр "+name+" має бути скінченним числом");return parsed;}
    private SortOrder parseOrder(String value){if(value==null||value.equalsIgnoreCase("ASC"))return SortOrder.ASC;if(value.equalsIgnoreCase("DESC"))return SortOrder.DESC;throw ApiException.badRequest("order must be ASC or DESC","Параметр order має бути ASC або DESC");}
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException{String p=req.getPathInfo();if(p!=null&&!p.equals("/")&&!p.isEmpty()){if(p.substring(1).contains("/"))throw ApiException.notFound("Resource path not found","Запитаний шлях не знайдено");throw ApiException.methodNotAllowed("POST only supports collection","POST дозволений лише для колекції");}Course item=json.readValid(req,Course.class);repository.add(item);res.setHeader("Location","/api/courses/"+RequestSupport.encode(repository.identityOf(item)));json.write(res,201,item);}
    @Override protected void doPut(HttpServletRequest req,HttpServletResponse res)throws IOException{String path=req.getPathInfo();if(path==null||path.equals("/"))throw ApiException.methodNotAllowed("PUT requires identity","PUT потребує identity ресурсу");String id=RequestSupport.identity(req);Course item=json.readValid(req,Course.class);if(!id.equals(repository.identityOf(item)))throw ApiException.badRequest("Identity mismatch","Identity у тілі має збігатися з identity у шляху");if(!repository.replace(item))throw ApiException.notFound("Course not found","Курс не знайдено");json.write(res,200,item);}
    @Override protected void doDelete(HttpServletRequest req,HttpServletResponse res){String path=req.getPathInfo();if(path==null||path.equals("/"))throw ApiException.methodNotAllowed("DELETE requires identity","DELETE потребує identity ресурсу");String id=RequestSupport.identity(req);if(!repository.removeByIdentity(id))throw ApiException.notFound("Course not found","Курс не знайдено");res.setStatus(204);}
}
