package backend.msclasificator.identity.application.port.out;

import backend.msclasificator.identity.domain.Actor;

// Puerto hacia "quién hace la petición actual" (ADR-014). Sin petición o sin actor devuelve Actor.SYSTEM:
// los endpoints internos (/api/public/**) no pasan por el interceptor y corren sin reglas de pertenencia.
public interface CurrentActor {

    Actor get();
}
