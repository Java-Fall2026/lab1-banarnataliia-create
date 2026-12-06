package ua.education;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.education.api.ApiServer;
import ua.education.config.AppConfig;
import ua.education.loader.DataLoader;
import ua.education.loader.LoadResult;
import ua.education.model.Course;
import ua.education.model.Student;
import ua.education.repository.CourseRepository;
import ua.education.repository.StudentRepository;
import ua.education.storage.FileStorage;
import java.nio.file.Path;

public class Main {
    private static final Logger log=LoggerFactory.getLogger(Main.class);
    public static void main(String[] args)throws Exception{
        AppConfig config=new AppConfig("app.properties");int port=Integer.parseInt(config.required("server.port"));
        Path studentsInput=Path.of(config.required("data.students")),coursesInput=Path.of(config.required("data.courses"));
        Path studentsOutput=Path.of(config.required("data.savedStudents")),coursesOutput=Path.of(config.required("data.savedCourses"));
        ValidatorFactory factory=Validation.buildDefaultValidatorFactory();
        Validator validator=factory.getValidator();StudentRepository students=new StudentRepository();CourseRepository courses=new CourseRepository();
        LoadResult studentResult=new DataLoader<>(new FileStorage<>(Student.class),validator,students).load(studentsInput);
        LoadResult courseResult=new DataLoader<>(new FileStorage<>(Course.class),validator,courses).load(coursesInput);
        printResult("Студенти",studentResult);printResult("Курси",courseResult);
        ApiServer server=new ApiServer(port,students,courses,validator);server.start();
        System.out.println("REST API запущено: http://localhost:"+server.port());log.info("REST API started on port {}",server.port());
        Runtime.getRuntime().addShutdownHook(new Thread(()->{
            try{server.stop();new FileStorage<>(Student.class).save(studentsOutput,students.findAll());new FileStorage<>(Course.class).save(coursesOutput,courses.findAll());log.info("Repositories saved during shutdown");}
            catch(Exception exception){log.error("Could not stop server or save repositories",exception);}
            finally{factory.close();}
        },"api-shutdown"));
    }
    private static void printResult(String name,LoadResult result){System.out.printf("%s: прочитано=%d, додано=%d, відкинуто=%d%n",name,result.readCount(),result.addedCount(),result.rejectedCount());}
}
