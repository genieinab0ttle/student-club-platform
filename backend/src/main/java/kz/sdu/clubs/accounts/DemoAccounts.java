package kz.sdu.clubs.accounts;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@org.springframework.core.annotation.Order(10)
@ConditionalOnProperty(
    name = "demo.accounts.enabled",
    havingValue = "true"
)
public class DemoAccounts implements CommandLineRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;

    @Value("${demo.accounts.head-email}")
    private String headEmail;

    @Value("${demo.accounts.head-password}")
    private String headPassword;

    @Value("${demo.accounts.member-email}")
    private String memberEmail;

    @Value("${demo.accounts.member-password}")
    private String memberPassword;

    @Value("${demo.accounts.coordinator-email}")
    private String coordinatorEmail;

    @Value("${demo.accounts.coordinator-password}")
    private String coordinatorPassword;

    @Value("${demo.accounts.candidate-email:candidate@sdu.edu.kz}") private String candidateEmail;
    @Value("${demo.accounts.candidate-password:}") private String candidatePassword;
    @Value("${demo.accounts.finance-email:finance@sdu.edu.kz}") private String financeEmail;
    @Value("${demo.accounts.finance-password:}") private String financePassword;
    @Value("${demo.accounts.student-email:student@sdu.edu.kz}") private String studentEmail;
    @Value("${demo.accounts.student-password:}") private String studentPassword;

    public DemoAccounts(
            AppUserRepository repository,
            PasswordEncoder encoder
    ) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        addAccount(
            headEmail, headPassword,
            "Winx Club Head", Role.CLUB_HEAD, "WINX"
        );

        addAccount(
            memberEmail, memberPassword,
            "Winx Club Member", Role.MEMBER, "WINX"
        );

        addAccount(
            coordinatorEmail, coordinatorPassword,
            "Room Coordinator", Role.ROOM_COORDINATOR, null
        );
        if (!candidatePassword.isBlank()) addAccount(candidateEmail,candidatePassword,"Club Candidate",Role.CANDIDATE,null);
        if (!studentPassword.isBlank()) addAccount(studentEmail,studentPassword,"SDU Student",Role.STUDENT,null);
        if (!financePassword.isBlank()) addAccount(financeEmail,financePassword,"Finance Staff",Role.FINANCE_STAFF,null);
    }

    private void addAccount(
            String email,
            String password,
            String name,
            Role role,
            String clubCode
    ) {
        if (email == null || email.isBlank()
                || password == null || password.length() < 8) {
            throw new IllegalStateException(
                "Demo accounts require an email and a password of at least 8 characters"
            );
        }

        if (repository.findByEmail(email).isEmpty()) {
            repository.save(new AppUser(
                email,
                encoder.encode(password),
                name,
                role,
                clubCode
            ));
        }
    }
}