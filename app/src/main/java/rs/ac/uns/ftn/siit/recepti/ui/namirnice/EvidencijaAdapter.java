package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazBrenda;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;
import rs.ac.uns.ftn.siit.recepti.domain.RokTrajanja;

public class EvidencijaAdapter extends RecyclerView.Adapter<EvidencijaAdapter.StavkaViewHolder> {

    public interface Akcije {
        void izmeni(StavkaEvidencije stavka);

        void obrisi(StavkaEvidencije stavka);
    }

    private final Akcije akcije;
    private List<StavkaEvidencije> stavke = new ArrayList<>();

    public EvidencijaAdapter(Akcije akcije) {
        this.akcije = akcije;
    }

    public void postaviStavke(List<StavkaEvidencije> nove) {
        stavke = nove;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StavkaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View red = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_evidencija, parent, false);
        return new StavkaViewHolder(red);
    }

    @Override
    public void onBindViewHolder(@NonNull StavkaViewHolder holder, int position) {
        StavkaEvidencije stavka = stavke.get(position);
        holder.prikazi(stavka);
        holder.itemView.setOnClickListener(v -> akcije.izmeni(stavka));
        holder.dugmeObrisi.setOnClickListener(v -> akcije.obrisi(stavka));
    }

    @Override
    public int getItemCount() {
        return stavke.size();
    }

    static class StavkaViewHolder extends RecyclerView.ViewHolder {

        private final TextView naziv;
        private final TextView kolicina;
        private final TextView rok;
        private final View dugmeObrisi;
        private final ColorStateList obicnaBoja;
        private final ColorStateList obicnaBojaRoka;

        StavkaViewHolder(@NonNull View itemView) {
            super(itemView);
            naziv = itemView.findViewById(R.id.evidencija_naziv);
            kolicina = itemView.findViewById(R.id.evidencija_kolicina);
            rok = itemView.findViewById(R.id.evidencija_rok);
            dugmeObrisi = itemView.findViewById(R.id.evidencija_obrisi);
            obicnaBoja = naziv.getTextColors();
            obicnaBojaRoka = rok.getTextColors();
        }

        void prikazi(StavkaEvidencije stavka) {
            Context context = itemView.getContext();
            prikaziNaziv(context, stavka);

            // Kolicina i rok nisu obavezni, pa se red sakrije ako nisu uneti
            boolean imaKolicinu = stavka.getKolicina() != null && stavka.getMernaJedinica() != null;
            kolicina.setVisibility(imaKolicinu ? View.VISIBLE : View.GONE);
            if (imaKolicinu) {
                kolicina.setText(context.getString(R.string.evidencija_kolicina_prikaz,
                        Kolicina.prikazi(stavka.getKolicina()),
                        context.getString(stavka.getMernaJedinica().getOznakaResId())));
            }
            rok.setVisibility(stavka.getRokTrajanja() != null ? View.VISIBLE : View.GONE);
            rok.setText(context.getString(R.string.evidencija_rok_prikaz,
                    Datumi.prikazi(stavka.getRokTrajanja())));
            obojiRok(stavka.getRokTrajanja());

            dugmeObrisi.setContentDescription(
                    context.getString(R.string.evidencija_obrisi, stavka.getNaziv()));
        }

        // Crveno je ono sto je isteklo ili uskoro istice
        private void obojiRok(String datum) {
            LocalDate danas = LocalDate.now();
            if (RokTrajanja.jeIstekao(datum, danas)
                    || RokTrajanja.uskoroIstice(datum, danas, RokTrajanja.DANA_PRE_ISTEKA)) {
                rok.setTextColor(MaterialColors.getColor(rok, androidx.appcompat.R.attr.colorError));
            } else {
                rok.setTextColor(obicnaBojaRoka);
            }
        }
        private void prikaziNaziv(Context context, StavkaEvidencije stavka) {
            naziv.setTextColor(obicnaBoja);
            if (stavka.getBrend() == null) {
                naziv.setText(stavka.getNaziv());
                return;
            }
            naziv.setText(context.getString(R.string.izbor_namirnice_naziv_i_brend,
                    stavka.getNaziv(), stavka.getBrend()));
            // Brendirana namirnica iz spiska ima svoju boju, a brend koji je uneo korisnik podrazumevanu
            Namirnica namirnica = NamirnicaRepository.getInstance()
                    .pronadjiPoId(stavka.getNamirnicaId());
            if (namirnica != null && namirnica.jeBrendirana()) {
                PrikazBrenda.oboji(naziv, namirnica, obicnaBoja);
            } else {
                naziv.setTextColor(ContextCompat.getColor(context, R.color.brendirana_namirnica));
            }
        }
    }
}