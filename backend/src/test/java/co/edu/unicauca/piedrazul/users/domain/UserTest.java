package co.edu.unicauca.piedrazul.users.domain;

import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void newAccount_IsEnabledWithItsRole() {
        User user = User.newAccount(" ana ", " Ana Perez ", " ana@mail.com ", "kc-1", RoleName.PATIENT);

        assertEquals("ana", user.getUsername());
        assertEquals("Ana Perez", user.getFullName());
        assertEquals("ana@mail.com", user.getEmail());
        assertTrue(user.isEnabled());
        assertTrue(user.hasRole(RoleName.PATIENT));
        assertFalse(user.hasRole(RoleName.ADMIN));
    }

    @Test
    void linkKeycloakAccount_OnlyTheFirstTime() {
        User user = new User(1L, "ana", "Ana", "ana@mail.com", true, null, null);

        assertTrue(user.linkKeycloakAccount("kc-1"));
        assertFalse(user.linkKeycloakAccount("kc-2"));
        assertEquals("kc-1", user.getKeycloakUserId());
    }
}
