package com.um.floodwatch.auth;

import org.junit.Test;
import static org.junit.Assert.*;

public final class AccountClassificationTest {
    @Test public void classifiesExactPrimaryDomainsAndExternalAddresses() {
        assertEquals(AccountClassification.Category.STUDENT, AccountClassification.classify(" student@siswa.um.edu.my "));
        assertEquals(AccountClassification.Category.STAFF, AccountClassification.classify("lecturer@um.edu.my"));
        assertEquals(AccountClassification.Category.VISITOR, AccountClassification.classify("visitor@gmail.com"));
        assertEquals(AccountClassification.Category.STUDENT, AccountClassification.classify("student@SISWA.UM.EDU.MY"));
        assertEquals(AccountClassification.Category.VISITOR, AccountClassification.classify("student@siswa.um.edu.my.example.com"));
        assertEquals(AccountClassification.Category.VISITOR, AccountClassification.classify("staff@fakeum.edu.my"));
        assertEquals(AccountClassification.Category.VISITOR, AccountClassification.classify("staff@um.edu.my.example.com"));
    }

    @Test public void anonymousAuthenticationIsAlwaysGuest() {
        assertEquals(AccountClassification.Category.GUEST, AccountClassification.classify(true, null));
    }

    @Test public void malformedAddressesAreRejected() {
        assertFalse(AccountClassification.isValidEmail("invalid"));
        assertFalse(AccountClassification.isValidEmail("a@@siswa.um.edu.my"));
        assertFalse(AccountClassification.isValidEmail("a..b@gmail.com"));
        assertFalse(AccountClassification.isValidEmail("name@-bad.example"));
        assertThrows(IllegalArgumentException.class, () -> AccountClassification.classify("name@"));
    }

    @Test public void verifiedUmIdentityRequiresExactDomainAndEmailVerification() {
        assertTrue(AccountClassification.hasVerifiedUmIdentity("student@siswa.um.edu.my", true, false));
        assertTrue(AccountClassification.hasVerifiedUmIdentity("staff@um.edu.my", true, false));
        assertFalse(AccountClassification.hasVerifiedUmIdentity("student@siswa.um.edu.my", false, false));
        assertFalse(AccountClassification.hasVerifiedUmIdentity("visitor@gmail.com", true, false));
        assertFalse(AccountClassification.hasVerifiedUmIdentity("student@siswa.um.edu.my.example.com", true, false));
        assertFalse(AccountClassification.hasVerifiedUmIdentity("student@siswa.um.edu.my", true, true));
    }
}