package com.gurpreet.authstarter.password;

import java.util.Optional;

/**
 * The one bean a consuming project must implement to enable the
 * password-reset flow - same pattern as UserDetailsService for login.
 *
 * Deliberately does NOT expose a concrete User entity: this starter
 * only ever works with username + email strings, keeping it decoupled
 * from whatever User subclass each project defines.
 *
 * If no bean of this type exists in the consuming project, the
 * password-reset controller/service simply don't activate (no error) -
 * the feature is opt-in.
 */
public interface PasswordResetUserProvider {

    /** Look up a user by username OR email (whichever the person entered on the "forgot password" form). */
    Optional<UserContact> findByIdentifier(String identifier);

    /** Persist the already-encoded new password against this username. */
    void updatePassword(String username, String encodedPassword);

    record UserContact(String username, String email) {
    }
}
