package kz.sdu.clubs.accounts;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccessPolicy {

  private final AccountService accounts;

  public AccessPolicy(AccountService accounts) {
    this.accounts = accounts;
  }

  public AppUser require(String email, Role... roles) {
    AppUser u = accounts.findByEmail(email);
    if (
      !Arrays.asList(roles).contains(u.getRole())
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "You do not have permission for this action"
    );
    return u;
  }

  public String club(AppUser user) {
    if (
      user.getClubCode() == null || user.getClubCode().isBlank()
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "Club membership is required"
    );
    return user.getClubCode();
  }
}
