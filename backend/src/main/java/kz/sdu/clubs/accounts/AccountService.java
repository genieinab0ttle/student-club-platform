package kz.sdu.clubs.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

    private final AppUserRepository repository;

    public AccountService(AppUserRepository repository) {
        this.repository = repository;
    }

    public AppUser findByEmail(String email) {
        return repository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Account not approved"
            ));
    }
}