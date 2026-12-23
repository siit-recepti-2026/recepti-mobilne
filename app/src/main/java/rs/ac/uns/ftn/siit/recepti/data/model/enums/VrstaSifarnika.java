package rs.ac.uns.ftn.siit.recepti.data.model.enums;

public enum VrstaSifarnika {
    TIP_JELA("tipoviJela"),
    TIP_OBROKA("tipoviObroka"),
    TIP_ISHRANE("tipoviIshrane"),
    KATEGORIJA_NAMIRNICA("kategorijeNamirnica"),
    ALERGEN("alergeni");

    private final String kolekcija;

    VrstaSifarnika(String kolekcija) {
        this.kolekcija = kolekcija;
    }

    public String getKolekcija() {
        return kolekcija;
    }
}
