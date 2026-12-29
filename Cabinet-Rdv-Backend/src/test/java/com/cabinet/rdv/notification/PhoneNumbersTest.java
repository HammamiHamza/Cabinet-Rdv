package com.cabinet.rdv.notification;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumbersTest {

    @Test
    void addsTheDefaultCountryCodeToLocalNumbers() {
        assertThat(PhoneNumbers.toE164("20 111 222", "+216")).isEqualTo("+21620111222");
    }

    @Test
    void keepsInternationalNumbers() {
        assertThat(PhoneNumbers.toE164("+33 6 12 34 56 78", "+216")).isEqualTo("+33612345678");
        assertThat(PhoneNumbers.toE164("0033612345678", "+216")).isEqualTo("+33612345678");
    }

    @Test
    void rejectsUnusableNumbers() {
        assertThat(PhoneNumbers.toE164(null, "+216")).isNull();
        assertThat(PhoneNumbers.toE164("   ", "+216")).isNull();
        assertThat(PhoneNumbers.toE164("abc", "+216")).isNull();
        assertThat(PhoneNumbers.toE164("12", "+216")).isNull();
    }
}
