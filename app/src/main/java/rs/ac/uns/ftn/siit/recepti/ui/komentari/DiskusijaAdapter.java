package rs.ac.uns.ftn.siit.recepti.ui.komentari;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;
import rs.ac.uns.ftn.siit.recepti.domain.StavkaDiskusije;
import rs.ac.uns.ftn.siit.recepti.ui.slike.PrikazSlike;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;

public class DiskusijaAdapter extends RecyclerView.Adapter<DiskusijaAdapter.KomentarViewHolder> {

    public interface Akcije {
        void otvoriProfil(Komentar komentar);

        void odgovori(Komentar komentar);

        void izmeni(Komentar komentar);

        void obrisi(StavkaDiskusije stavka);

        void promeniPrikazOdgovora(Komentar komentar);
    }

    private final Akcije akcije;
    private List<StavkaDiskusije> stavke = new ArrayList<>();
    private Map<String, String> slikeAutora = new HashMap<>();
    private String korisnikId;

    public DiskusijaAdapter(Akcije akcije) {
        this.akcije = akcije;
    }

    public void postaviStavke(List<StavkaDiskusije> nove) {
        stavke = nove;
        notifyDataSetChanged();
    }

    public void postaviSlikeAutora(Map<String, String> slikeAutora) {
        this.slikeAutora = slikeAutora;
        notifyDataSetChanged();
    }

    // Izmena i brisanje se prikazuju samo uz komentare ovog korisnika; null za gosta
    public void postaviKorisnika(@Nullable String korisnikId) {
        this.korisnikId = korisnikId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public KomentarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View red = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_komentar, parent, false);
        return new KomentarViewHolder(red);
    }

    @Override
    public void onBindViewHolder(@NonNull KomentarViewHolder holder, int position) {
        StavkaDiskusije stavka = stavke.get(position);
        Komentar komentar = stavka.getKomentar();
        holder.prikazi(stavka, komentar.getAutorId().equals(korisnikId));
        // Linija stoji iznad svakog glavnog komentara, osim prvog
        holder.razdelnik.setVisibility(stavka.jeOdgovor() || position == 0 ? View.GONE : View.VISIBLE);
        PrikazSlike.prikazi(holder.slikaAutora, slikeAutora.get(komentar.getAutorId()), true);
        holder.zaglavlje.setOnClickListener(v -> akcije.otvoriProfil(komentar));
        holder.dugmeOdgovori.setOnClickListener(v -> akcije.odgovori(komentar));
        holder.dugmeIzmeni.setOnClickListener(v -> akcije.izmeni(komentar));
        holder.dugmeObrisi.setOnClickListener(v -> akcije.obrisi(stavka));
        holder.dugmePrikaziOdgovore.setOnClickListener(v -> akcije.promeniPrikazOdgovora(komentar));
    }

    @Override
    public int getItemCount() {
        return stavke.size();
    }

    static class KomentarViewHolder extends RecyclerView.ViewHolder {

        private final View razdelnik;
        private final View linija;
        private final View zaglavlje;
        private final TextView slovoAutora;
        private final ImageView slikaAutora;
        private final TextView autor;
        private final TextView datum;
        private final TextView tekst;
        private final View okvirSlika;
        private final LinearLayout slike;
        private final Button dugmeOdgovori;
        private final Button dugmeIzmeni;
        private final Button dugmeObrisi;
        private final Button dugmePrikaziOdgovore;

        KomentarViewHolder(@NonNull View red) {
            super(red);
            razdelnik = red.findViewById(R.id.komentar_razdelnik);
            linija = red.findViewById(R.id.komentar_linija);
            zaglavlje = red.findViewById(R.id.komentar_zaglavlje);
            slovoAutora = red.findViewById(R.id.komentar_slovo_autora);
            slikaAutora = red.findViewById(R.id.komentar_slika_autora);
            autor = red.findViewById(R.id.komentar_autor);
            datum = red.findViewById(R.id.komentar_datum);
            tekst = red.findViewById(R.id.komentar_tekst);
            okvirSlika = red.findViewById(R.id.komentar_okvir_slika);
            slike = red.findViewById(R.id.komentar_slike);
            dugmeOdgovori = red.findViewById(R.id.komentar_odgovori);
            dugmeIzmeni = red.findViewById(R.id.komentar_izmeni);
            dugmeObrisi = red.findViewById(R.id.komentar_obrisi);
            dugmePrikaziOdgovore = red.findViewById(R.id.komentar_prikazi_odgovore);
        }

        void prikazi(StavkaDiskusije stavka, boolean moj) {
            Context context = itemView.getContext();
            Komentar komentar = stavka.getKomentar();

            // Linija ujedno i uvlaci odgovor
            linija.setVisibility(stavka.jeOdgovor() ? View.VISIBLE : View.GONE);
            // Slovo stoji iza slike, pa se vidi kada autor nema sliku profila
            slovoAutora.setText(komentar.getAutorKorisnickoIme().substring(0, 1).toUpperCase());
            autor.setText(stavka.getKome() == null
                    ? komentar.getAutorKorisnickoIme()
                    : context.getString(R.string.komentar_kome,
                    komentar.getAutorKorisnickoIme(), stavka.getKome()));
            String vreme = Datumi.prikaziSaVremenom(komentar.getDatum());
            datum.setText(komentar.isIzmenjen()
                    ? context.getString(R.string.komentar_izmenjen, vreme) : vreme);
            tekst.setText(komentar.getTekst());
            prikaziSlike(komentar.getSlikeIds());

            dugmeIzmeni.setVisibility(moj ? View.VISIBLE : View.GONE);
            dugmeObrisi.setVisibility(moj ? View.VISIBLE : View.GONE);

            boolean imaNiz = !stavka.jeOdgovor() && stavka.getBrojOdgovora() > 0;
            dugmePrikaziOdgovore.setVisibility(imaNiz ? View.VISIBLE : View.GONE);
            dugmePrikaziOdgovore.setText(stavka.jeOtvorena()
                    ? context.getString(R.string.komentar_sakrij_odgovore)
                    : context.getString(R.string.komentar_prikazi_odgovore, stavka.getBrojOdgovora()));
        }

        private void prikaziSlike(List<String> slikeIds) {
            slike.removeAllViews();
            okvirSlika.setVisibility(slikeIds.isEmpty() ? View.GONE : View.VISIBLE);
            for (String slikaId : slikeIds) {
                View umanjena = LayoutInflater.from(itemView.getContext())
                        .inflate(R.layout.item_slika_komentara, slike, false);
                PrikazSlike.prikazi(umanjena.findViewById(R.id.slika), slikaId, true);
                umanjena.setOnClickListener(v -> PrikazSlike.prikaziVeliku(v.getContext(), slikaId));
                slike.addView(umanjena);
            }
        }
    }
}