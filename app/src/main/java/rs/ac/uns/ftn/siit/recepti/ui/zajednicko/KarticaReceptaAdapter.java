package rs.ac.uns.ftn.siit.recepti.ui.zajednicko;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.lifecycle.LifecycleOwner;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.KarticaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.SifarnikStavka;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaSifarnika;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SifarnikRepository;
import rs.ac.uns.ftn.siit.recepti.ui.slike.PrikazSlike;

public final class KarticaReceptaAdapter extends RecyclerView.Adapter<KarticaReceptaAdapter.Drzac> {
    public interface NaIzbor { void izabran(KarticaRecepta recept); }

    private final SifarnikRepository sifarnici = SifarnikRepository.getInstance();
    private final Map<String, Namirnica> namirnice = new HashMap<>();
    private final NaIzbor naIzbor;
    private List<KarticaRecepta> recepti = Collections.emptyList();
    private Map<String, List<String>> nedostaje = Collections.emptyMap();

    public KarticaReceptaAdapter(LifecycleOwner vlasnik, NaIzbor naIzbor) {
        this.naIzbor = naIzbor;
        for (VrstaSifarnika vrsta : new VrstaSifarnika[]{
                VrstaSifarnika.TIP_JELA, VrstaSifarnika.TIP_OBROKA,
                VrstaSifarnika.TIP_ISHRANE, VrstaSifarnika.ALERGEN}) {
            sifarnici.getAktivne(vrsta).observe(vlasnik, stavke -> notifyDataSetChanged());
        }
        NamirnicaRepository.getInstance().getSveNamirnice().observe(vlasnik, lista -> {
            namirnice.clear();
            if (lista != null) for (Namirnica n : lista) namirnice.put(n.getId(), n);
            notifyDataSetChanged();
        });
    }

    public void postaviRecepte(List<KarticaRecepta> lista) {
        postaviRecepte(lista, Collections.emptyMap());
    }

    // nedostaje: id recepta -> nazivi namirnica koje korisnik nema; za recept bez podatka se nista ne pise
    public void postaviRecepte(List<KarticaRecepta> lista, Map<String, List<String>> nedostaje) {
        this.nedostaje = nedostaje;
        recepti = lista == null ? Collections.emptyList() : new ArrayList<>(lista);
        notifyDataSetChanged();
    }

    @NonNull @Override public Drzac onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Drzac(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_kartica_recepta, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Drzac drzac, int position) {
        KarticaRecepta r = recepti.get(position);
        Context c = drzac.itemView.getContext();
        drzac.naziv.setText(r.getNaziv());
        drzac.autor.setText(c.getString(R.string.kartica_autor, r.getAutorKorisnickoIme()));
        drzac.jelo.setText(c.getString(R.string.kartica_tip_jela, naziv(c, VrstaSifarnika.TIP_JELA, r.getTipJelaId())));
        drzac.obroci.setText(c.getString(R.string.kartica_tip_obroka, nazivi(c, VrstaSifarnika.TIP_OBROKA, r.getTipoviObrokaIds())));
        drzac.ishrana.setText(c.getString(R.string.kartica_tip_ishrane, nazivi(c, VrstaSifarnika.TIP_ISHRANE, r.getTipoviIshraneIds())));
        drzac.alergeni.setText(c.getString(R.string.kartica_alergeni, alergeni(c, r.getNamirnicaIds())));
        drzac.porcije.setText(c.getString(R.string.kartica_porcije_vreme, r.getBrojPorcija(), r.getUkupnoVremeMin()));
        drzac.ocena.setText(r.getBrojOcena() == 0 ? c.getString(R.string.kartica_nema_ocena) :
                c.getString(R.string.kartica_ocena, r.getProsecnaOcena(), r.getBrojOcena()));
        prikaziNedostaje(c, drzac.nedostaje, nedostaje.get(r.getId()));
        drzac.slika.setContentDescription(r.getNaziv());
        PrikazSlike.prikazi(drzac.slika, r.getGlavnaSlikaId(), true);
        drzac.itemView.setOnClickListener(v -> naIzbor.izabran(r));
    }

    private void prikaziNedostaje(Context c, TextView tekst, List<String> namirnice) {
        tekst.setVisibility(namirnice == null ? View.GONE : View.VISIBLE);
        if (namirnice != null) {
            tekst.setText(namirnice.isEmpty() ? c.getString(R.string.kartica_imas_sve)
                    : c.getString(R.string.kartica_nedostaje, namirnice.size(), String.join(", ", namirnice)));
        }
    }

    private String naziv(Context c, VrstaSifarnika vrsta, String id) {
        SifarnikStavka stavka = id == null ? null : sifarnici.pronadjiPoId(vrsta, id);
        return stavka == null ? c.getString(R.string.kartica_nedostupno) : stavka.getNaziv();
    }

    private String nazivi(Context c, VrstaSifarnika vrsta, List<String> ids) {
        if (ids == null || ids.isEmpty()) return c.getString(R.string.kartica_nedostupno);
        List<String> nazivi = new ArrayList<>();
        for (String id : ids) nazivi.add(naziv(c, vrsta, id));
        return String.join(", ", nazivi);
    }

    private String alergeni(Context c, List<String> ids) {
        if (ids == null || ids.isEmpty()) return c.getString(R.string.kartica_nedostupno);
        Set<String> alergeni = new LinkedHashSet<>();
        for (String id : ids) {
            Namirnica n = namirnice.get(id);
            if (n == null || n.getAlergenIds() == null) return c.getString(R.string.kartica_nedostupno);
            alergeni.addAll(n.getAlergenIds());
        }
        return alergeni.isEmpty() ? c.getString(R.string.kartica_bez_alergena) :
                nazivi(c, VrstaSifarnika.ALERGEN, new ArrayList<>(alergeni));
    }

    @Override public int getItemCount() { return recepti.size(); }

    public static final class Drzac extends RecyclerView.ViewHolder {
        final ImageView slika;
        final TextView naziv, autor, jelo, obroci, ishrana, alergeni, porcije, ocena, nedostaje;
        Drzac(View v) {
            super(v);
            slika = v.findViewById(R.id.kartica_slika);
            naziv = v.findViewById(R.id.kartica_naziv);
            autor = v.findViewById(R.id.kartica_autor);
            jelo = v.findViewById(R.id.kartica_tip_jela);
            obroci = v.findViewById(R.id.kartica_tipovi_obroka);
            ishrana = v.findViewById(R.id.kartica_tipovi_ishrane);
            alergeni = v.findViewById(R.id.kartica_alergeni);
            porcije = v.findViewById(R.id.kartica_porcije);
            ocena = v.findViewById(R.id.kartica_ocena);
            nedostaje = v.findViewById(R.id.kartica_nedostaje);
        }
    }
}
