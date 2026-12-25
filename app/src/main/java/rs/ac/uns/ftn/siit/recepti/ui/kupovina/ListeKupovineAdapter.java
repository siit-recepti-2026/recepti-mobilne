package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;

public class ListeKupovineAdapter extends RecyclerView.Adapter<ListeKupovineAdapter.ListaViewHolder> {

    public interface Akcije {
        void otvori(ListaKupovine lista);

        void izmeni(ListaKupovine lista);

        void obrisi(ListaKupovine lista);
    }

    private final Akcije akcije;
    private List<ListaKupovine> liste = new ArrayList<>();

    public ListeKupovineAdapter(Akcije akcije) {
        this.akcije = akcije;
    }

    public void postaviListe(List<ListaKupovine> nove) {
        liste = nove;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ListaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View red = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lista_kupovine, parent, false);
        return new ListaViewHolder(red);
    }

    @Override
    public void onBindViewHolder(@NonNull ListaViewHolder holder, int position) {
        ListaKupovine lista = liste.get(position);
        holder.prikazi(lista);
        holder.itemView.setOnClickListener(v -> akcije.otvori(lista));
        holder.dugmeIzmeni.setOnClickListener(v -> akcije.izmeni(lista));
        holder.dugmeObrisi.setOnClickListener(v -> akcije.obrisi(lista));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class ListaViewHolder extends RecyclerView.ViewHolder {

        private final TextView naziv;
        private final TextView napredak;
        private final TextView kreirana;
        private final TextView planirano;
        private final View trajna;
        private final View dugmeIzmeni;
        private final View dugmeObrisi;

        ListaViewHolder(@NonNull View itemView) {
            super(itemView);
            naziv = itemView.findViewById(R.id.lista_naziv);
            napredak = itemView.findViewById(R.id.lista_napredak);
            kreirana = itemView.findViewById(R.id.lista_kreirana);
            planirano = itemView.findViewById(R.id.lista_planirano);
            trajna = itemView.findViewById(R.id.lista_trajna);
            dugmeIzmeni = itemView.findViewById(R.id.lista_izmeni);
            dugmeObrisi = itemView.findViewById(R.id.lista_obrisi);
        }

        void prikazi(ListaKupovine lista) {
            Context context = itemView.getContext();
            naziv.setText(lista.getNaziv());
            napredak.setText(lista.getStavke().isEmpty()
                    ? context.getString(R.string.kupovina_bez_namirnica)
                    : context.getString(R.string.kupovina_napredak,
                    lista.brojKupljenih(), lista.getStavke().size()));
            kreirana.setText(context.getString(R.string.kupovina_kreirana_prikaz,
                    Datumi.prikaziSaVremenom(lista.getDatumKreiranja())));

            planirano.setVisibility(lista.getPlaniraniDatum() != null ? View.VISIBLE : View.GONE);
            planirano.setText(context.getString(R.string.kupovina_planirano_prikaz,
                    Datumi.prikaziSaVremenom(lista.getPlaniraniDatum())));
            trajna.setVisibility(lista.isTrajna() ? View.VISIBLE : View.GONE);

            // Arhivirana lista se ne menja dok se ponovo ne aktivira
            dugmeIzmeni.setVisibility(lista.isArhivirana() ? View.GONE : View.VISIBLE);

            dugmeIzmeni.setContentDescription(
                    context.getString(R.string.kupovina_izmeni, lista.getNaziv()));
            dugmeObrisi.setContentDescription(
                    context.getString(R.string.kupovina_obrisi, lista.getNaziv()));
        }
    }
}