package ne.uam.ifa.relation.identite.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NumeroTelephoneTest {

    @ParameterizedTest
    @ValueSource(strings = {"90000000", "90 00 00 00", "+227 90000000", "0022790000000"})
    void accepteLesEcrituresCourantes(String saisie) {
        assertThat(new NumeroTelephone(saisie).valeur()).isEqualTo("+22790000000");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1234567", "123456789", "abcdefgh"})
    void refuseUnNumeroInvalide(String saisie) {
        assertThatThrownBy(() -> new NumeroTelephone(saisie)).isInstanceOf(RegleMetierException.class);
    }
}
