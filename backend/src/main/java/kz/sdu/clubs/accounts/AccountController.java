package kz.sdu.clubs.accounts;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    public record AccountView(
        Long id,
        String email,
        String displayName,
        Role role,
        String clubCode
    ) {
    }

    @GetMapping("/me")
    public AccountView me(Principal principal) {
        AppUser account =
            accountService.findByEmail(principal.getName());

        return new AccountView(
            account.getId(),
            account.getEmail(),
            account.getDisplayName(),
            account.getRole(),
            account.getClubCode()
        );
    }
}