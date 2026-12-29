package ne.uam.ifa.relation.identite.application;

public interface Hacheur {
    String hacher(String clair);
    boolean correspond(String clair, String empreinte);
}
