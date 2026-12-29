package ne.uam.ifa.relation.sms.interne;

import ne.uam.ifa.relation.sms.SmsGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Adaptateur de développement : écrit le SMS dans le journal. Interdit en production. */
@Component
@Profile("!prod")
class SmsSimule implements SmsGateway {
    private static final Logger log = LoggerFactory.getLogger(SmsSimule.class);

    @Override
    public void envoyer(String numero, String message) {
        log.info("SMS SIMULÉ vers {} : {}", numero, message);
    }
}
