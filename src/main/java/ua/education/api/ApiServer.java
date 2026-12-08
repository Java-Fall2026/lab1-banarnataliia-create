package ua.education.api;

import jakarta.servlet.DispatcherType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.eclipse.jetty.ee10.servlet.FilterHolder;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import ua.education.repository.CourseRepository;
import ua.education.repository.StudentRepository;
import java.util.EnumSet;

public class ApiServer {
    private final int configuredPort; private final StudentRepository students; private final CourseRepository courses; private final Validator validator;
    private Server server; private int actualPort; private ValidatorFactory ownedValidatorFactory;
    public ApiServer(int port,StudentRepository students,CourseRepository courses){this(port,students,courses,null);}
    public ApiServer(int port,StudentRepository students,CourseRepository courses,Validator validator){if(port<0||port>65535)throw new IllegalArgumentException("Port must be between 0 and 65535");this.configuredPort=port;this.students=students;this.courses=courses;this.validator=validator;}
    public synchronized void start() throws Exception {
        if(server!=null&&server.isStarted())return;
        Server candidate=new Server();ServerConnector connector=new ServerConnector(candidate);connector.setPort(configuredPort);candidate.addConnector(connector);
        Validator useValidator=validator; if(useValidator==null){ownedValidatorFactory=Validation.buildDefaultValidatorFactory();useValidator=ownedValidatorFactory.getValidator();}
        JsonSupport json=JsonSupport.create(useValidator);ServletContextHandler context=new ServletContextHandler();context.setContextPath("/");
        context.addServlet(
                new ServletHolder(new StudentServlet(students, json)),
                "/api/students/*"
        );
        context.addServlet(
                new ServletHolder(new CourseServlet(courses, json)),
                "/api/courses/*"
        );
        context.addServlet(new ServletHolder(new NotFoundServlet()), "/*");

        // LoggingFilter is outermost and therefore logs the final status
        // after ErrorHandlingFilter has converted failures into ApiError.
        context.addFilter(
                new FilterHolder(new LoggingFilter()),
                "/*",
                EnumSet.of(DispatcherType.REQUEST)
        );
        context.addFilter(
                new FilterHolder(new ErrorHandlingFilter(json)),
                "/*",
                EnumSet.of(DispatcherType.REQUEST)
        );
        candidate.setHandler(context);candidate.start();server=candidate;actualPort=connector.getLocalPort();
    }
    public synchronized void stop() throws Exception {if(server!=null){server.stop();server=null;}if(ownedValidatorFactory!=null){ownedValidatorFactory.close();ownedValidatorFactory=null;}}
    public int port(){return actualPort==0?configuredPort:actualPort;}
}
