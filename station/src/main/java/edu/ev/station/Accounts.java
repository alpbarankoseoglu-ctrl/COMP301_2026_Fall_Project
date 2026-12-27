package edu.ev.station;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import edu.ev.common.Security;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import javax.crypto.SecretKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Entity
class Driver {
    @Id @GeneratedValue Long id;
    @Column(unique=true, nullable=false) String email;
    @Column(nullable=false) String passwordHash;
    protected Driver() {}
    Driver(String email, String hash) { this.email=email; this.passwordHash=hash; }
}

interface Drivers extends JpaRepository<Driver, Long> {
    java.util.Optional<Driver> findByEmail(String email);
}

@RestController
@RequestMapping("/api/auth")
public class Accounts {
    private final Drivers drivers;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtEncoder tokens;
    Accounts(Drivers drivers, SecretKey key) {
        this.drivers=drivers;
        this.tokens=new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }
    public record Credentials(@Email @NotBlank @Size(max=180) String email,
                              @NotBlank @Size(min=8,max=72) String password) {
        String normalized() { return email.toLowerCase(Locale.ROOT); }
    }
    public record Access(String email, String token) {}

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public Access register(@Valid @RequestBody Credentials form) {
        checkLength(form);
        if (drivers.findByEmail(form.normalized()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered. Sign in instead.");
        var driver = drivers.saveAndFlush(new Driver(form.normalized(),encoder.encode(form.password())));
        return issue(driver.email);
    }

    @PostMapping("/login")
    public Access login(@Valid @RequestBody Credentials form) {
        checkLength(form);
        var driver=drivers.findByEmail(form.normalized())
            .filter(d -> encoder.matches(form.password(), d.passwordHash))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Incorrect email or password."));
        return issue(driver.email);
    }

    private void checkLength(Credentials form) {
        if (form.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password exceeds 72 UTF-8 bytes.");
    }
    private Access issue(String email) {
        Instant now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer(Security.ISSUER).subject(email)
            .issuedAt(now).expiresAt(now.plusSeconds(7200)).build();
        var headers=JwsHeader.with(MacAlgorithm.HS256).build();
        return new Access(email,tokens.encode(JwtEncoderParameters.from(headers,claims)).getTokenValue());
    }
}
