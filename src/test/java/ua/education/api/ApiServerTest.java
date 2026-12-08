package ua.education.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.education.model.*;
import ua.education.repository.*;
import java.net.URI;
import java.net.http.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class ApiServerTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private ValidatorFactory factory; private StudentRepository students; private CourseRepository courses; private ApiServer server; private HttpClient client; private String base;
    @BeforeEach void setUp() throws Exception {
        factory=Validation.buildDefaultValidatorFactory();students=new StudentRepository();courses=new CourseRepository();
        students.add(Student.of("ST-001","Іван Петренко","ivan@example.com",LocalDate.of(2000,1,2)));
        courses.add(Course.of("CS-001","Java Basics",new Instructor("INS-1","Олена Викладач","PhD"),CourseLevel.BEGINNER,150));
        server=new ApiServer(0,students,courses,factory.getValidator());server.start();base="http://localhost:"+server.port();client=HttpClient.newHttpClient();
    }
    @AfterEach void tearDown() throws Exception {if(server!=null)server.stop();if(factory!=null)factory.close();}
    private HttpResponse<String> send(String method,String path,String body,String contentType)throws Exception{
        HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(base+path));if(contentType!=null)b.header("Content-Type",contentType);
        b.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body));return client.send(b.build(),HttpResponse.BodyHandlers.ofString());
    }
    private void assertJsonContentType(HttpResponse<String> response) {
        String contentType = response.headers().firstValue("Content-Type").orElse("");
        assertTrue(contentType.contains("application/json"), contentType);
        assertTrue(contentType.contains("charset=UTF-8"), contentType);
    }

    private String student(String id,String name,String email,String date){return "{\"studentId\":\""+id+"\",\"name\":\""+name+"\",\"email\":\""+email+"\",\"birthDate\":\""+date+"\"}";}
    private String course(String id,String title){return "{\"courseCode\":\""+id+"\",\"title\":\""+title+"\",\"instructor\":{\"instructorCode\":\"INS-2\",\"fullName\":\"Олена\",\"degree\":\"PhD\"},\"difficulty\":\"BEGINNER\",\"price\":150.0}";}

    @Test void getStudentsCollectionReturnsJsonUtf8()throws Exception{var r=send("GET","/api/students",null,null);assertEquals(200,r.statusCode());assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("application/json"));assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("charset=UTF-8"));assertTrue(r.body().contains("Іван Петренко"));}
    @Test void getStudentByIdentity()throws Exception{assertEquals(200,send("GET","/api/students/ST-001",null,null).statusCode());}
    @Test void missingStudentReturnsApiError404() throws Exception {
        var response = send("GET", "/api/students/ST-999", null, null);
        assertEquals(404, response.statusCode());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(404, error.get("status").asInt());
        assertEquals("Not Found", error.get("error").asText());
        assertEquals("Студента не знайдено", error.get("message").asText());
        assertEquals("/api/students/ST-999", error.get("path").asText());
        assertTrue(error.get("violations").isArray());
        assertEquals(0, error.get("violations").size());
    }
    @Test void postStudentReturns201AndLocation()throws Exception{var r=send("POST","/api/students",student("ST-002","Марія","maria@example.com","2001-02-03"),"application/json");assertEquals(201,r.statusCode());String location=r.headers().firstValue("Location").orElseThrow();assertEquals(200,send("GET",location,null,null).statusCode());}
    @Test void invalidStudentReturnsAllValidationViolations() throws Exception {
        var response = send("POST", "/api/students",
                student("bad", "A", "wrong", "2018-01-01"), "application/json");
        assertEquals(400, response.statusCode());
        assertJsonContentType(response);
        JsonNode error = JSON.readTree(response.body());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Bad Request", error.get("error").asText());
        assertEquals("Тіло запиту не пройшло валідацію", error.get("message").asText());
        assertEquals("/api/students", error.get("path").asText());
        assertTrue(error.get("violations").isArray());
        assertTrue(error.get("violations").size() >= 2);
        assertTrue(error.get("violations").toString()
                .contains("Студент має бути не молодшим за 12 років"));
        assertTrue(error.get("violations").toString().contains("email"));
        assertEquals(1, students.size());
    }
    @Test void duplicateStudentReturns409() throws Exception {
        var response = send("POST", "/api/students",
                student("ST-001", "Інший студент", "other@example.com", "2001-01-01"),
                "application/json");
        assertEquals(409, response.statusCode());
        assertJsonContentType(response);
        JsonNode error = JSON.readTree(response.body());
        assertEquals(409, error.get("status").asInt());
        assertEquals("Conflict", error.get("error").asText());
        assertEquals("Об'єкт із такою identity вже існує", error.get("message").asText());
        assertEquals("/api/students", error.get("path").asText());
        assertTrue(error.get("violations").isArray());
        assertEquals(0, error.get("violations").size());
        assertEquals(1, students.size());
    }
    @Test void malformedJsonReturns400()throws Exception{assertEquals(400,send("POST","/api/students","{bad json","application/json").statusCode());}
    @Test void wrongContentTypeReturns415()throws Exception{assertEquals(415,send("POST","/api/students","{}","text/plain").statusCode());}
    @Test void putUpdatesExistingStudent()throws Exception{var r=send("PUT","/api/students/ST-001",student("ST-001","Нове Ім'я","new@example.com","2000-01-02"),"application/json");assertEquals(200,r.statusCode());assertTrue(send("GET","/api/students/ST-001",null,null).body().contains("Нове Ім'я"));}
    @Test void putRejectsIdentityChange()throws Exception{assertEquals(400,send("PUT","/api/students/ST-001",student("ST-002","Марія","maria@example.com","2001-01-01"),"application/json").statusCode());}
    @Test void putMissingStudentReturns404()throws Exception{assertEquals(404,send("PUT","/api/students/ST-999",student("ST-999","Марія","maria@example.com","2001-01-01"),"application/json").statusCode());}
    @Test void deleteReturns204AndThen404()throws Exception{assertEquals(204,send("DELETE","/api/students/ST-001",null,null).statusCode());assertEquals(404,send("GET","/api/students/ST-001",null,null).statusCode());}
    @Test void unsupportedMethodReturns405ApiError()throws Exception{var r=send("PATCH","/api/students", "{}", "application/json");assertEquals(405,r.statusCode());assertTrue(r.body().contains("Method Not Allowed"));}
    @Test void sortAndPaginationWorkAndUnknownSortIs400()throws Exception{students.add(Student.of("ST-002","Андрій","andrii@example.com",LocalDate.of(2001,1,1)));var asc=send("GET","/api/students?sort=studentId&order=ASC",null,null);var desc=send("GET","/api/students?sort=studentId&order=DESC",null,null);assertEquals(200,asc.statusCode());assertTrue(asc.body().indexOf("ST-001")<asc.body().indexOf("ST-002"));assertTrue(desc.body().indexOf("ST-002")<desc.body().indexOf("ST-001"));var page=send("GET","/api/students?sort=studentId&limit=1&offset=0",null,null);assertEquals(1,page.body().split("studentId",-1).length-1);assertEquals(400,send("GET","/api/students?sort=unknown",null,null).statusCode());assertEquals(400,send("GET","/api/students?limit=abc",null,null).statusCode());}
    @Test void studentFiltersAndStatsWork()throws Exception{var filtered=send("GET","/api/students?q=Іван&from=1999-01-01&to=2001-01-01",null,null);assertEquals(200,filtered.statusCode());assertTrue(filtered.body().contains("ST-001"));assertEquals(200,send("GET","/api/students/stats",null,null).statusCode());}
    @Test void courseCrudAndFiltersWork()throws Exception{assertEquals(200,send("GET","/api/courses",null,null).statusCode());var created=send("POST","/api/courses",course("CS-002","Java Advanced"),"application/json");assertEquals(201,created.statusCode());var filtered=send("GET","/api/courses?q=Java&minPrice=100&maxPrice=200&sort=price&order=ASC",null,null);assertEquals(200,filtered.statusCode());assertTrue(filtered.body().contains("CS-001"));assertEquals(200,send("GET","/api/courses/stats",null,null).statusCode());}
    @Test void putWithWrongContentTypeReturns415()throws Exception{assertEquals(415,send("PUT","/api/students/ST-001",student("ST-001","Іван Петренко","ivan@example.com","2000-01-02"),"text/plain").statusCode());}
    @Test void unknownJsonFieldReturns400()throws Exception{String body=student("ST-004","Олена","olena@example.com","2001-01-01").replace("}",",\"extra\":true}");assertEquals(400,send("POST","/api/students",body,"application/json").statusCode());}
    @Test void invalidOrderReturns400()throws Exception{assertEquals(400,send("GET","/api/courses?order=SIDEWAYS",null,null).statusCode());}
    @Test void deleteMissingStudentReturns404()throws Exception{assertEquals(404,send("DELETE","/api/students/ST-404",null,null).statusCode());}
    @Test void courseGetPutAndDeleteRoutesWork()throws Exception{
        assertTrue(send("GET","/api/courses/CS-001",null,null).body().contains("Java Basics"));
        assertEquals(200,send("PUT","/api/courses/CS-001",course("CS-001","Updated Java"),"application/json").statusCode());
        assertTrue(send("GET","/api/courses/CS-001",null,null).body().contains("Updated Java"));
        assertEquals(204,send("DELETE","/api/courses/CS-001",null,null).statusCode());
        assertEquals(404,send("GET","/api/courses/CS-001",null,null).statusCode());
    }

    @Test void courseCustomCrossFieldValidationIsApplied()throws Exception{
        String invalid=course("CS-004","Advanced Course").replace("BEGINNER","ADVANCED").replace("150.0","50.0");
        var response=send("POST","/api/courses",invalid,"application/json");
        assertEquals(400,response.statusCode());assertTrue(response.body().contains("price"));assertEquals(1,courses.size());
    }

    @Test void cyrillicTextSurvivesPostAndGet()throws Exception{var r=send("POST","/api/students",student("ST-003","Тетяна Шевченко","tanya@example.com","2002-03-04"),"application/json");assertEquals(201,r.statusCode());assertTrue(send("GET","/api/students/ST-003",null,null).body().contains("Тетяна Шевченко"));}
    @Test void postToResourcePathReturns405()throws Exception{var response=send("POST","/api/students/ST-001",student("ST-002","Марія","maria@example.com","2001-01-01"),"application/json");assertEquals(405,response.statusCode());assertTrue(response.body().contains("ApiError")||response.body().contains("Method Not Allowed"));}
    @Test void unknownEndpointReturnsApiError404()throws Exception{var response=send("GET","/api/unknown",null,null);assertEquals(404,response.statusCode());assertTrue(response.body().contains("Not Found"));}

    @Test void concurrentDuplicatePostsProduceOne201AndOne409()throws Exception{
        String body=student("ST-777","Concurrent Student","parallel@example.com","2000-05-06");ExecutorService pool=Executors.newFixedThreadPool(2);
        try{List<Callable<Integer>> calls=List.of(()->send("POST","/api/students",body,"application/json").statusCode(),()->send("POST","/api/students",body,"application/json").statusCode());List<Future<Integer>> results=pool.invokeAll(calls);List<Integer> codes=new ArrayList<>();for(Future<Integer> f:results)codes.add(f.get());assertEquals(1,codes.stream().filter(c->c==201).count());assertEquals(1,codes.stream().filter(c->c==409).count());assertEquals(2,students.size());}finally{pool.shutdownNow();}
    }
}
