package listener;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.ApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import mg.itu.miantra.annotation.Url;
import util.HttpMethod;
import util.Mapping;
import util.Session;
import util.UrlMethod;
import util.Utilitaire;

// @WebListener
public class Listener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {

        ServletContext context = sce.getServletContext();
        ApplicationContext springContext = WebApplicationContextUtils.getWebApplicationContext(context);

        if (springContext == null) {
            throw new RuntimeException("Le contexte spring n'a pas pu etre recuperer");
        }
        context.setAttribute("springContext", springContext);

        String packageName = context.getInitParameter("controller-package");

        HashMap<UrlMethod, Mapping> map = new HashMap<>();

        Utilitaire util = new Utilitaire();

        try {

            List<Class<?>> controllers = util.recupererClasseController(packageName,
                    mg.itu.miantra.annotation.Controller.class);

            for (Class<?> c : controllers) {

                List<Method> methods = util.methodWithAnnotation(c, Url.class);

                for (Method m : methods) {

                    Url annotation = m.getAnnotation(Url.class);

                    UrlMethod urlMethod = new UrlMethod(
                            annotation.value(),
                            HttpMethod.valueOf(annotation.method()));

                    Mapping mapping = new Mapping(c, m);

                    if (map.containsKey(urlMethod)) {
                        throw new RuntimeException(
                                "Mapping déjà existant : "
                                        + urlMethod.getUrl()
                                        + " "
                                        + urlMethod.getHttpMethod());
                    }

                    map.put(urlMethod, mapping);
                }
            }

            context.setAttribute("mapping", map);
            context.setAttribute("sessions", new ConcurrentHashMap<String, Session>());

            Map<Class<?>, Object> controllerInstance = new ConcurrentHashMap<>();
            context.setAttribute("controllerInstance", controllerInstance);

        } catch (Exception e) {
            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {

    }
}
