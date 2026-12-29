package ne.uam.ifa.relation.sms;

/** Port d'envoi de SMS ; chaque fournisseur aura son adaptateur. */
public interface SmsGateway {
    void envoyer(String numero, String message);
}
