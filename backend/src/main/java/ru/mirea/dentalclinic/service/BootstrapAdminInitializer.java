package ru.mirea.dentalclinic.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ru.mirea.dentalclinic.config.AppProperties;
import ru.mirea.dentalclinic.domain.Role;
import ru.mirea.dentalclinic.domain.UserAccount;
import ru.mirea.dentalclinic.repository.UserAccountRepository;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** При первом запуске создаёт администратора из BOOTSTRAP_ADMIN_* с обязательной сменой пароля. */
@Component
public class BootstrapAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public BootstrapAdminInitializer(UserAccountRepository users, PasswordEncoder encoder, AppProperties props) {
        this.users = users;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Bootstrap cfg = props.bootstrap();
        if (cfg.email() == null || cfg.email().isBlank() || cfg.password() == null || cfg.password().isBlank()) {
            log.warn("BOOTSTRAP_ADMIN_EMAIL/BOOTSTRAP_ADMIN_PASSWORD не заданы: администратор не создан");
            return;
        }
        String email = cfg.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            return;
        }
        UserAccount admin = new UserAccount();
        admin.setEmail(email);
        admin.setFullName(cfg.name());
        admin.setPasswordHash(encoder.encode(cfg.password()));
        admin.setMustChangePassword(true);
        Set<Role> roles = new HashSet<>();
        roles.add(Role.ADMIN);
        admin.setRoles(roles);
        users.save(admin);
        log.info("Создан администратор {} (требуется смена пароля при первом входе)", email);
    }
}
