package com.gepardec.mega.hexagon.user.adapter.outbound;

import com.gepardec.mega.hexagon.shared.domain.SystemActor;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.PersonioId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestTransaction
class UserRepositoryAdapterTest {

    @Inject
    UserRepositoryAdapter userRepositoryAdapter;

    @Test
    void saveAll_andFindByZepUsername_returnsUser() {
        User user = user("jdoe", Set.of(Role.EMPLOYEE), null);

        userRepositoryAdapter.saveAll(List.of(user));

        Optional<User> found = userRepositoryAdapter.findByZepUsername(ZepUsername.of("jdoe"));
        assertThat(found).isPresent();
        assertThat(found.get().zepUsername()).isEqualTo(ZepUsername.of("jdoe"));
        assertThat(found.get().roles()).contains(Role.EMPLOYEE);
        assertThat(found.get().employmentPeriods().employmentPeriods()).hasSize(1);
    }

    @Test
    void findByZepUsername_returnsEmptyForUnknownUsername() {
        Optional<User> found = userRepositoryAdapter.findByZepUsername(ZepUsername.of("unknown"));

        assertThat(found).isEmpty();
    }

    @Test
    void findByFullName_returnsMatchingUser() {
        User user = user("jane.smith", "Jane", "Smith", Set.of(Role.EMPLOYEE), null);
        userRepositoryAdapter.saveAll(List.of(user));

        Optional<User> found = userRepositoryAdapter.findByFullName(FullName.of("Jane", "Smith"));

        assertThat(found).isPresent();
        assertThat(found.get().name()).isEqualTo(FullName.of("Jane", "Smith"));
    }

    @Test
    void findAll_returnsAllSavedUsers() {
        User user1 = user("user1", Set.of(Role.EMPLOYEE), null);
        User user2 = user("user2", Set.of(Role.EMPLOYEE, Role.OFFICE_MANAGEMENT), PersonioId.of(77));

        userRepositoryAdapter.saveAll(List.of(user1, user2));

        List<User> all = userRepositoryAdapter.findAll();
        assertThat(all).hasSize(2);
        assertThat(all).extracting(u -> u.zepUsername().value())
                .containsExactlyInAnyOrder("user1", "user2");
    }

    @Test
    void saveAll_updatesExistingUser() {
        User initial = user("jdoe", Set.of(Role.EMPLOYEE), null);
        userRepositoryAdapter.saveAll(List.of(initial));

        User updated = new User(
                initial.id(),
                initial.email(),
                initial.name(),
                initial.zepUsername(),
                PersonioId.of(42),
                initial.employmentPeriods(),
                Set.of(Role.EMPLOYEE, Role.OFFICE_MANAGEMENT)
        );
        userRepositoryAdapter.saveAll(List.of(updated));

        Optional<User> found = userRepositoryAdapter.findByZepUsername(ZepUsername.of("jdoe"));
        assertThat(found).isPresent();
        assertThat(found.get().personioId()).isEqualTo(PersonioId.of(42));
        assertThat(found.get().roles()).containsExactlyInAnyOrder(Role.EMPLOYEE, Role.OFFICE_MANAGEMENT);
    }

    @Test
    void findByRole_returnsUsersWithMatchingRole() {
        User employee = user("employee", Set.of(Role.EMPLOYEE), null);
        User officeManager = user("office", Set.of(Role.EMPLOYEE, Role.OFFICE_MANAGEMENT), null);
        userRepositoryAdapter.saveAll(List.of(employee, officeManager));

        List<User> found = userRepositoryAdapter.findByRole(Role.OFFICE_MANAGEMENT);

        assertThat(found).singleElement().extracting(User::id).isEqualTo(officeManager.id());
    }

    @Test
    void findActiveIn_shouldReturnOnlyUsersEmployedInMonth() {
        User active = user("active", Set.of(Role.EMPLOYEE), null);
        User inactive = new User(
                UserId.generate(),
                Email.of("left@example.com"),
                FullName.of("Left", "Company"),
                ZepUsername.of("left"),
                null,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 31))),
                Set.of(Role.EMPLOYEE)
        );
        userRepositoryAdapter.saveAll(List.of(active, inactive));

        List<User> found = userRepositoryAdapter.findActiveIn(YearMonth.of(2024, 6));

        assertThat(found).extracting(User::id)
                .contains(active.id())
                .doesNotContain(inactive.id(), SystemActor.USER_ID);
    }

    private User user(String username, Set<Role> roles, PersonioId personioId) {
        return user(username, "John", "Doe", roles, personioId);
    }

    private User user(String username, String firstname, String lastname, Set<Role> roles, PersonioId personioId) {
        return new User(
                UserId.generate(),
                Email.of(username + "@example.com"),
                FullName.of(firstname, lastname),
                ZepUsername.of(username),
                personioId,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2024, 1, 1), null)),
                roles
        );
    }
}
