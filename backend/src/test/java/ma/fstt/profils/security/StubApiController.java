package ma.fstt.profils.security;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test double for the real endpoints (Jersey resources and GraphQL are not part of the MVC test
 * slice). It only exists to give the URL rules of the filter chain something to protect.
 */
@RestController
class StubApiController {

    @PostMapping("/api/auth/login")
    String login() {
        return "ok";
    }

    @GetMapping("/api/auth/me")
    String moi() {
        return "ok";
    }

    @GetMapping("/api/droits")
    String droits() {
        return "ok";
    }

    @GetMapping("/api/profils")
    String profils() {
        return "ok";
    }

    @PostMapping("/api/profils")
    String creerProfil() {
        return "ok";
    }

    @PutMapping("/api/profils/1")
    String modifierProfil() {
        return "ok";
    }

    @PostMapping("/graphql")
    String graphql() {
        return "ok";
    }

    @GetMapping("/api/inconnu")
    String inconnu() {
        return "ok";
    }
}
