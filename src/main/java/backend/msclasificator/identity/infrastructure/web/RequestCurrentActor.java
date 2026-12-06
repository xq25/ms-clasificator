package backend.msclasificator.identity.infrastructure.web;

import backend.msclasificator.identity.application.port.out.CurrentActor;
import backend.msclasificator.identity.domain.Actor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

// Adaptador del puerto CurrentActor: el SecurityInterceptor guarda el Actor como atributo de la petición (ADR-014).
@Component
public class RequestCurrentActor implements CurrentActor {

    static final String ATTRIBUTE = RequestCurrentActor.class.getName() + ".ACTOR";

    public static void store(HttpServletRequest request, Actor actor) {
        request.setAttribute(ATTRIBUTE, actor);
    }

    @Override
    public Actor get() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return Actor.SYSTEM;
        }
        Object actor = attributes.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return actor instanceof Actor a ? a : Actor.SYSTEM;
    }
}
