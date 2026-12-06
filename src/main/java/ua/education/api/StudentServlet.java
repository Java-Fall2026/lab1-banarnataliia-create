package ua.education.api;

import jakarta.servlet.http.*;
import ua.education.model.Student;
import ua.education.repository.StudentRepository;
import ua.education.repository.SortOrder;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class StudentServlet extends HttpServlet {
    private final StudentRepository repository; private final JsonSupport json;
    private final Map<String,Comparator<Student>> comparators=Map.of(
            "studentId",Comparator.comparing(Student::studentId),
            "name",Comparator.comparing(Student::name),
            "birthDate",Comparator.comparing(Student::birthDate));
    public StudentServlet(StudentRepository repository,JsonSupport json){this.repository=repository;this.json=json;}
    @Override protected void service(HttpServletRequest req,HttpServletResponse res)throws IOException{
        switch(req.getMethod()){case "GET"->doGet(req,res);case "POST"->doPost(req,res);case "PUT"->doPut(req,res);case "DELETE"->doDelete(req,res);default->throw ApiException.methodNotAllowed("Unsupported method","Цей HTTP-метод не підтримується");}
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{
        String path=req.getPathInfo();
        if(path==null||path.isEmpty()||path.equals("/")){json.write(res,200,collection(req));return;}
        if(path.equals("/stats")){json.write(res,200,repository.countByEmailDomain());return;}
        Student value=repository.findByIdentity(RequestSupport.identity(req)).orElseThrow(()->ApiException.notFound("Student not found","Студента не знайдено"));json.write(res,200,value);
    }
    private List<Student> collection(HttpServletRequest req){
        List<Student> result=repository.findAll(); String q=req.getParameter("q"); if(q!=null)result=repository.findByName(q);
        String from=req.getParameter("from"),to=req.getParameter("to");
        if(from!=null||to!=null){if(from==null||to==null)throw ApiException.badRequest("Both from and to are required","Параметри from і to потрібно передавати разом");LocalDate a=LocalDate.parse(from),b=LocalDate.parse(to);if(a.isAfter(b))throw ApiException.badRequest("Invalid date range","Дата from не може бути пізнішою за to");List<Student> range=repository.findByBirthDateBetween(a,b);result=result.stream().filter(range::contains).toList();}
        String sort=req.getParameter("sort");if(sort==null)sort="studentId";Comparator<Student> cmp=comparators.get(sort);if(cmp==null)throw ApiException.badRequest("Unknown sort field: "+sort,"Невідоме поле сортування: "+sort);
        SortOrder order=parseOrder(req.getParameter("order"));if(order==SortOrder.DESC)cmp=cmp.reversed();List<Student> filtered=result;List<Student> sorted=repository.findAllSorted(cmp).stream().filter(filtered::contains).toList();return RequestSupport.paginate(sorted,req);
    }
    private SortOrder parseOrder(String value){if(value==null||value.equalsIgnoreCase("ASC"))return SortOrder.ASC;if(value.equalsIgnoreCase("DESC"))return SortOrder.DESC;throw ApiException.badRequest("order must be ASC or DESC","Параметр order має бути ASC або DESC");}
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException{String p=req.getPathInfo();if(p!=null&&!p.equals("/")&&!p.isEmpty()){if(p.substring(1).contains("/"))throw ApiException.notFound("Resource path not found","Запитаний шлях не знайдено");throw ApiException.methodNotAllowed("POST only supports collection","POST дозволений лише для колекції");}Student item=json.readValid(req,Student.class);repository.add(item);res.setHeader("Location","/api/students/"+RequestSupport.encode(repository.identityOf(item)));json.write(res,201,item);}
    @Override protected void doPut(HttpServletRequest req,HttpServletResponse res)throws IOException{String path=req.getPathInfo();if(path==null||path.equals("/"))throw ApiException.methodNotAllowed("PUT requires identity","PUT потребує identity ресурсу");String id=RequestSupport.identity(req);Student item=json.readValid(req,Student.class);if(!id.equals(repository.identityOf(item)))throw ApiException.badRequest("Identity mismatch","Identity у тілі має збігатися з identity у шляху");if(!repository.replace(item))throw ApiException.notFound("Student not found","Студента не знайдено");json.write(res,200,item);}
    @Override protected void doDelete(HttpServletRequest req,HttpServletResponse res){String path=req.getPathInfo();if(path==null||path.equals("/"))throw ApiException.methodNotAllowed("DELETE requires identity","DELETE потребує identity ресурсу");String id=RequestSupport.identity(req);if(!repository.removeByIdentity(id))throw ApiException.notFound("Student not found","Студента не знайдено");res.setStatus(204);}
}
