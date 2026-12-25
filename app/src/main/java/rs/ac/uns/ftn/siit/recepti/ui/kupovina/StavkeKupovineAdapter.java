package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazBrenda;

public class StavkeKupovineAdapter extends RecyclerView.Adapter<StavkeKupovineAdapter.StavkaViewHolder> {

    public interface Akcije {
        void oznaci(StavkaKupovine stavka, boolean kupljeno);

        void izmeni(StavkaKupovine stavka);

        void obrisi(StavkaKupovine stavka);
    }

    private final Akcije akcije;
    private List<StavkaKupovine> stavke = new ArrayList<>();
    private boolean samoPregled;

    public StavkeKupovineAdapter(Akcije akcije) {
        this.akcije = akcije;
    }

    // samoPregled: stavke arhivirane liste mogu samo da se gledaju
    public void postaviStavke(List<StavkaKupovine> nove, boolean samoPregled) {
        stavke = nove;
        this.samoPregled = samoPregled;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StavkaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View red = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_stavka_kupovine, parent, false);
        return new StavkaViewHolder(red);
    }

    @Override
    public void onBindViewHolder(@NonNull StavkaViewHolder holder, int position) {
        StavkaKupovine stavka = stavke.get(position);
        holder.prikazi(stavka);
        holder.kupljeno.setOnClickListener(v ->
                akcije.oznaci(stavka, holder.kupljeno.isChecked()));
        holder.itemView.setOnClickListener(v -> akcije.izmeni(stavka));
        holder.dugmeObrisi.setOnClickListener(v -> akcije.obrisi(stavka));

        holder.kupljeno.setEnabled(!samoPregled);
        holder.itemView.setClickable(!samoPregled);
        holder.dugmeObrisi.setVisibility(samoPregled ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return stavke.size();
    }

    static class StavkaViewHolder extends RecyclerView.ViewHolder {

        private final CheckBox kupljeno;
        private final TextView naziv;
        private final TextView kolicina;
        private final View dugmeObrisi;
        private final ColorStateList obicnaBoja;

        StavkaViewHolder(@NonNull View itemView) {
            super(itemView);
            kupljeno = itemView.findViewById(R.id.stavka_kupljeno);
            naziv = itemView.findViewById(R.id.stavka_naziv);
            kolicina = itemView.findViewById(R.id.stavka_kolicina);
            dugmeObrisi = itemView.findViewById(R.id.stavka_obrisi);
            obicnaBoja = naziv.getTextColors();
        }

        void prikazi(StavkaKupovine stavka) {
            Context context = itemView.getContext();
            prikaziNaziv(context, stavka);
            kupljeno.setChecked(stavka.isKupljeno());

            boolean imaKolicinu = stavka.getKolicina() != null && stavka.getMernaJedinica() != null;
            kolicina.setVisibility(imaKolicinu ? View.VISIBLE : View.GONE);
            if (imaKolicinu) {
                kolicina.setText(context.getString(R.string.evidencija_kolicina_prikaz,
                        Kolicina.prikazi(stavka.getKolicina()),
                        context.getString(stavka.getMernaJedinica().getOznakaResId())));
            }

            kupljeno.setContentDescription(
                    context.getString(R.string.stavke_kupljeno, stavka.getNaziv()));
            dugmeObrisi.setContentDescription(
                    context.getString(R.string.evidencija_obrisi, stavka.getNaziv()));
        }

        private void prikaziNaziv(Context context, StavkaKupovine stavka) {
            naziv.setText(stavka.getNaziv());
            naziv.setTextColor(obicnaBoja);
            Namirnica namirnica = NamirnicaRepository.getInstance()
                    .pronadjiPoId(stavka.getNamirnicaId());
            if (namirnica != null) {
                if (namirnica.getBrend() != null) {
                    naziv.setText(context.getString(R.string.izbor_namirnice_naziv_i_brend,
                            stavka.getNaziv(), namirnica.getBrend()));
                }
                PrikazBrenda.oboji(naziv, namirnica, obicnaBoja);
            }

            // Kupljena namirnica je precrtana
            int stil = naziv.getPaintFlags();
            naziv.setPaintFlags(stavka.isKupljeno()
                    ? stil | Paint.STRIKE_THRU_TEXT_FLAG
                    : stil & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }
}